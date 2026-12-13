## Name Collisions

Two properties of the same schema, or a property and a method the plugin always generates, may end up producing the
same Java name. This page lists the cases and how each is resolved, so that a surprising method name in the generated
code can be traced back to its cause (see
[Issue 438](https://github.com/muehmar/gradle-openapi-schema/issues/438)).

### In short

* **The api of a dto is never renamed.** The getters, withers and builder setters of your properties keep the names
  you expect from the specification.
* **Everything else gives way.** A generated method or field which is not part of the api is renamed when a property
  claims its name, with a counter (`getName_1()`) or an underscore (`isNamePresent_`). You notice such a rename only
  in the property path of a constraint violation, if at all.
* **Two api methods with the same signature let the generation fail** with a message naming the colliding properties,
  as neither may be renamed. The only way out is to rename one of the properties in the specification.

A schema without a collision generates exactly the same code as without this mechanism: the plain name is always tried
first, and only a real collision triggers a rename.

### Contract names and anchors

The distinction which drives every resolution below:

* A **contract name** is referenced from outside its declaration - an api getter, a wither, a builder setter, the
  getter and the builder setter of a required additional property, the getter of an `allOf`, `oneOf` or `anyOf`
  member, the builder method setting a member dto of a composition, a framework method. It is part of the api of the
  generated class and is therefore **never renamed**.
* An **anchor** is only ever declared and never referenced: the JSON getter, the JSON setter and the validation getter.
  Jackson is unaffected by their name because every serialized member carries an explicit `@JsonProperty` and
  auto-detection is switched off; bean validation is unaffected because the constraints sit on the method, not on its
  name. An anchor can therefore be renamed to dodge a collision.

The other **validation methods** are anchors as well: no generated code calls them, bean validation finds them by
their annotations. This covers the `@Valid` getter of the additional properties, the `@Valid` getters of a `oneOf` or
`anyOf` composition and the validation methods of a required additional property. They are private by default; see
[Warnings](#the-name_collision-warning) for what changes if `validationMethods.modifier` makes them visible.

The **private fields** - the companion flag field (the `private boolean` tracking whether a property is present or
explicitly `null`) and the field holding the additional properties - are only read within their own class, so they can
be renamed too. The same holds for the method validating the additional properties in the inner `Validator` class.

### Renamed automatically

| What collides | Resolution | Visible to you |
|---|---|---|
| JSON getter / JSON setter of a property vs. the api of a sibling | the anchor gets the lowest free counter appended | nothing - Jackson maps by the explicit `@JsonProperty` |
| Validation getter vs. the api of a sibling | the anchor gets the lowest free counter appended | the property path of a constraint violation |
| Companion flag field vs. a property | the field gets an underscore, then a counter | nothing - the `@AssertTrue` method keeps the plain flag name |
| Companion flag field vs. the flag field of a sibling | the later field gets an underscore, then a counter | nothing - the `@AssertTrue` method keeps the plain flag name |
| Field holding the additional properties vs. a property | the field gets an underscore, then a counter | nothing |
| `@Valid` getter of the additional properties vs. a property | the getter gets the lowest free counter appended | the property path of a constraint violation of an additional property |
| Method validating the additional properties vs. the one of a property | the name it is derived from gets an underscore | nothing |
| `@Valid` getters of a composition - `getOneOf()` / `getInvalidOneOf()` and their `anyOf` counterparts - vs. a property | the getter gets the lowest free counter appended | the property path of a constraint violation of the composition |
| Validation methods of a required additional property - `get<Name>AsObject()` and the deep validation getter `get<Name><suffix>()` - vs. a property | the method gets the lowest free counter appended | the property path of a constraint violation of the required additional property |
| `getPropertyCount()` vs. a property | the method gets the lowest free counter appended, **and a `NAME_COLLISION` warning is emitted** | the api of the dto - code calling the method has to be adapted |

Examples:

| Schema | Result |
|---|---|
| `name` + `nameJson` | the anchors of `name` become `getNameJson1()` / `setNameJson1()`, the sibling keeps `getNameJson()` |
| `name` + `name_` | the validation getter of `name` becomes `getName_1()`, the sibling keeps `getName_()` (see below) |
| a property named `point.` | it is sanitized to `point_`, so the validation getter of a sibling `point` becomes `getPoint_1()` |
| nullable `name` + `isNamePresent` | the flag field becomes `isNamePresent_`, the property keeps `isNamePresent` |
| optional `name` + optional and nullable `nameNot` | both flags are named `isNameNotNull`, the one of `nameNot` becomes `isNameNotNull_` |
| a property `propertyCount` | the framework method becomes `getPropertyCount1()`, the property keeps `getPropertyCount()` and its validation getter `getPropertyCount_()` |
| a property `additionalProperties` | the field holding the additional properties becomes `additionalProperties_`, their `@Valid` getter `getAdditionalProperties_1()` - the validation getter of the property is `getAdditionalProperties_()` - and the method validating them `isAdditionalProperties_Valid()` |
| a string property `additionalProperties` with the `builderMethodPrefix` `set` | its setter `setAdditionalProperties(String)` overloads the builder method `setAdditionalProperties(Map)`, which is legal |
| a `oneOf` member with the properties `oneOf` and `invalidOneOf` | the `@Valid` getters of the `oneOf` dto become `getOneOf1()` and `getInvalidOneOf1()`, a violation of the member is reported as `invalidOneOf1[Member].oneOf_` |
| the required additional property `name` + the property `nameAsObject` | the validation method becomes `getNameAsObject1()`, a missing `name` is reported as `nameAsObject1` |

**Why the plainly named property moves.** In the example `name` + `name_` it is the validation getter of `name` which
is renamed, not the one of the oddly named `name_`: the plain validation getter of `name` would be `getName_()`, which
is the api getter of `name_` and therefore never renamed. The validation getter of `name_`, `getName__()`, collides
with nothing and keeps its name. The violation path of `name` thus becomes `name_1`, while the one of `name_` stays
`name__`.

### Failing the generation

Each of these collisions involves two contract names, so neither can be renamed. The generation fails with a message
naming the colliding properties, and the only way out is to rename one of them in the specification - the plugin
offers no mapping of property names yet, see
[Issue 443](https://github.com/muehmar/gradle-openapi-schema/issues/443).

| What collides |
|---|
| Two contract methods with the same signature - the same name and the same erasures of their parameter types: api getters, withers, builder setters, the getter or builder setter of a required additional property, the getter of an `allOf`, `oneOf` or `anyOf` member |
| Two properties whose names differ only in the case of their first letter, whatever their types, see [Which names a property occupies](#which-names-a-property-occupies) |
| A builder setter vs. the builder method `setAdditionalProperties(Map)` or the builder method `set<Dto>(<Dto>)` setting a member dto of an `allOf`, `oneOf` or `anyOf` composition with the same signature |

Two methods sharing a name but differing in the erasures of their parameter types are legal overloads and do not fail,
e.g. the builder setters `setName_(List<Optional<String>>)` of a list `name` with nullable items and
`setName_(String)` of a sibling `name_`.

Examples:

| Schema | Result |
|---|---|
| `propertyName` + `PropertyName` | both yield `getPropertyName()` |
| optional `name` + required `Name` with the getter suffixes `Opt` and none | the getters differ, but both yield `withName(String)` |
| optional string `name` + required integer `Name` | the signatures of their api methods differ, but both derive `isNameValid()` of the validator from the name `Name` |
| optional `name` + the required additional property `nameOpt` with the getter suffix `Opt` | both yield `getNameOpt()` |
| a property `sampleDto` next to the `allOf`, `oneOf` or `anyOf` member `SampleDto` | both yield `getSampleDto()` |
| a property `sampleDto` of the type `SampleDto` next to the composition member `SampleDto` with the `builderMethodPrefix` `set` | both yield the builder method `setSampleDto(SampleDto)` |
| a map property `additionalProperties` with the `builderMethodPrefix` `set` | its setter `setAdditionalProperties(Map)` has the same signature as the builder method of the additional properties |

The validation getter suffix `Json` is rejected as well, when the configuration is read: the JSON getter of every
property is named `get<Name>Json()`, so the validation getter of every property would have to be renamed.

### The NAME_COLLISION warning

The `NAME_COLLISION` warning is emitted only where the **api** of the dto changes, because that is the only case which
breaks code you wrote by hand:

* a property collides with `getPropertyCount()`, which is public and therefore renamed to `getPropertyCount1()`,
* a validation method is renamed while `validationMethods.modifier` makes the validation methods visible outside the
  dto - any modifier but `private`.

A moved violation property path may still break assertions in your tests, but it does not stop anything from
compiling. Like every warning it can be configured to fail the build, see [Warnings](030_warnings.md); users failing on
warnings are expected either to rename the property or to allow this particular warning:

```groovy
warnings {
    failOnNameCollision = false
}
```

### Framework methods

A framework method - one every dto carries regardless of its properties - is a contract name and cannot be renamed to
dodge a collision. Instead they live in a namespace no property can reach: since every method name derived from a
property carries `get`, `with` or `is`, a framework method carrying none of these prefixes can never collide.

There is one exception. Bean validation discovers constrained methods by the JavaBeans convention, so a method carrying
`@Valid`, `@AssertTrue`, `@AssertFalse`, `@NotNull`, `@Min` or `@Max` **must** keep a `get`/`is` prefix, or its
constraints are silently not evaluated. These methods therefore keep their prefixed name and remain collidable:

| Method | Annotation | On a collision |
|--------|------------|----------------|
| `getPropertyCount()` | `@Min` / `@Max` from `minProperties` / `maxProperties` | renamed with a counter, `NAME_COLLISION` warning |
| `getAdditionalProperties_()` | `@Valid`, plus `@JsonAnyGetter` for Jackson | renamed with a counter |
| `getOneOf()` / `getAnyOf()`, `getInvalidOneOf()` / `getInvalidAnyOf()` | `@Valid` | renamed with a counter |
| `get<Name>AsObject()` of a required additional property | `@NotNull` | renamed with a counter |
| `get<Name><suffix>()`, the deep validation getter of a required additional property | `@Valid` | renamed with a counter |
| `is<Name>Present()` and `is<Name>CorrectType()` of a required additional property | `@AssertTrue` | unreachable - no property produces these names |
| `isAllAdditionalPropertiesHaveCorrectType()` | `@AssertTrue` | unreachable - no property produces this name |
| `isValidAgainstNoOneOfSchema()`, `isValidAgainstMoreThanOneSchema()`, `isValidAgainstTheCorrectOneOfSchema()` and their `anyOf` counterparts | `@AssertFalse` / `@AssertTrue` | unreachable - no property produces these names |

`getPropertyCount()` is the one public method among them; the others are validation methods and renamed like the
validation getters, with a warning only if the validation methods are not private.

The `is...` methods cannot be reached by any property: every name derived from a property carries a `get` prefix or is
`is<Name>Present` / `is<Name>NotNull` / `is<Name>Null` of a property, which a required additional property of the same
name cannot sit next to.

The getter reading the internal value of a required additional property carries no constraint and is therefore named
`internal<Name>()`, without any of the prefixes a property produces.

### Accessors read across classes

A composed dto reads the properties of its member dtos through package-private accessors, e.g.
`getNameInternal2741988768()` and `getNameInternal2741988768Flag()`. The accessor is declared in the member dto and
called in the composed dto, and the two derive its name independently, each knowing only its own properties. The name
can therefore not be resolved against the names of the siblings like an anchor; instead it carries a fixed, improbable
suffix which no property name will realistically produce. The number is arbitrary but frozen, as the declaration and
the call site have to agree on it. The accessors are not meant to be called by your code, even though code in the
package of the generated dtos sees them.

### Resolution order

The names are resolved once per DTO, in a fixed order. Each step only ever renames the names it resolves, each name
avoiding the names taken before it:

1. **Contract names** are taken first and never renamed; a collision among them lets the generation fail, see
   [Failing the generation](#failing-the-generation).
2. **Public framework methods** avoid the contract names: `getPropertyCount()` is renamed on a collision.
3. **Fields** - the dto and its builder declare the same ones: the field of each property is named after the property
   and taken first, then the field holding the additional properties and the companion flag field of each property are
   resolved one after the other. Flag fields therefore avoid each other too, not only the property names.
4. **Anchors and validation methods**, resolved within the class declaring them:
    * in the DTO the JSON getter and then the validation getter of each property, followed by the `@Valid` getter of
      the additional properties, the `@Valid` getters of the compositions and the validation methods of the required
      additional properties,
    * in the builder the JSON setter of each property,
    * in the `Validator` the method validating the additional properties, which is derived from a name like the method
      validating a property, `is<Name>Valid()`.

Anchors also have to avoid **each other**, not only the contract names: e.g. with the validation getter suffix
`RawJson` the validation getter of `name` and the JSON getter of a sibling `nameRaw` both want `getNameRawJson()`. The
JSON setter is declared in the builder and resolved in that separate scope. Resolving in a fixed order keeps the
resulting names - which a violation property path shows - independent of the order the generators happen to run in.

### Which names a property occupies

A method name derived from a property always carries a prefix:

| Prefix | Methods |
|--------|---------|
| `get` | the api getters, the JSON getter, the validation getter |
| `with` | the withers |
| `is` | the `@AssertTrue` method of a companion flag |
| the configured `builderMethodPrefix` | the builder setters - **empty by default**, so the setters are named after the bare property (`name(...)`) unless a prefix such as `set` is configured |

Note that a property name is normalised before a method name is derived from it: `propertyCount` and `PropertyCount`
both yield `getPropertyCount()`, so two properties differing only in the case of their first letter collide even though
Java itself is case-sensitive. The generation fails for them whatever their types: even if the signatures of their api
methods differ - through the getter suffixes or the types of their parameters - both derive methods without parameters
from the same name, e.g. the method validating them, `isPropertyCountValid()`.
