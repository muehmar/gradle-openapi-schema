package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.list;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.stringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.objectPojo;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.OPTIONAL;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.REQUIRED;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultValidationMethods;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaRequiredAdditionalProperty;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaTypes;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.type.StringType;
import com.github.muehmar.gradle.openapi.generator.settings.GetterSuffixesBuilder;
import com.github.muehmar.gradle.openapi.generator.settings.JsonSupport;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import org.junit.jupiter.api.Test;

/**
 * Two properties, or a property and a method generated for every dto, may produce the same method
 * or field. Instead of generating a dto which does not compile, the generation fails with a message
 * naming the colliding properties, see issue #438.
 */
class NameCollisionsTest {

  private final ObjectPojoGenerator generator = new ObjectPojoGenerator();

  @Test
  void generatePojo_when_apiGettersOfTwoPropertiesCollide_then_generationFails() {
    // A property name is normalised before the getter name is derived from it.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("propertyName"), requiredStringNamed("PropertyName"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    // The complete message, as the user sees it when the generation fails.
    assertEquals(
        String.format(
            "Cannot create DTO ObjectPojo1Dto: The method 'getPropertyName()' is generated for each "
                + "of the property 'propertyName', the property 'PropertyName'. Rename one of the "
                + "properties in the specification or map one of them to a different Java name "
                + "with a propertyNameMapping, e.g.:%n"
                + "%n"
                + "propertyNameMapping {%n"
                + "    dtoName = \"InvoiceDto\"%n"
                + "    propertyName = \"PropertyName\"%n"
                + "    javaName = \"<a different name>\"%n"
                + "}"),
        exception.getMessage());
  }

  @Test
  void generatePojo_when_siblingNamedAfterTheJsonGetter_then_generationFails() {
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameJson"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(exception, "'getNameJson()'", "'name'", "'nameJson'");
  }

  @Test
  void generatePojo_when_siblingNamedAfterTheJsonGetterWithoutJsonSupport_then_noCollision() {
    // Without a json library neither the json getter nor the json setter is generated.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameJson"));

    assertDoesNotThrow(
        () ->
            generator.generate(
                pojo, defaultTestSettings().withJsonSupport(JsonSupport.NONE), javaWriter()));
  }

  @Test
  void generatePojo_when_siblingNamedAfterTheValidationGetter_then_generationFails() {
    // The validation getter getName_() of 'name' is the api getter of 'name_'. Every property of
    // an object carries a validation getter, also one without constraints.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(exception, "'getName_()'", "'name'", "'name_'");
  }

  @Test
  void generatePojo_when_siblingNamedAfterTheValidationGetterWithoutValidation_then_noCollision() {
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));

    assertDoesNotThrow(
        () ->
            generator.generate(
                pojo, defaultTestSettings().withEnableValidation(false), javaWriter()));
  }

  @Test
  void generatePojo_when_siblingNamedAfterThePresenceFlag_then_generationFails() {
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", REQUIRED, NULLABLE), requiredStringNamed("isNamePresent"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(exception, "The field 'isNamePresent'", "'name'", "'isNamePresent'");
  }

  @Test
  void generatePojo_when_flagsOfTwoPropertiesAreNamedAlike_then_generationFails() {
    // The optional 'name' and the optional and nullable 'nameNot' both carry a flag isNameNotNull.
    final JavaObjectPojo pojo =
        objectPojo(
            stringNamed("name", OPTIONAL, NOT_NULLABLE),
            stringNamed("nameNot", OPTIONAL, NULLABLE));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(exception, "The field 'isNameNotNull'", "'name'", "'nameNot'");
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheFrameworkMethod_then_generationFails() {
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("propertyCount"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(
        exception,
        "'getPropertyCount()'",
        "the method returning the number of properties",
        "propertyName = \"propertyCount\"");
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheAdditionalProperties_then_generationFails() {
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("additionalProperties"));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(
        exception, "'getAdditionalProperties()'", "the getter of the additional properties");
  }

  @Test
  void generatePojo_when_siblingNamedAfterTheFlagGetterOfAOneOfMember_then_generationFails() {
    // A oneOf dto reads the presence flag of the optional 'name' with getIsNameNotNull(), which is
    // the getter of the sibling 'isNameNotNull'.
    final JavaObjectPojo variant =
        objectPojo(
                stringNamed("name", OPTIONAL, NOT_NULLABLE), requiredStringNamed("isNameNotNull"))
            .withName(JavaPojoNames.fromNameAndSuffix("Variant", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.oneOfPojo(variant);

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(exception, "'getIsNameNotNull()'", "'name'", "'isNameNotNull'");
  }

  @Test
  void generatePojo_when_propertyNamedAfterTheGetterOfAnAllOfMember_then_generationFails() {
    final JavaObjectPojo sample =
        objectPojo(stringNamed("foo", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("Sample", "Dto"));
    final JavaObjectPojo branch =
        objectPojo(requiredStringNamed("sampleDto"))
            .withName(JavaPojoNames.fromNameAndSuffix("Branch", "Dto"));

    final JavaObjectPojo pojo = JavaPojos.allOfPojo(sample, branch);

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(
        exception, "'getSampleDto()'", "the getter of the allOf member SampleDto", "'sampleDto'");
  }

  @Test
  void generatePojo_when_requiredAdditionalPropertyNamedAfterTheGetterOfAProperty_then_fails() {
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", OPTIONAL, NOT_NULLABLE))
            .withRequiredAdditionalProperties(
                PList.single(
                    JavaRequiredAdditionalProperty.fromNameAndType(
                        Name.ofString("nameOpt"), JavaTypes.stringType())));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultSuffixesSettings());

    assertMessageContains(
        exception,
        "'getNameOpt()'",
        "the property 'name'",
        "the required additional property 'nameOpt'",
        "propertyName = \"name\"");
  }

  @Test
  void generatePojo_when_containerSetterAndSetterOfSiblingAreNamedAlike_then_noCollision() {
    // The list with nullable items carries setList_(List<Optional<String>>), the sibling 'list_'
    // the setter setList_(String): legal overloads with different parameter types. Validation is
    // disabled, as the validation getter getList_() of 'list' would be the getter of 'list_'.
    final JavaObjectPojo pojo =
        objectPojo(
            list(StringType.noFormat().withNullability(NULLABLE), REQUIRED, NOT_NULLABLE)
                .withPropertyName(PropertyName.fromString("list")),
            requiredStringNamed("list_"));

    final PojoSettings settings =
        defaultTestSettings().withEnableValidation(false).withBuilderMethodPrefix("set");

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    assertTrue(content.contains("setList_(List<Optional<String>> list)"), content);
    assertTrue(content.contains("setList_(String list_)"), content);
  }

  @Test
  void generatePojo_when_getterSuffixIsTheSuffixOfTheJsonGetter_then_generationFails() {
    // The api getter getNameJson() of 'name' is its json getter at the same time.
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("name"));

    final PojoSettings settings =
        defaultTestSettings()
            .withGetterSuffixes(
                GetterSuffixesBuilder.create()
                    .requiredSuffix("Json")
                    .requiredNullableSuffix("")
                    .optionalSuffix("")
                    .optionalNullableSuffix("")
                    .build());

    final OpenApiGeneratorException exception = assertFails(pojo, settings);

    assertMessageContains(exception, "'getNameJson()'", "the property 'name', the property 'name'");
  }

  @Test
  void
      generatePojo_when_propertyNamedAfterTheInternalGetterOfARequiredAdditionalProperty_then_fails() {
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("nameInternal"))
            .withRequiredAdditionalProperties(
                PList.single(
                    JavaRequiredAdditionalProperty.fromNameAndType(
                        Name.ofString("name"), JavaTypes.stringType())));

    final OpenApiGeneratorException exception = assertFails(pojo, defaultTestSettings());

    assertMessageContains(
        exception,
        "'getNameInternal()'",
        "the property 'nameInternal'",
        "the required additional property 'name'");
  }

  @Test
  void generatePojo_when_validationGetterSuffixIsTheSuffixOfTheJsonGetter_then_generationFails() {
    // The validation getter getNameJson() of 'name' is its json getter at the same time.
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("name"));

    final PojoSettings settings =
        defaultTestSettings()
            .withValidationMethods(defaultValidationMethods().withGetterSuffix("Json"));

    final OpenApiGeneratorException exception = assertFails(pojo, settings);

    assertMessageContains(exception, "'getNameJson()'", "the property 'name', the property 'name'");
  }

  @Test
  void generatePojo_when_validationGetterSuffixIsJsonWithoutJsonSupport_then_noCollision() {
    final JavaObjectPojo pojo = objectPojo(requiredStringNamed("name"));

    final PojoSettings settings =
        defaultTestSettings()
            .withJsonSupport(JsonSupport.NONE)
            .withValidationMethods(defaultValidationMethods().withGetterSuffix("Json"));

    assertDoesNotThrow(() -> generator.generate(pojo, settings, javaWriter()));
  }

  private OpenApiGeneratorException assertFails(JavaObjectPojo pojo, PojoSettings settings) {
    return assertThrows(
        OpenApiGeneratorException.class, () -> generator.generate(pojo, settings, javaWriter()));
  }

  private static void assertMessageContains(
      OpenApiGeneratorException exception, String... fragments) {
    for (String fragment : fragments) {
      assertTrue(exception.getMessage().contains(fragment), exception.getMessage());
    }
  }

  private static JavaPojoMember requiredStringNamed(String name) {
    return stringNamed(name, REQUIRED, NOT_NULLABLE);
  }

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
}
