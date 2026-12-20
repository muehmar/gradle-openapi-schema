package com.github.muehmar.gradle.openapi.writer;

import static com.github.muehmar.gradle.openapi.generator.model.name.ComponentNames.componentName;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.GeneratorFactory;
import com.github.muehmar.gradle.openapi.generator.PojoGenerator;
import com.github.muehmar.gradle.openapi.generator.model.PojoMembers;
import com.github.muehmar.gradle.openapi.generator.model.Pojos;
import com.github.muehmar.gradle.openapi.generator.model.PropertyScope;
import com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojo;
import com.github.muehmar.gradle.openapi.generator.settings.Language;
import com.github.muehmar.gradle.openapi.writer.GeneratedFileClashValidator.OriginatedFile;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class GeneratedFileClashValidatorTest {
  private static final Path USER_DTO = Path.of("com/github/muehmar/UserDto.java");
  private static final Path ADDRESS_DTO = Path.of("com/github/muehmar/AddressDto.java");

  @Test
  void validate_when_differentPaths_then_allFilesReturned() {
    final GeneratedFile userDto = new GeneratedFile(USER_DTO, "class UserDto {}");
    final GeneratedFile addressDto = new GeneratedFile(ADDRESS_DTO, "class AddressDto {}");

    final PList<GeneratedFile> files =
        GeneratedFileClashValidator.validate(
            PList.of(
                OriginatedFile.ofSchema("User", userDto),
                OriginatedFile.ofSchema("Address", addressDto)));

    assertEquals(PList.of(userDto, addressDto), files);
  }

  @Test
  void validate_when_samePathAndIdenticalContent_then_noClash() {
    final GeneratedFile userDto = new GeneratedFile(USER_DTO, "class UserDto {}");

    final PList<GeneratedFile> files =
        GeneratedFileClashValidator.validate(
            PList.of(
                OriginatedFile.ofSchema("User", userDto),
                OriginatedFile.ofSchema("User", userDto)));

    assertEquals(PList.of(userDto, userDto), files);
  }

  @Test
  void validate_when_samePathAndDifferentContent_then_throwsWithClearMessage() {
    final PList<OriginatedFile> files =
        PList.of(
            OriginatedFile.ofSchema("User", new GeneratedFile(USER_DTO, "class UserDto {}")),
            OriginatedFile.ofSchema("Address", new GeneratedFile(ADDRESS_DTO, "")),
            OriginatedFile.ofSchema("Person", new GeneratedFile(USER_DTO, "class UserDto { }")),
            OriginatedFile.ofSchema("User", new GeneratedFile(USER_DTO, "class UserDto {}")));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class, () -> GeneratedFileClashValidator.validate(files));

    assertEquals(
        "Cannot create class UserDto: Different classes with this name are generated from "
            + "[schema Person, schema User], which would overwrite each other in the file "
            + USER_DTO
            + ". Besides the DTO of each schema, DTOs are derived from the schemas, e.g. the "
            + "Request and Response DTOs of a schema with readOnly or writeOnly properties or the "
            + "DTOs named after a schema and a member of its allOf composition. Rename the schemas "
            + "in the specification or adjust the schema name mappings "
            + "(constantSchemaNameMapping) so that the class names differ.",
        exception.getMessage());
  }

  @Test
  void validate_when_requestDtoOfSchemaWithReadOnlyPropertyAndSchemaNamedLikeIt_then_throws() {
    final ObjectPojo user =
        Pojos.objectPojo(
                PList.of(
                    PojoMembers.requiredString(PropertyScope.READ_ONLY),
                    PojoMembers.requiredBirthdate()))
            .withName(componentName("User", "Dto"));
    final ObjectPojo userRequest =
        Pojos.objectPojo(PList.of(PojoMembers.requiredUsername()))
            .withName(componentName("UserRequest", "Dto"));
    final PojoGenerator generator = GeneratorFactory.create(Language.JAVA).getPojoGenerator();

    final PList<OriginatedFile> files =
        PList.of(user, userRequest)
            .flatMap(
                pojo ->
                    generator
                        .generatePojo(pojo, defaultTestSettings())
                        .map(
                            file ->
                                OriginatedFile.ofSchema(
                                    pojo.getName().getSchemaName().asString(), file)));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class, () -> GeneratedFileClashValidator.validate(files));

    assertEquals(
        "Cannot create class UserRequestDto: Different classes with this name are generated from "
            + "[schema User, schema UserRequest]",
        exception.getMessage().substring(0, exception.getMessage().indexOf(", which")));
  }
}
