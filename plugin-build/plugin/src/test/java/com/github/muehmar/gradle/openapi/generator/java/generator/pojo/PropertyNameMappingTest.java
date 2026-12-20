package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.stringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.withMappedJavaName;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.objectPojo;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.OPTIONAL;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.REQUIRED;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.name.ComponentNames.componentName;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import au.com.origin.snapshots.Expect;
import au.com.origin.snapshots.annotations.SnapshotName;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos;
import com.github.muehmar.gradle.openapi.generator.model.AdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.model.PojoMember;
import com.github.muehmar.gradle.openapi.generator.model.PojoMemberXml;
import com.github.muehmar.gradle.openapi.generator.model.PojoXml;
import com.github.muehmar.gradle.openapi.generator.model.PropertyScope;
import com.github.muehmar.gradle.openapi.generator.model.Type;
import com.github.muehmar.gradle.openapi.generator.model.constraints.Constraints;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.name.SchemaName;
import com.github.muehmar.gradle.openapi.generator.model.pojo.EnumPojo;
import com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojo;
import com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojoBuilder;
import com.github.muehmar.gradle.openapi.generator.model.type.ArrayType;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumObjectType;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumType;
import com.github.muehmar.gradle.openapi.generator.settings.PropertyNameMapping;
import com.github.muehmar.gradle.openapi.generator.settings.TypeMappings;
import com.github.muehmar.gradle.openapi.snapshot.SnapshotTest;
import org.junit.jupiter.api.Test;

/**
 * A property mapped to a different Java name derives every identifier from the mapped name, while
 * its JSON name stays the name in the specification, see issue #443.
 */
@SnapshotTest
class PropertyNameMappingTest {

  private Expect expect;

  @Test
  @SnapshotName("mappedProperties")
  void generatePojo_when_propertiesMapped_then_identifiersDeriveFromTheMappedNames() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // 'value' and 'Value' would both generate setValue() and withValue(), mapping 'Value' to
    // 'valueUpper' resolves the collision.
    final JavaObjectPojo pojo = objectPojo(valueMember(), mappedValueMember(), mandatoryMember());

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("composedDtoInheritingMappedProperties")
  void generatePojo_when_allOfMemberMapsProperties_then_composedDtoUsesTheMappedNames() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    final JavaObjectPojo flags =
        objectPojo(valueMember(), mappedValueMember(), mandatoryMember())
            .withName(JavaPojoNames.fromNameAndSuffix("Flags", "Dto"))
            .withSchemaName(SchemaName.ofString("Flags"));
    final JavaObjectPojo extra =
        objectPojo(stringNamed("extra", OPTIONAL, NOT_NULLABLE))
            .withName(JavaPojoNames.fromNameAndSuffix("Extra", "Dto"))
            .withSchemaName(SchemaName.ofString("Extra"));
    final JavaObjectPojo pojo = JavaPojos.allOfPojo(flags, extra);

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("mappedPropertiesWithInlineEnums")
  void generatePojo_when_propertiesWithInlineEnumsMapped_then_enumsNamedAfterTheMappedNames() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // The inline enums of 'status' and 'Status' are both named StatusEnum in the specification,
    // mapping 'Status' renames its enums after the mapped name. The enum of the component 'Role'
    // is generated as its own dto and keeps its name.
    final EnumType statusEnum =
        EnumType.ofNameAndMembers(Name.ofString("StatusEnum"), PList.of("active", "inactive"));
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Object", "Dto"))
            .description("")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(
                PList.of(
                    member("status", statusEnum),
                    member("Status", ArrayType.ofItemType(statusEnum, NOT_NULLABLE)),
                    member(
                        "statusHistory",
                        ArrayType.ofItemType(
                            EnumType.ofNameAndMembers(
                                Name.ofString("StatusHistoryEnum"), PList.of("old", "new")),
                            NOT_NULLABLE)),
                    member(
                        "role",
                        EnumObjectType.ofEnumPojo(
                            EnumPojo.of(
                                componentName("Role", "Dto"),
                                "",
                                NOT_NULLABLE,
                                PList.of("admin", "user"))))))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(AdditionalProperties.anyTypeAllowed())
            .build();
    final TypeMappings typeMappings =
        TypeMappings.ofPropertyNameMappings(
            new PropertyNameMapping("ObjectDto", "Status", "statusList"),
            new PropertyNameMapping("ObjectDto", "statusHistory", "history"),
            new PropertyNameMapping("ObjectDto", "role", "userRole"));
    final JavaObjectPojo pojo =
        (JavaObjectPojo) JavaObjectPojo.wrap(objectPojo, typeMappings).getDefaultPojo();

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    assertTrue(content.contains("public enum StatusEnum "), content);
    assertTrue(content.contains("public enum StatusListEnum "), content);
    assertTrue(content.contains("public enum HistoryEnum "), content);
    assertFalse(content.contains("enum StatusHistoryEnum "), content);
    expect.toMatchSnapshot(content);
  }

  private static PojoMember member(String name, Type type) {
    return new PojoMember(
        Name.ofString(name),
        "",
        type,
        PropertyScope.DEFAULT,
        OPTIONAL,
        PojoMemberXml.noDefinition());
  }

  private static JavaPojoMember valueMember() {
    return stringNamed("value", OPTIONAL, NOT_NULLABLE);
  }

  private static JavaPojoMember mappedValueMember() {
    return withMappedJavaName(
        stringNamed("Value", OPTIONAL, NULLABLE), JavaName.fromString("valueUpper"));
  }

  private static JavaPojoMember mandatoryMember() {
    return withMappedJavaName(
        stringNamed("nullableRequired", REQUIRED, NULLABLE), JavaName.fromString("mandatory"));
  }
}
