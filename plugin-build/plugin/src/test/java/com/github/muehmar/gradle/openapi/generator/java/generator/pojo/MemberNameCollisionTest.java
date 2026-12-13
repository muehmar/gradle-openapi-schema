package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.DtoSetterGenerator.dtoSetterGenerator;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.integer;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.list;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.map;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.requiredStringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.stringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.objectPojo;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.OPTIONAL;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.REQUIRED;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultValidationMethods;
import static com.github.muehmar.gradle.openapi.snapshot.SnapshotUtil.writerSnapshot;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import au.com.origin.snapshots.Expect;
import au.com.origin.snapshots.annotations.SnapshotName;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaRequiredAdditionalProperty;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaObjectType;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaTypes;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.type.StringType;
import com.github.muehmar.gradle.openapi.generator.settings.GetterSuffixesBuilder;
import com.github.muehmar.gradle.openapi.generator.settings.JavaModifier;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.snapshot.SnapshotTest;
import com.github.muehmar.gradle.openapi.warnings.Warning;
import com.github.muehmar.gradle.openapi.warnings.WarningType;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.writer.Writer;
import org.junit.jupiter.api.Test;

/**
 * The names generated for a property must not collide with the names generated for one of its
 * siblings, see issue #438.
 */
@SnapshotTest
class MemberNameCollisionTest {

  private Expect expect;

  @Test
  @SnapshotName("jsonAnchorCollidingWithApiAccessorOfSibling")
  void generatePojo_when_siblingNamedAfterTheJsonAnchor_then_anchorsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameJson"));

    final PojoSettings settings = defaultTestSettings().withEnableValidation(false);

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("jsonAnchorsWithBuilderMethodPrefixOfTheGetters")
  void generatePojo_when_builderPrefixIsGet_then_dtoAndBuilderAnchorsResolvedIndependently() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // With this prefix the setters are named like the getters, so both scopes must stay apart.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameJson"));

    final PojoSettings settings =
        defaultTestSettings().withEnableValidation(false).withBuilderMethodPrefix("get");

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("validationGetterCollidingWithApiAccessorOfSibling")
  void generatePojo_when_siblingNamedAfterTheValidationGetter_then_anchorsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("presenceFlagFieldCollidingWithPropertyOfSibling")
  void generatePojo_when_siblingNamedAfterThePresenceFlag_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", REQUIRED, NULLABLE), requiredStringNamed("isNamePresent"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("notNullFlagFieldCollidingWithPropertyOfSibling")
  void generatePojo_when_siblingNamedAfterTheNotNullFlag_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo pojo =
        objectPojo(
            stringNamed("name", OPTIONAL, NOT_NULLABLE), requiredStringNamed("isNameNotNull"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("nullFlagFieldCollidingWithPropertyOfSibling")
  void generatePojo_when_siblingNamedAfterTheNullFlag_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", OPTIONAL, NULLABLE), requiredStringNamed("isNameNull"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("flagFieldCollidingWithFlagFieldOfSibling")
  void generatePojo_when_flagsOfTwoPropertiesAreNamedAlike_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The not-null flag of 'name' and the null flag of 'nameNot' are both named isNameNotNull.
    final JavaObjectPojo pojo =
        objectPojo(
            stringNamed("name", OPTIONAL, NOT_NULLABLE),
            stringNamed("nameNot", OPTIONAL, NULLABLE));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("additionalPropertiesCollidingWithProperty")
  void generatePojo_when_propertyNamedAfterTheAdditionalProperties_then_privateNamesRenamed() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The field holding the additional properties, the method of the validator validating them and
    // their @Valid getter getAdditionalProperties_() - which is also the validation getter of the
    // property - are private and give way to the property.
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("additionalProperties"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("typedAdditionalPropertiesCollidingWithProperty")
  void generatePojo_when_propertyNamedAfterTypedAdditionalProperties_then_renamedFieldIsRead() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // Typed additional properties let the dto validate the type of each of them, which has to read
    // the renamed field holding them, not the property.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("additionalProperties"))
            .withAdditionalProperties(JavaAdditionalProperties.allowedFor(JavaTypes.integerType()));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("flagAccessorCollidingWithApiAccessorOfSiblingOnComposedDto")
  void generatePojo_when_siblingNamedAfterTheFlagAccessor_then_accessorsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The parent's builder reads the flag accessor across classes, so it cannot be renamed.
    final JavaObjectPojo variant =
        objectPojo(
                stringNamed("name", OPTIONAL, NOT_NULLABLE), requiredStringNamed("isNameNotNull"))
            .withName(JavaPojoNames.fromNameAndSuffix("Variant", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.oneOfPojo(variant);

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("frameworkMethodCollidingWithProperty")
  void generatePojo_when_propertyNamedAfterFrameworkMethod_then_frameworkMethodRenamed() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // getPropertyCount() must stay getter-shaped for bean validation, hence it is renamed with a
    // counter to getPropertyCount1(), leaving getPropertyCount_() to the validation getter.
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("propertyCount"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  void generatePojo_when_apiGettersOfTwoPropertiesCollide_then_generationFails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // A property name is normalised before the getter name is derived from it.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("propertyName"), requiredStringNamed("PropertyName"));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, defaultTestSettings(), javaWriter()));

    // The complete message, as the user sees it when the generation fails.
    assertEquals(
        "Cannot create DTO ObjectPojo1Dto: The method 'getPropertyName()' is generated for each of "
            + "the property 'PropertyName', the property 'propertyName'. The method is part of the "
            + "api of the dto and can therefore not be renamed, hence rename one of the properties "
            + "or configure different getter suffixes.",
        exception.getMessage());
  }

  @Test
  void generatePojo_when_normalisedNamesOfPropertiesWithDifferentNecessityCollide_then_fails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The getters differ - getNameOpt() and getName() - but the withers and the builder setters of
    // the two properties do not, and both are part of the api.
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", OPTIONAL, NOT_NULLABLE), requiredStringNamed("Name"));

    final PojoSettings settings =
        defaultTestSettings()
            .withGetterSuffixes(
                GetterSuffixesBuilder.create()
                    .requiredSuffix("")
                    .requiredNullableSuffix("")
                    .optionalSuffix("Opt")
                    .optionalNullableSuffix("")
                    .build());

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, settings, javaWriter()));

    assertTrue(exception.getMessage().contains("'name'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'Name'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("withName("), exception.getMessage());
    assertFalse(exception.getMessage().contains("getter suffixes"), exception.getMessage());
  }

  @Test
  void generatePojo_when_normalisedNamesOfPropertiesWithDifferentTypesCollide_then_fails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The api methods of the two properties have different signatures - getNameOpt() and getName(),
    // withName(String) and withName(Integer) - but both properties derive further methods from
    // their normalised name, e.g. isNameValid() of the validator, which have no parameters.
    final JavaObjectPojo pojo =
        objectPojo(
            stringNamed("name", OPTIONAL, NOT_NULLABLE),
            integer(REQUIRED, NOT_NULLABLE).withName(JavaName.fromString("Name")));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, defaultSuffixesSettings(), javaWriter()));

    assertTrue(exception.getMessage().contains("'name'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'Name'"), exception.getMessage());
    assertTrue(
        exception.getMessage().contains("differ only in the case of their first letter"),
        exception.getMessage());
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheGetterOfAnAllOfMember_then_generationFails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // getSampleDto() is the public getter of the allOf member SampleDto and the api getter of the
    // property 'sampleDto' at the same time, neither of which may be renamed.
    final JavaObjectPojo sample =
        objectPojo(stringNamed("foo", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("Sample", "Dto"));
    final JavaObjectPojo branch =
        objectPojo(requiredStringNamed("sampleDto"))
            .withName(JavaPojoNames.fromNameAndSuffix("Branch", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.allOfPojo(sample, branch);

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, defaultTestSettings(), javaWriter()));

    assertTrue(exception.getMessage().contains("getSampleDto()"), exception.getMessage());
    assertTrue(
        exception.getMessage().contains("the getter of the allOf member SampleDto"),
        exception.getMessage());
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheBuilderSetterOfAnAllOfMember_then_generationFails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The builder sets the allOf member SampleDto with setSampleDto(SampleDto), which is called by
    // the staged builder, and the optional property 'sampleDto' of the type SampleDto has a setter
    // of the same signature. The getters differ through the suffix of the optional property.
    final JavaObjectPojo sample =
        objectPojo(stringNamed("foo", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("Sample", "Dto"));
    final JavaObjectPojo holder =
        objectPojo(
                stringNamed("sampleDto", OPTIONAL, NOT_NULLABLE)
                    .withJavaType(JavaObjectType.fromObjectPojo(sample)))
            .withName(JavaPojoNames.fromNameAndSuffix("Holder", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.allOfPojo(sample, holder);

    final PojoSettings settings = defaultSuffixesSettings().withBuilderMethodPrefix("set");

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, settings, javaWriter()));

    assertTrue(exception.getMessage().contains("setSampleDto(SampleDto)"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'sampleDto'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("SampleDto"), exception.getMessage());
  }

  @Test
  void generatePojo_when_requiredAdditionalPropertyNamedAfterTheGetterOfAProperty_then_fails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The required additional property 'nameOpt' has the public getter getNameOpt(), which is the
    // getter of the optional property 'name' too.
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", OPTIONAL, NOT_NULLABLE))
            .withRequiredAdditionalProperties(
                PList.single(
                    JavaRequiredAdditionalProperty.fromNameAndType(
                        Name.ofString("nameOpt"), JavaTypes.stringType())));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, defaultSuffixesSettings(), javaWriter()));

    assertTrue(exception.getMessage().contains("getNameOpt()"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'name'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'nameOpt'"), exception.getMessage());
  }

  @Test
  void generatePojo_when_mapPropertyNamedAfterTheAdditionalPropertiesSetter_then_generationFails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // With the prefix 'set', the setter of the map property and the public builder method
    // setAdditionalProperties(Map) of the additional properties share the same erasure, and both
    // are part of the api of the builder.
    final JavaObjectPojo pojo =
        objectPojo(
            map(StringType.noFormat(), StringType.noFormat(), REQUIRED, NOT_NULLABLE)
                .withName(JavaName.fromString("additionalProperties")));

    final PojoSettings settings = defaultTestSettings().withBuilderMethodPrefix("set");

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, settings, javaWriter()));

    assertTrue(exception.getMessage().contains("setAdditionalProperties("), exception.getMessage());
    assertTrue(exception.getMessage().contains("builderMethodPrefix"), exception.getMessage());
    assertFalse(exception.getMessage().contains("getter suffixes"), exception.getMessage());
  }

  @Test
  void generatePojo_when_stringPropertyNamedAfterTheAdditionalPropertiesSetter_then_overloaded() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // setAdditionalProperties(String) of the property overloads the builder method
    // setAdditionalProperties(Map) of the additional properties, which is legal.
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("additionalProperties"));

    final PojoSettings settings = defaultTestSettings().withBuilderMethodPrefix("set");

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    assertTrue(content.contains("setAdditionalProperties(String additionalProperties)"), content);
    assertTrue(
        content.contains("setAdditionalProperties(Map<String, Object> additionalProperties)"),
        content);
  }

  @Test
  void generatePojo_when_containerSetterAndSetterOfSiblingAreNamedAlike_then_overloaded() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The list with nullable items carries setName_(List<Optional<String>>), the sibling 'name_'
    // the setter setName_(String): legal overloads with different parameter types.
    final JavaObjectPojo pojo =
        objectPojo(
            list(StringType.noFormat().withNullability(NULLABLE), REQUIRED, NOT_NULLABLE)
                .withName(JavaName.fromString("list")),
            requiredStringNamed("list_"));

    final PojoSettings settings = defaultTestSettings().withBuilderMethodPrefix("set");

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    assertTrue(content.contains("setList_(List<Optional<String>> list)"), content);
    assertTrue(content.contains("setList_(String list_)"), content);
  }

  @Test
  void generatePojo_when_optionalContainerMethodsAndOnesOfSiblingShareTheErasure_then_fails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // Both properties are optional, hence the withers withList_ and the setters setList_ are
    // overloaded with one taking an Optional - e.g. withList_(Optional<List<Optional<String>>>) and
    // withList_(Optional<String>) - which share the same erasure.
    final JavaObjectPojo pojo =
        objectPojo(
            list(StringType.noFormat().withNullability(NULLABLE), OPTIONAL, NOT_NULLABLE)
                .withName(JavaName.fromString("list")),
            stringNamed("list_", OPTIONAL, NOT_NULLABLE));

    final PojoSettings settings = defaultTestSettings().withBuilderMethodPrefix("set");

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, settings, javaWriter()));

    assertTrue(exception.getMessage().contains("withList_(Optional)"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'list'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("'list_'"), exception.getMessage());
  }

  @Test
  @SnapshotName("dtoSetterReadingTheFlagAccessorAcrossClasses")
  void generateDtoSetter_when_siblingNamedAfterTheFlagAccessor_then_callSiteMatchesDeclaration() {
    final Generator<JavaObjectPojo, PojoSettings> generator = dtoSetterGenerator();

    // The call site derives the name from a different JavaPojoMember than the declaration.
    final JavaObjectPojo variant =
        objectPojo(
                stringNamed("name", OPTIONAL, NOT_NULLABLE), requiredStringNamed("isNameNotNull"))
            .withName(JavaPojoNames.fromNameAndSuffix("Variant", "Dto"));

    final Writer writer =
        generator.generate(JavaPojos.oneOfPojo(variant), defaultTestSettings(), javaWriter());

    expect.toMatchSnapshot(writerSnapshot(writer));
  }

  @Test
  @SnapshotName("conversionMethodReadingFlagFieldsOfTheParent")
  void generatePojo_when_parentRenamesAFlagField_then_conversionMethodUsesTheParentsFieldNames() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // Only the parent has both, hence only the parent renames the flag field of 'name'.
    final JavaObjectPojo branchA =
        objectPojo(stringNamed("name", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("BranchA", "Dto"));
    final JavaObjectPojo branchB =
        objectPojo(requiredStringNamed("isNameNotNull"))
            .withName(JavaPojoNames.fromNameAndSuffix("BranchB", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.allOfPojo(branchA, branchB);

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  /** The getter suffixes the plugin uses by default. */
  private static PojoSettings defaultSuffixesSettings() {
    return defaultTestSettings()
        .withGetterSuffixes(
            GetterSuffixesBuilder.create()
                .requiredSuffix("")
                .requiredNullableSuffix("Opt")
                .optionalSuffix("Opt")
                .optionalNullableSuffix("Tristate")
                .build());
  }

  @Test
  @SnapshotName("jsonAndValidationAnchorsOfSiblingsColliding")
  void generatePojo_when_validationGetterOfAPropertyIsTheJsonGetterOfASibling_then_noCollision() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // With this suffix the validation getter of 'name' and the json getter of 'nameRaw' plainly
    // resolve to getNameRawJson(): the anchors have to avoid each other, not only the api.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameRaw"));

    final PojoSettings settings =
        defaultTestSettings()
            .withValidationMethods(defaultValidationMethods().withGetterSuffix("RawJson"));

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheGetterOfAOneOfMember_then_generationFails() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // getSampleDto() is the public getter of the oneOf member SampleDto and the getter of the
    // flattened property 'sampleDto' at the same time, neither of which may be renamed.
    final JavaObjectPojo sample =
        objectPojo(stringNamed("foo", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("Sample", "Dto"));
    final JavaObjectPojo branch =
        objectPojo(requiredStringNamed("sampleDto"))
            .withName(JavaPojoNames.fromNameAndSuffix("Branch", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.oneOfPojo(sample, branch);

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> generator.generate(pojo, defaultTestSettings(), javaWriter()));

    assertTrue(exception.getMessage().contains("getSampleDto()"), exception.getMessage());
    assertTrue(
        exception.getMessage().contains("the getter of the oneOf member SampleDto"),
        exception.getMessage());
  }

  @Test
  void resolve_when_validationMethodsArePublicAndOneIsRenamed_then_nameCollisionWarning() {
    // The validation getter of 'name' is renamed from getName_() to getName_1(). Being public, the
    // rename changes the api of the dto.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));
    final PojoSettings settings =
        defaultTestSettings()
            .withValidationMethods(defaultValidationMethods().withModifier(JavaModifier.PUBLIC));

    final PList<Warning> warnings = pojo.getNames(settings).getWarnings();

    assertEquals(PList.single(WarningType.NAME_COLLISION), warnings.map(Warning::getType));
    assertTrue(warnings.head().getMessage().contains("getName_()"), warnings.head().getMessage());
    assertTrue(warnings.head().getMessage().contains("getName_1()"), warnings.head().getMessage());
  }

  @Test
  void resolve_when_validationMethodsArePrivateAndOneIsRenamed_then_noWarning() {
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));

    assertEquals(PList.empty(), pojo.getNames(defaultTestSettings()).getWarnings());
  }

  @Test
  @SnapshotName("compositionValidationMethodsCollidingWithProperties")
  void generatePojo_when_propertiesNamedAfterTheValidationGettersOfAOneOf_then_gettersRenamed() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // getOneOf() and getInvalidOneOf() of the oneOf dto are the getters of the flattened
    // properties of its member too. The validation getters are renamed with a counter.
    final JavaObjectPojo leaf =
        objectPojo(requiredStringNamed("oneOf"), requiredStringNamed("invalidOneOf"))
            .withName(JavaPojoNames.fromNameAndSuffix("Leaf", "Dto"));

    final String content =
        generator
            .generate(JavaPojos.oneOfPojo(leaf), defaultTestSettings(), javaWriter())
            .asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("requiredAdditionalPropertyValidationMethodsCollidingWithProperties")
  void generatePojo_when_propertiesNamedAfterMethodsOfARequiredAdditionalProperty_then_resolved() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The validation method getNameAsObject() of the required additional property 'name' is the
    // api getter of 'nameAsObject' too and is renamed. Its internal getter internalName() carries
    // no prefix a property produces and does not collide with the api getter of 'nameInternal'.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("nameAsObject"), requiredStringNamed("nameInternal"))
            .withRequiredAdditionalProperties(
                PList.single(
                    JavaRequiredAdditionalProperty.fromNameAndType(
                        Name.ofString("name"), JavaTypes.stringType())));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }
}
