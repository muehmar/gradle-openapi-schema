## Name Collisions

Two properties of the same schema may end up producing the same Java name, e.g. `propertyName` and `PropertyName`,
which both yield the getter `getPropertyName()`. Different schemas may end up producing the same DTO name. This page
describes how to resolve these collisions.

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
`getPropertyNameUpper()`, and its violations are reported as `propertyNameUpper_`.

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
