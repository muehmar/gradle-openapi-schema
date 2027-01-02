package com.github.muehmar.gradle.openapi.generator.settings;

import static com.github.muehmar.gradle.openapi.generator.model.name.PojoNames.pojoName;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PojoSettingsTest {

  @Test
  void getUtilPackageName_when_called_then_utilSubPackageOfDtoPackage() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withPackageName(PackageName.fromString("com.example.api.model"));

    assertEquals("com.example.api.model.util", settings.getUtilPackageName().getName());
  }

  @Test
  void pojoNameMapping_when_called_then_mappingAppliedInOrder() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withPojoNameMappings(
                new PojoNameMappings(
                    Stream.of(
                            new ConstantNameMapping("User", "Per.son"),
                            new ConstantNameMapping(".", ""))
                        .collect(Collectors.toList())));

    final PojoNameMapping pojoNameMapping = settings.pojoNameMapping();

    final PojoName pojoName = pojoName("User", "Dto");
    final PojoName mappedPojoName = pojoNameMapping.map(pojoName);

    assertEquals("PersonDto", mappedPojoName.asString());
  }

  @Test
  void validate_when_emptyValidationGetterSuffix_then_throws() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withEnableValidation(true)
            .withValidationMethods(
                TestPojoSettings.defaultValidationMethods().withGetterSuffix(""));

    final IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, settings::validate);

    assertTrue(exception.getMessage().contains("getterSuffix"), exception.getMessage());
  }

  @Test
  void validate_when_emptyValidationGetterSuffixAndValidationDisabled_then_doesNotThrow() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withEnableValidation(false)
            .withValidationMethods(
                TestPojoSettings.defaultValidationMethods().withGetterSuffix(""));

    assertDoesNotThrow(settings::validate);
  }

  // Mixing Jackson generations would require the conflicting dialects
  // com.fasterxml.* and tools.* in the same generated sources, so validate()
  // rejects it with an IllegalArgumentException -- the same way other fatal
  // config errors are raised (e.g. unsupported values in SingleSchemaExtension).
  @Test
  void validate_when_jsonSupportJackson2AndXmlSupportJackson3_then_throws() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withJsonSupport(JsonSupport.JACKSON_2)
            .withXmlSupport(XmlSupport.JACKSON_3);

    assertThrows(IllegalArgumentException.class, settings::validate);
  }

  // Same as above, opposite direction (jsonSupport=JACKSON_3, xmlSupport=JACKSON_2).
  @Test
  void validate_when_jsonSupportJackson3AndXmlSupportJackson2_then_throws() {
    final PojoSettings settings =
        TestPojoSettings.defaultTestSettings()
            .withJsonSupport(JsonSupport.JACKSON_3)
            .withXmlSupport(XmlSupport.JACKSON_2);

    assertThrows(IllegalArgumentException.class, settings::validate);
  }

  @Test
  void validate_when_sameOrNoJacksonGenerations_then_doesNotThrow() {
    assertDoesNotThrow(
        () ->
            TestPojoSettings.defaultTestSettings()
                .withJsonSupport(JsonSupport.JACKSON_2)
                .withXmlSupport(XmlSupport.JACKSON_2)
                .validate());
    assertDoesNotThrow(
        () ->
            TestPojoSettings.defaultTestSettings()
                .withJsonSupport(JsonSupport.JACKSON_3)
                .withXmlSupport(XmlSupport.JACKSON_3)
                .validate());
    assertDoesNotThrow(
        () ->
            TestPojoSettings.defaultTestSettings()
                .withJsonSupport(JsonSupport.NONE)
                .withXmlSupport(XmlSupport.JACKSON_2)
                .validate());
    assertDoesNotThrow(
        () ->
            TestPojoSettings.defaultTestSettings()
                .withJsonSupport(JsonSupport.JACKSON_3)
                .withXmlSupport(XmlSupport.NONE)
                .validate());
    assertDoesNotThrow(
        () ->
            TestPojoSettings.defaultTestSettings()
                .withJsonSupport(JsonSupport.NONE)
                .withXmlSupport(XmlSupport.NONE)
                .validate());
  }
}
