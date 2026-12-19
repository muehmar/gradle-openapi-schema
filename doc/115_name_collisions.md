## Name Collisions

Every method and field the plugin generates for a property is derived from the name of the property. Two properties of
the same schema, or a property and a method the plugin generates for every DTO, may therefore end up producing the same
Java name, e.g. `propertyName` and `PropertyName`, which both yield the getter `getPropertyName()`. Different schemas
may end up producing the same DTO name as well. This page describes these collisions and how to resolve them (see
[Issue 438](https://github.com/muehmar/gradle-openapi-schema/issues/438)).

### Colliding property names

The plugin never renames a generated method or field to dodge a collision. If a DTO would declare the same getter or
field twice, the generation fails with a message naming the colliding properties, instead of generating code which does
not compile:

```
Cannot create DTO SampleDto: The method 'getPropertyName()' is generated for each of the property 'propertyName', the
property 'PropertyName'. Rename one of the properties in the specification or map one of them to a different Java name
with a propertyNameMapping, e.g.:

propertyNameMapping {
    dtoName = "SampleDto"
    propertyName = "PropertyName"
    javaName = "<a different name>"
}
```

Rename one of the properties in the specification or, if the specification cannot be changed, map one of them to a
different Java name, see [Mapping a property to a different Java name](#mapping-a-property-to-a-different-java-name).

These collisions are rare, as they need two oddly related property names. The names a property occupies:

| Name | Generated for |
|------|---------------|
| `get<Name><suffix>()` | the getter, with the configured [getter suffix](010_configuration.md#getter-suffixes) |
| `get<Name>Or(<default>)` | the getter with a default value of an optional or a required and nullable property |
| `get<Name>Json()` | the getter used for the serialization, if a JSON library is used |
| `get<Name>_()` | the getter carrying the constraints, with the configured [validation getter suffix](010_configuration.md#validation) (default `_`), if validation is enabled |
| `with<Name>(...)` | the withers |
| `<prefix><Name>(...)`, `<prefix><Name>Json(...)` | the setters of the builder, with the configured `builderMethodPrefix` - **empty by default**, i.e. `name(...)` |
| `is<Name>Present`, `is<Name>NotNull`, `is<Name>Null` | the fields tracking whether an optional or nullable property is present or `null`, and the methods validating them |

A property name is capitalised before a name is derived from it, so two properties whose names differ only in the case
of their first letter usually collide. The same holds for the configured suffixes: e.g. the getter suffix or the
validation getter suffix `Json` lets the getters of every property collide with its JSON getter.

Examples which let the generation fail:

| Properties | Colliding name |
|------------|----------------|
| `propertyName` + `PropertyName` | `getPropertyName()` |
| `name` + `nameJson` | `getNameJson()`, the getter used for the serialization of `name` |
| `name` + `name_` | `getName_()`, the getter carrying the constraints of `name` |
| optional `name` + `nameOpt` with the getter suffix `Opt` | `getNameOpt()` |
| required and nullable `name` + `isNamePresent` | the field `isNamePresent` |
| optional `name` + optional and nullable `nameNot` | the field `isNameNotNull` of both |
| `propertyCount` | `getPropertyCount()`, the number of present properties every DTO carries |
| `additionalProperties` | `getAdditionalProperties()` and the field holding the additional properties |
| `sampleDto` next to the `allOf`, `oneOf` or `anyOf` member `SampleDto` | `getSampleDto()`, the getter of the member |

The check covers the getters and the fields of a DTO, which is where these collisions show up. A collision which only
affects other methods, e.g. two builder setters with the same signature, is not detected and lets the compilation of the
generated code fail instead; it is resolved the same way.

### Mapping a property to a different Java name

A `propertyNameMapping` (see [Configuration](010_configuration.md#property-name-mappings)) gives a property a
different Java name while its JSON name stays the name in the specification. Every generated identifier of the property
is derived from the Java name instead, so mapping one of two colliding properties resolves the collision. E.g. the
properties `propertyName` and `PropertyName` of the `SampleDto` both yield `getPropertyName()`:

```groovy
propertyNameMapping {
    dtoName = "SampleDto"
    propertyName = "PropertyName"
    javaName = "propertyNameUpper"
}
```

`propertyName` keeps `getPropertyName()`, while `PropertyName` is serialized as `"PropertyName"` but read with
`getPropertyNameUpper()`, and its violations are reported as `propertyNameUpper_`. The same resolves a property
`sampleDto` next to the composition member `SampleDto`: map the property, as the getter of the member is derived from
the name of the DTO.

A composed DTO takes over the Java name from the DTO declaring the property. A property declared by several DTOs of a
composition - e.g. by two `allOf` members, or the discriminator declared by every `oneOf` member - ends up as a single
property of the composed DTO and has to be mapped to the **same** Java name in every DTO declaring it; if it is mapped
in only some of them, or to different names, the generation fails.

A copy of a DTO, which is created if an `allOf` composition makes properties of a referenced schema required (e.g. the
`RootSampleDto` for the `SampleDto`), inherits the mappings of the DTO it is copied from, see
[Property Name Mappings](010_configuration.md#property-name-mappings).

Two names cannot be changed with a `propertyNameMapping`:

* a required additional property, i.e. a property which is only listed in `required` without a definition,
* the name of a DTO derived from an inline object schema: it is still derived from the name of the property in the
  specification, see [Two schemas with the same DTO name](#two-schemas-with-the-same-dto-name).

### Two schemas with the same DTO name

Every DTO is written to a file named after its class. The generation fails if two different schemas lead to the same
DTO name, or if two different classes would be written to the same file, with a message naming the schemas. This
happens if

* two inline schemas derive the same DTO name - the name of an inline schema is derived from the schema and the
  property it is defined in, e.g. the inline objects of the properties `address` and `Address` of `Location` both
  derive `LocationAddressDto`,
* an inline schema derives the name of a schema in the components section, e.g. the property `address` of `Location`
  next to a schema `LocationAddress`, even if both have the same content,
* the same schema name is defined differently in several specification files,
* two schema names differ only in characters which are escaped in the class name, e.g. `Foo-Bar` and `Foo_Bar`,
* the `constantSchemaNameMapping`s map different DTOs to the same name,
* a schema is named like a DTO which is derived from another schema while generating the code, e.g. a schema
  `UserRequest` next to a schema `User` with `readOnly` or `writeOnly` properties, for which the DTOs `UserRequestDto`
  and `UserResponseDto` are generated too, or a schema `RootSample` next to the DTO `RootSampleDto` generated for the
  member `Sample` of the `allOf` composition of `Root` if the composition makes properties of `Sample` required,
* an `allOf` marks different properties of a referenced schema as required depending on the property through which
  it is reached, e.g. it requires `street` of the `Address` referenced by `home`, but `city` of the same `Address`
  referenced by `work`. Declare the required properties in the referenced schema itself or use distinct schemas for
  these properties.

In the other cases, rename the properties or schemas in the specification, or adjust the schema name mappings, so that
the DTO names differ. A `propertyNameMapping` does not help here, as it changes only the Java name of a property, not
the name of a DTO derived from it. The same schema reached several times, e.g. a schema of a remote specification referenced from
several places, results in identical DTOs and is not a clash.
