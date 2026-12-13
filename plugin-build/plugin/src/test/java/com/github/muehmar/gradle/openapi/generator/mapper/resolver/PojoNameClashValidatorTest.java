package com.github.muehmar.gradle.openapi.generator.mapper.resolver;

import static com.github.muehmar.gradle.openapi.generator.model.name.ComponentNames.componentName;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.model.Nullability;
import com.github.muehmar.gradle.openapi.generator.model.Pojo;
import com.github.muehmar.gradle.openapi.generator.model.name.ComponentName;
import com.github.muehmar.gradle.openapi.generator.model.pojo.EnumPojo;
import com.github.muehmar.gradle.openapi.generator.settings.PojoNameMapping;
import org.junit.jupiter.api.Test;

class PojoNameClashValidatorTest {

  @Test
  void validate_when_identicalPojosWithTheSameName_then_returnsThemUnchanged() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("Address", "Dto"), "street"),
            pojo(componentName("Address", "Dto"), "street"),
            pojo(componentName("User", "Dto"), "name"));

    assertEquals(pojos, PojoNameClashValidator.validate(pojos));
  }

  @Test
  void validate_when_differentPojosWithTheSameSchemaName_then_throwsSeveralFilesMessage() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("Address", "Dto"), "street"),
            pojo(componentName("Address", "Dto"), "city"));

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, () -> PojoNameClashValidator.validate(pojos));

    assertEquals(
        "Cannot create DTO AddressDto: The schema Address is defined differently in several "
            + "specification files. Rename the schema in all but one of the specifications so "
            + "that the DTO names differ.",
        exception.getMessage());
  }

  @Test
  void validate_when_inlineSchemaLeadsToTheSameName_then_throwsInlineMessage() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("LocationAddress", "Dto", "Location.address"), "street"),
            pojo(componentName("LocationAddress", "Dto"), "city"));

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, () -> PojoNameClashValidator.validate(pojos));

    assertEquals(
        "Cannot create DTO LocationAddressDto: The different schemas [Location.address, "
            + "LocationAddress] lead to the same DTO name. The DTO name of an inline schema is "
            + "derived from the schema and the property it is defined in. Rename the properties "
            + "or schemas in the specification so that the DTO names differ. Note that a "
            + "propertyNameMapping changes only the Java name of a property, not the name of a "
            + "DTO derived from it.",
        exception.getMessage());
  }

  @Test
  void validate_when_componentSchemasLeadToTheSameJavaName_then_throwsGenericMessage() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("Foo-Bar", "Dto"), "street"),
            pojo(componentName("Foo_Bar", "Dto"), "city"));

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, () -> PojoNameClashValidator.validate(pojos));

    assertEquals(
        "Cannot create DTO Foo_BarDto: The different schemas [Foo-Bar, Foo_Bar] lead to the same "
            + "DTO name. Rename the schemas in the specification so that the DTO names differ.",
        exception.getMessage());
  }

  @Test
  void applyNameMapping_when_mappingLeadsToTheSameName_then_throwsNameMappingMessage() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("LocationAddress", "Dto"), "street"),
            pojo(componentName("LocationAddr", "Dto"), "city"));

    final PojoNameMapping mapping = PojoNameMapping.replaceConstant("Address", "Addr");
    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> PojoNameClashValidator.applyNameMapping(pojos, mapping));

    assertEquals(
        "Cannot create DTO LocationAddrDto: The schema name mappings (constantSchemaNameMapping) "
            + "map the different DTOs [LocationAddrDto, LocationAddressDto] of the schemas "
            + "[LocationAddr, LocationAddress] to the same name. Adjust the mappings so that the "
            + "DTO names differ.",
        exception.getMessage());
  }

  @Test
  void applyNameMapping_when_noClash_then_returnsMappedPojos() {
    final PList<Pojo> pojos =
        PList.of(
            pojo(componentName("LocationAddress", "Dto"), "street"),
            pojo(componentName("User", "Dto"), "city"));

    final PList<Pojo> mappedPojos =
        PojoNameClashValidator.applyNameMapping(
            pojos, PojoNameMapping.replaceConstant("Address", "Addr"));

    assertEquals(
        PList.of("LocationAddrDto", "UserDto"),
        mappedPojos.map(pojo -> pojo.getName().getPojoName().asString()));
  }

  private static Pojo pojo(ComponentName name, String member) {
    return EnumPojo.of(name, "", Nullability.NOT_NULLABLE, PList.of(member));
  }
}
