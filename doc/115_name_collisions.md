## Name Collisions

Two properties of the same schema, or a property and a method the plugin always generates, may end up producing the
same Java name. This page lists the cases and how each is resolved, so that a surprising method name in the generated
code can be traced back to its cause (see
[Issue 438](https://github.com/muehmar/gradle-openapi-schema/issues/438)).

### Contract names and anchors

The distinction which drives every resolution below:

* A **contract name** is referenced from outside its declaration - an api getter, a wither, a builder setter, the
  getter and the builder setter of a required additional property, the getter of an `allOf` member, the builder method
  setting a member dto of a composition, a framework method. It is part of the api of the generated class and is therefore
  **never renamed**.
* An **anchor** is only ever declared and never referenced: the JSON getter, the JSON setter and the validation getter.
  Jackson is unaffected by their name because every serialized member carries an explicit `@JsonProperty` and
  auto-detection is switched off; bean validation is unaffected because the constraints sit on the method, not on its
  name. An anchor can therefore be renamed to dodge a collision.

The **private fields** - the companion flag field (the `private boolean` tracking whether a property is present or
explicitly `null`) and the field holding the additional properties - are only read within their own class, so they can
be renamed too. The same holds for the private methods the plugin generates for the additional properties: their
`@Valid` getter and the method validating them in the inner `Validator` class.

### Resolution order

The names are resolved once per DTO, in a fixed order. Each step only ever renames the names it resolves, each name
avoiding the names taken before it:

1. **Contract names** are taken first and never renamed. Two contract methods of the same class with the same
   signature - the same name and the same erasures of their parameter types - cannot be resolved and let the generation
   fail. Two methods sharing a name but differing in the erasures of their parameter types are legal overloads, e.g. the
   builder setters `setName_(List<Optional<String>>)` of a list `name` with nullable items and `setName_(String)` of a
   sibling `name_`. Two properties whose names differ only in the case of their first letter let the generation fail
   too, whatever their types, see [Which names a property occupies](#which-names-a-property-occupies).
2. **Public framework methods** avoid the contract names: `getPropertyCount()` is renamed on a collision.
3. **Fields** - the dto and its builder declare the same ones: the field of each property is named after the property
   and taken first, then the field holding the additional properties and the companion flag field of each property are
   resolved one after the other. Flag fields therefore avoid each other too, not only the property names.
4. **Anchors and private methods**, resolved within the class declaring them:
    * in the DTO the JSON getter and then the validation getter of each property, followed by the `@Valid` getter of
      the additional properties,
    * in the builder the JSON setter of each property,
    * in the `Validator` the method validating the additional properties, which is derived from a name like the method
      validating a property, `is<Name>Valid()`.

Anchors also have to avoid **each other**, not only the contract names: the JSON getter and the validation getter are
both declared in the dto, and a configured `validationMethods.getterSuffix` of `Json` makes the two of them anchor the
same plain name. The JSON setter is declared in the builder and resolved in that separate scope. Resolving in a fixed
order keeps the resulting names - which a violation property path shows - independent of the order the generators
happen to run in.

**A schema without a collision generates exactly the same code as before**: the plain name is always tried first, and
only a real collision triggers a rename.

### The cases

Grouped by what a collision costs you. Everything above the last five rows is resolved automatically;
the last five are not resolved.

| What collides | Case | Resolution | Visible to you |
|---|---|---|---|
| JSON getter / JSON setter of a property vs. the api of a sibling | 1, 2 | the anchor gets the lowest free counter appended | nothing - Jackson maps by the explicit `@JsonProperty` |
| Validation getter vs. the api of a sibling | 4 | the anchor gets the lowest free counter appended | the property path of a constraint violation |
| Companion flag field vs. a property | 5 | the field gets an underscore, then a counter | nothing - the `@AssertTrue` method keeps the plain flag name |
| Companion flag field vs. the flag field of a sibling | 5 | the later field gets an underscore, then a counter | nothing - the `@AssertTrue` method keeps the plain flag name |
| Field holding the additional properties vs. a property | 7 | the field gets an underscore, then a counter | nothing |
| `@Valid` getter of the additional properties vs. a property | 7 | the getter gets the lowest free counter appended | the property path of a constraint violation of an additional property |
| Method validating the additional properties vs. the one of a property | 7 | the name it is derived from gets an underscore | nothing |
| Cross-DTO accessor vs. the api of a sibling | 6 | the accessors carry the fixed suffix `Internal2741988768` | nothing - they are package-private |
| `getPropertyCount()` vs. a property | 7 | the method gets an underscore, then a counter, **and a `NAME_COLLISION` warning is emitted** | the api of the dto - code calling the method has to be adapted |
| A contract method vs. a contract method of a sibling with the same signature - api getter, wither, builder setter, getter or builder setter of a required additional property, getter of an `allOf` member | 3, 7 | **the generation fails** | - |
| Two properties whose names differ only in the case of their first letter, whatever their types | 3 | **the generation fails** | - |
| A builder setter vs. the builder method `setAdditionalProperties(Map)` or the builder method `set<Dto>(<Dto>)` setting a member dto of an `allOf`, `oneOf` or `anyOf` composition with the same signature | 7 | **the generation fails** | - |
| Another constrained framework method vs. a property | 7 | **not resolved** - the generated dto does not compile, see [Framework methods](#framework-methods) | - |
| A private validation method of a required additional property - `get<Name>AsObject()`, `is<Name>Present()`, `is<Name>CorrectType()` - vs. the api of a property | 7 | **not resolved** - the generated dto does not compile | - |

Examples:

| Case | Example |
|---|---|
| 1, 2 | `name` + `nameJson`: the anchors of `name` become `getNameJson1()` / `setNameJson1()`, the sibling keeps `getNameJson()` |
| 1, 4 | the same schema with `validationMethods.getterSuffix = "Json"`: both anchors of `name` want `getNameJson()`, so they become `getNameJson1()` and `getNameJson2()` |
| 4 | `name` + `name_`: the validation getter of `name` becomes `getName_1()`, the sibling keeps `getName_()` |
| 4 | a property named `point.` is sanitized to `point_`, so its validation getter becomes `getPoint_1()` |
| 5 | nullable `name` + `isNamePresent`: the flag field becomes `isNamePresent_`, the property keeps `isNamePresent` |
| 5 | optional `name` + optional and nullable `nameNot`: both flags are named `isNameNotNull`, the one of `nameNot` becomes `isNameNotNull_` |
| 6 | `name` + `isNameNotNull` in a `oneOf` member: the accessors are `getNameInternal2741988768()` and `...Flag()` |
| 7 | a property `propertyCount`: the framework method becomes `getPropertyCount_()`, the property keeps `getPropertyCount()` |
| 7 | a property `additionalProperties`: the field holding the additional properties becomes `additionalProperties_`, their `@Valid` getter `getAdditionalProperties_1()` - the validation getter of the property is `getAdditionalProperties_()` - and the method validating them `isAdditionalProperties_Valid()` |
| 7 | a string property `additionalProperties` with the `builderMethodPrefix` `set`: its setter `setAdditionalProperties(String)` overloads the builder method `setAdditionalProperties(Map)`, which is legal |
| 7 | a map property `additionalProperties` with the `builderMethodPrefix` `set`: its setter `setAdditionalProperties(Map)` has the same signature as the builder method of the additional properties - the generation fails |
| 3 | `propertyName` + `PropertyName` both yield `getPropertyName()` - the generation fails |
| 3 | optional `name` + required `Name` with the getter suffixes `Opt` and none: the getters differ, but both yield `withName(String)` - the generation fails |
| 3 | optional string `name` + required integer `Name`: the signatures of their api methods differ, but both derive `isNameValid()` of the validator from the name `Name` - the generation fails |
| 3 | optional `name` + the required additional property `nameOpt` with the getter suffix `Opt`: both yield `getNameOpt()` - the generation fails |
| 7 | a property `sampleDto` next to the `allOf` member `SampleDto`: both yield `getSampleDto()` - the generation fails |
| 7 | a property `sampleDto` of the type `SampleDto` next to the composition member `SampleDto` with the `builderMethodPrefix` `set`: both yield the builder method `setSampleDto(SampleDto)` - the generation fails |
| 7 | a required and not-nullable property `nameAsObject` next to the required additional property `name`: both yield `getNameAsObject()` - not resolved, rename the property. With the default getter suffixes the getter of any other property carries a suffix, e.g. `getNameAsObjectOpt()`, and does not collide |

The `NAME_COLLISION` warning is emitted only where the **api** of the dto changes, because that is
the only case which breaks code you wrote by hand. A moved violation property path may still break
assertions in your tests, but it does not stop anything from compiling. Like every warning it can be
configured to fail the build, see [Warnings](030_warnings.md); users failing on warnings are
expected either to rename the property or to allow this particular warning:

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
`@Valid`, `@AssertTrue`, `@AssertFalse`, `@Min` or `@Max` **must** keep a `get`/`is` prefix, or its constraints are
silently not evaluated. These methods therefore keep their prefixed name and remain collidable:

| Method | Annotation | On a collision |
|--------|------------|----------------|
| `getPropertyCount()` | `@Min` / `@Max` from `minProperties` / `maxProperties` | renamed, `NAME_COLLISION` warning |
| `getAdditionalProperties_()` | `@Valid`, plus `@JsonAnyGetter` for Jackson | renamed - it is private, hence no warning |
| `isAllAdditionalPropertiesHaveCorrectType()` | `@AssertTrue` | unreachable - no property produces this name |
| `isValidAgainstNoOneOfSchema()`, `isValidAgainstMoreThanOneSchema()`, `isValidAgainstTheCorrectOneOfSchema()` and their `anyOf` counterparts | `@AssertFalse` / `@AssertTrue` | unreachable - no property produces these names |
| `getOneOf()` / `getAnyOf()`, `getInvalidOneOf()` / `getInvalidAnyOf()` | `@Valid` | **not resolved** - the generation does not compile |

`getPropertyCount()` is the one public method which is resolved: a property colliding with it renames the method,
appending an underscore and then a counter - the same rule as for a companion flag field. It is public, so the rename
emits the `NAME_COLLISION` warning. `getAdditionalProperties_()` is private and renamed like an anchor.

The `is...` methods cannot be reached by any property: every name derived from a property carries a `get` prefix or is
`is<Name>Present` / `is<Name>NotNull` / `is<Name>Null`.

The remaining methods in the table are **not** resolved yet: a `oneOf` branch carrying a required and not-nullable
property `oneOf` or `invalidOneOf` generates a duplicate method and the dto does not compile. With the default getter
suffixes only the getter of a required and not-nullable property carries no suffix, the getter of an optional or a
nullable one, e.g. `getOneOfOpt()`, does not collide. Rename the property in the specification, or map it to a
different name, until this is resolved.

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
from the same name, e.g. the method validating them, `isPropertyCountValid()`. For this particular name it is
additionally a collision with the generated `getPropertyCount()`.
