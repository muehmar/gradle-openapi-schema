package com.github.muehmar.gradle.openapi.generator.java.model.pojo;

import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.byteArrayMember;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.optionalBirthdate;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.optionalString;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.requiredEmail;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.requiredInteger;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.withMappedJavaName;
import static com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoNames.fromNameAndSuffix;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.objectPojo;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.oneOfPojo;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.sampleObjectPojo1;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.sampleObjectPojo2;
import static com.github.muehmar.gradle.openapi.generator.java.model.type.JavaTypes.anyType;
import static com.github.muehmar.gradle.openapi.generator.java.model.type.JavaTypes.stringType;
import static com.github.muehmar.gradle.openapi.generator.model.AdditionalProperties.anyTypeAllowed;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.REQUIRED;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.name.ComponentNames.componentName;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.java.model.PojoType;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAllOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAnyOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAnyOfCompositions;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaDiscriminator;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaOneOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaOneOfCompositions;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMembers;
import com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.auxiliary.MultiPojoContainer;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.auxiliary.SinglePojoContainer;
import com.github.muehmar.gradle.openapi.generator.java.model.promotion.PojoPromotionResult;
import com.github.muehmar.gradle.openapi.generator.java.model.promotion.PromotableMembers;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaEnumType;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaTypes;
import com.github.muehmar.gradle.openapi.generator.model.PojoMember;
import com.github.muehmar.gradle.openapi.generator.model.PojoMembers;
import com.github.muehmar.gradle.openapi.generator.model.PojoXml;
import com.github.muehmar.gradle.openapi.generator.model.PropertyScope;
import com.github.muehmar.gradle.openapi.generator.model.composition.Discriminator;
import com.github.muehmar.gradle.openapi.generator.model.composition.DiscriminatorType;
import com.github.muehmar.gradle.openapi.generator.model.composition.UntypedDiscriminator;
import com.github.muehmar.gradle.openapi.generator.model.constraints.Constraints;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.name.SchemaName;
import com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojo;
import com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojoBuilder;
import com.github.muehmar.gradle.openapi.generator.model.type.ArrayType;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumType;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumTypeBuilder;
import com.github.muehmar.gradle.openapi.generator.model.type.StringType;
import com.github.muehmar.gradle.openapi.generator.settings.FormatTypeMapping;
import com.github.muehmar.gradle.openapi.generator.settings.PropertyNameMapping;
import com.github.muehmar.gradle.openapi.generator.settings.TypeMappings;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class JavaObjectPojoTest {

  @Test
  void create_when_pojosHaveMembersWithSameNameButDifferentJavaType_then_throwsException() {
    final JavaPojoMember member = requiredInteger();
    final JavaObjectPojo pojo1 = JavaPojos.objectPojo(PList.single(member));
    final JavaObjectPojo pojo2 = JavaPojos.objectPojo(member.withJavaType(JavaTypes.stringType()));
    final JavaObjectPojoBuilder.Builder builder =
        JavaObjectPojoBuilder.create()
            .name(fromNameAndSuffix("Object", "Dto"))
            .schemaName(SchemaName.ofString("Object"))
            .description("")
            .members(JavaPojoMembers.fromMembers(PList.of(requiredEmail())))
            .type(PojoType.DEFAULT)
            .requiredAdditionalProperties(PList.empty())
            .additionalProperties(JavaAdditionalProperties.anyTypeAllowed())
            .pojoXml(JavaPojoXml.noXmlDefinition())
            .constraints(Constraints.empty())
            .andOptionals()
            .anyOfComposition(JavaAnyOfComposition.fromPojos(NonEmptyList.of(pojo1, pojo2)));

    assertThrows(OpenApiGeneratorException.class, builder::build);
  }

  @Test
  void create_when_pojosHaveMembersWithSameNameButInlineEnumsInArray_then_throwsException() {
    // Two subschemas both defining the same property as an array of an inline enum results in two
    // distinct nested enum classes (SubOneDto.ColorEnum and SubTwoDto.ColorEnum), hence the
    // property can not be pulled up into the parent DTO and the composition gets rejected.
    final JavaPojoMember member =
        TestJavaPojoMembers.requiredColorEnum()
            .withJavaType(
                JavaType.wrap(
                    ArrayType.ofItemType(
                        EnumType.ofNameAndMembers(
                            Name.ofString("Color"), PList.of("yellow", "red")),
                        NOT_NULLABLE),
                    TypeMappings.empty()));

    final JavaObjectPojo pojo1 =
        JavaPojos.objectPojo(PList.single(member))
            .withName(fromNameAndSuffix("SubOne", "Dto"))
            .withMembers(JavaPojoMembers.fromMembers(PList.single(member)));
    final JavaObjectPojo pojo2 =
        JavaPojos.objectPojo(PList.single(member))
            .withName(fromNameAndSuffix("SubTwo", "Dto"))
            .withMembers(JavaPojoMembers.fromMembers(PList.single(member)));

    final JavaObjectPojoBuilder.Builder builder =
        JavaObjectPojoBuilder.create()
            .name(fromNameAndSuffix("Object", "Dto"))
            .schemaName(SchemaName.ofString("Object"))
            .description("")
            .members(JavaPojoMembers.fromMembers(PList.empty()))
            .type(PojoType.DEFAULT)
            .requiredAdditionalProperties(PList.empty())
            .additionalProperties(JavaAdditionalProperties.anyTypeAllowed())
            .pojoXml(JavaPojoXml.noXmlDefinition())
            .constraints(Constraints.empty())
            .andOptionals()
            .oneOfComposition(JavaOneOfComposition.fromPojos(NonEmptyList.of(pojo1, pojo2)));

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, builder::build);
    assertTrue(exception.getMessage().contains("color"));
  }

  @Test
  void create_when_discriminatorPropertyMappedWithoutConversion_then_throwsException() {
    // A mapping without conversion replaces the enum entirely by the custom type, but there is no
    // way to convert the discriminator value of the specification into that type.
    final TypeMappings typeMappings =
        TypeMappings.ofSingleFormatTypeMapping(
            new FormatTypeMapping(
                "color", "com.github.muehmar.gradle.openapi.CustomColor", Optional.empty()));
    final JavaPojoMember mappedDiscriminator =
        TestJavaPojoMembers.requiredColorEnum()
            .withJavaType(
                JavaType.wrap(
                    EnumTypeBuilder.createFull()
                        .name(Name.ofString("Color"))
                        .members(PList.of("yellow", "orange"))
                        .nullability(NOT_NULLABLE)
                        .legacyNullability(NOT_NULLABLE)
                        .format("color")
                        .build(),
                    typeMappings));

    final Map<String, Name> mapping = new HashMap<>();
    mapping.put("yellow", Name.ofString("Yellow"));
    final UntypedDiscriminator untypedDiscriminator =
        UntypedDiscriminator.fromPropertyName(mappedDiscriminator.getName().getOriginalName())
            .withMapping(Optional.of(mapping));

    final JavaObjectPojo subPojo =
        objectPojo(PList.single(mappedDiscriminator))
            .withSchemaName(SchemaName.ofString("Yellow"))
            .withName(fromNameAndSuffix("Yellow", "Dto"))
            .withMembers(JavaPojoMembers.fromMembers(PList.single(mappedDiscriminator)));

    final JavaOneOfComposition composition =
        JavaOneOfCompositions.fromPojosAndDiscriminator(
            NonEmptyList.single(subPojo),
            untypedDiscriminator,
            DiscriminatorType.fromEnumType(
                EnumType.ofNameAndMembers(Name.ofString("Color"), PList.of("yellow", "orange"))));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () -> JavaPojos.oneOfPojo(composition).withName(fromNameAndSuffix("OneOf", "Dto")));

    assertTrue(exception.getMessage().contains("color"));
    assertTrue(exception.getMessage().contains("conversion"));
  }

  @Test
  void getAllMembers_when_pojosHaveSameMembers_then_onlyDistinctMembersReturned() {
    final JavaObjectPojo sampleObjectPojo1 = sampleObjectPojo1();
    final JavaObjectPojo sampleObjectPojo2 = sampleObjectPojo2();
    final JavaObjectPojo objectPojo = JavaPojos.anyOfPojo(sampleObjectPojo1, sampleObjectPojo2);

    final PList<JavaPojoMember> members = objectPojo.getAllMembers();

    assertEquals(
        6, sampleObjectPojo1.getAllMembers().size() + sampleObjectPojo2.getAllMembers().size());
    assertEquals(5, members.size());
    assertEquals(
        "stringVal,intVal,doubleVal,birthdate,email",
        members.map(JavaPojoMember::getName).mkString(","));
  }

  @Test
  void wrap_when_objectPojosWithAllPropertiesDefaultScope_then_singlePojoWithTypeDefaultCreated() {
    final PojoMember pojoMember = PojoMembers.requiredString(PropertyScope.DEFAULT);
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Object", "Dto"))
            .description("Description")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(PList.single(pojoMember))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(anyTypeAllowed())
            .build();

    final NonEmptyList<JavaObjectPojo> javaObjectPojos =
        JavaObjectPojo.wrap(objectPojo, TypeMappings.empty())
            .asList()
            .map(JavaObjectPojo.class::cast);

    assertEquals(1, javaObjectPojos.size());
    assertEquals(PojoType.DEFAULT, javaObjectPojos.head().getType());
    assertEquals("ObjectDto", javaObjectPojos.head().getClassName().asString());
  }

  @Test
  void
      wrap_when_objectPojosWithNonDefaultPropertyScopes_then_threePojoTypesCreatedWithCorrectMembers() {
    final PojoMember pojoMember1 = PojoMembers.requiredString(PropertyScope.READ_ONLY);
    final PojoMember pojoMember2 = PojoMembers.requiredBirthdate(PropertyScope.WRITE_ONLY);
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Object", "Dto"))
            .description("Description")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(PList.of(pojoMember1, pojoMember2))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(anyTypeAllowed())
            .build();

    final NonEmptyList<JavaObjectPojo> javaObjectPojos =
        JavaObjectPojo.wrap(objectPojo, TypeMappings.empty())
            .asList()
            .map(JavaObjectPojo.class::cast);

    assertEquals(3, javaObjectPojos.size());

    final Optional<JavaObjectPojo> defaultPojo =
        javaObjectPojos.toPList().find(pojo -> pojo.getType().equals(PojoType.DEFAULT));
    final Optional<JavaObjectPojo> responsePojo =
        javaObjectPojos.toPList().find(pojo -> pojo.getType().equals(PojoType.RESPONSE));
    final Optional<JavaObjectPojo> requestPojo =
        javaObjectPojos.toPList().find(pojo -> pojo.getType().equals(PojoType.REQUEST));

    assertTrue(defaultPojo.isPresent());
    assertTrue(requestPojo.isPresent());
    assertTrue(responsePojo.isPresent());

    assertEquals(2, defaultPojo.get().getMembers().size());
    assertEquals(1, requestPojo.get().getMembers().size());
    assertEquals(1, responsePojo.get().getMembers().size());
    assertEquals(
        pojoMember1.getName(), responsePojo.get().getMembers().head().getName().getOriginalName());
    assertEquals(
        pojoMember2.getName(), requestPojo.get().getMembers().head().getName().getOriginalName());

    assertEquals("ObjectDto", defaultPojo.get().getClassName().asString());
    assertEquals("ObjectResponseDto", responsePojo.get().getClassName().asString());
    assertEquals("ObjectRequestDto", requestPojo.get().getClassName().asString());
  }

  @Test
  void
      getComposedMembers_when_composedPojoWithSameMemberInDifferentPojo_then_stringValMemberReturnedOnlyOnce() {
    final JavaObjectPojo pojo =
        JavaPojos.anyOfPojo(sampleObjectPojo1())
            .withOneOfComposition(
                Optional.of(JavaOneOfComposition.fromPojos(NonEmptyList.of(sampleObjectPojo2()))));

    final PList<JavaPojoMember> composedMembers = pojo.getComposedMembers();

    assertEquals(
        PList.of("birthdate", "doubleVal", "email", "intVal", "stringVal"),
        composedMembers
            .map(JavaPojoMember::getName)
            .map(JavaName::asString)
            .sort(Comparator.comparing(Function.identity())));
  }

  @Test
  void getAllMembers_when_nestedComposedPojo_then_correctOuterClassUsedForEnumClassName() {
    final JavaObjectPojo oneOfPojoWithEnum =
        oneOfPojo(
            objectPojo(TestJavaPojoMembers.requiredColorEnum())
                .withName(fromNameAndSuffix("ColorPojo", "Dto")));

    final JavaObjectPojo pojo =
        JavaPojos.anyOfPojo(oneOfPojoWithEnum)
            .withMembers(
                JavaPojoMembers.fromMembers(
                    PList.single(TestJavaPojoMembers.requiredDirectionEnum())));

    final PList<JavaPojoMember> members = pojo.getAllMembers();

    assertEquals(2, members.size());
    assertEquals(
        PList.of("Direction", "ColorPojoDto.Color"),
        members.map(m -> enumClassNameOrElseQualifiedClassName(m.getJavaType())));
  }

  private static String enumClassNameOrElseQualifiedClassName(JavaType javaType) {
    return javaType instanceof JavaEnumType
        ? ((JavaEnumType) javaType).getEnumClassName().asString()
        : javaType.getQualifiedClassName().asString();
  }

  @Test
  void getRequiredPropertyCount_when_noRequiredAdditionalProperties_then_requiredMemberCount() {
    final JavaObjectPojo javaObjectPojo =
        objectPojo(requiredEmail(), requiredInteger(), optionalString());

    assertEquals(2, javaObjectPojo.getRequiredMemberCount());
  }

  @Test
  void
      getRequiredPropertyCount_when_hasRequiredAdditionalProperties_then_countIncludesRequiredAdditionalProperties() {
    final JavaRequiredAdditionalProperty requiredAdditionalProperty =
        new JavaRequiredAdditionalProperty(PropertyName.fromString("addProp"), stringType());
    final JavaObjectPojo noRequiredAdditionalProperties =
        objectPojo(requiredEmail(), requiredInteger(), optionalString());
    final JavaObjectPojo javaObjectPojo =
        noRequiredAdditionalProperties.withRequiredAdditionalProperties(
            PList.single(requiredAdditionalProperty));

    assertEquals(3, javaObjectPojo.getRequiredMemberCount());
  }

  @Test
  void promote_when_emptyPromotableProperties_then_noPromotionApplied() {
    final JavaObjectPojo pojo = sampleObjectPojo1();

    final PromotableMembers emptyPromotableProperties = PromotableMembers.fromPojo(objectPojo());

    final PojoPromotionResult promotionResult =
        pojo.promote(JavaPojoNames.patientName(), emptyPromotableProperties);

    assertEquals(new PojoPromotionResult(pojo, PList.empty()), promotionResult);
  }

  @Test
  void promote_when_pojoWithAllCompositions_then_promotedCorrectly() {
    final JavaRequiredAdditionalProperty requiredBirthdateAddProp =
        new JavaRequiredAdditionalProperty(optionalBirthdate().getPropertyName(), anyType());
    final JavaRequiredAdditionalProperty requiredStringAddProp =
        new JavaRequiredAdditionalProperty(optionalString().getPropertyName(), anyType());

    final JavaObjectPojo allOfSubPojo =
        JavaPojos.objectPojo(optionalString(), requiredEmail())
            .withName(JavaPojoNames.fromNameAndSuffix("AllOfSub", "Dto"))
            .withRequiredAdditionalProperties(PList.of(requiredBirthdateAddProp));

    final JavaObjectPojo oneOfSubPojo =
        JavaPojos.objectPojo(requiredInteger())
            .withName(JavaPojoNames.fromNameAndSuffix("OneOfSub", "Dto"))
            .withRequiredAdditionalProperties(PList.of(requiredBirthdateAddProp));

    final JavaObjectPojo anyOfSubPojo =
        JavaPojos.objectPojo(byteArrayMember())
            .withName(JavaPojoNames.fromNameAndSuffix("AnyOfSub", "Dto"))
            .withRequiredAdditionalProperties(PList.of(JavaRequiredAdditionalProperties.prop4()));

    final JavaObjectPojo pojo =
        JavaPojos.objectPojo(optionalBirthdate())
            .withName(JavaPojoNames.fromNameAndSuffix("Parent", "Dto"))
            .withRequiredAdditionalProperties(
                PList.of(JavaRequiredAdditionalProperties.prop2(), requiredStringAddProp))
            .withAllOfComposition(
                Optional.of(JavaAllOfComposition.fromPojos(NonEmptyList.single(allOfSubPojo))))
            .withOneOfComposition(
                Optional.of(JavaOneOfComposition.fromPojos(NonEmptyList.single(oneOfSubPojo))))
            .withAnyOfComposition(
                Optional.of(JavaAnyOfComposition.fromPojos(NonEmptyList.single(anyOfSubPojo))));

    // method call
    final PojoPromotionResult pojoPromotionResult = pojo.promoteAsRoot();

    final JavaObjectPojo promotedPojo = pojoPromotionResult.getPromotedPojo();

    // verify promoted pojo
    assertEquals(
        PList.of(JavaRequiredAdditionalProperties.prop2()),
        promotedPojo.getRequiredAdditionalProperties());
    assertEquals(
        PList.of(
                optionalBirthdate().withNecessity(REQUIRED),
                optionalString().withNecessity(REQUIRED))
            .toHashSet(),
        promotedPojo.getMembers().toHashSet());
    assertEquals(JavaPojoNames.fromNameAndSuffix("Parent", "Dto"), promotedPojo.getJavaPojoName());

    // verify newly created pojos
    assertEquals(
        PList.of("ParentAllOfSubDto", "ParentOneOfSubDto"),
        pojoPromotionResult
            .getNewPojosWithPromotedPojoExcluded()
            .map(JavaObjectPojo::getJavaPojoName)
            .map(JavaPojoName::asString)
            .sort(Comparator.comparing(Function.identity())));

    // verify AnyOfPojo
    assertEquals(PList.of(anyOfSubPojo), promotedPojo.getAnyOfPojos());

    // verify AllOfPojo
    final PList<JavaObjectPojo> allOfPojos =
        PList.fromOptional(promotedPojo.getAllOfComposition())
            .flatMap(JavaAllOfComposition::getPojos);
    assertEquals(1, allOfPojos.size());
    final JavaObjectPojo promotedAllOfPojo = allOfPojos.apply(0);

    assertEquals(PList.of(), promotedAllOfPojo.getRequiredAdditionalProperties());
    assertEquals(
        PList.of(
                requiredEmail(),
                optionalString().withNecessity(REQUIRED),
                optionalBirthdate().withNecessity(REQUIRED))
            .toHashSet(),
        promotedAllOfPojo.getMembers().toHashSet());
    assertEquals(
        JavaPojoNames.fromNameAndSuffix("ParentAllOfSub", "Dto"),
        promotedAllOfPojo.getJavaPojoName());

    // verify OneOfPojo
    final PList<JavaObjectPojo> oneOfPojos =
        PList.fromOptional(promotedPojo.getOneOfComposition())
            .flatMap(JavaOneOfComposition::getPojos);
    assertEquals(1, oneOfPojos.size());
    final JavaObjectPojo promotedOneOfPojo = oneOfPojos.apply(0);

    assertEquals(PList.of(), promotedOneOfPojo.getRequiredAdditionalProperties());
    assertEquals(
        PList.of(requiredInteger(), optionalBirthdate().withNecessity(REQUIRED)).toHashSet(),
        promotedOneOfPojo.getMembers().toHashSet());
    assertEquals(
        JavaPojoNames.fromNameAndSuffix("ParentOneOfSub", "Dto"),
        promotedOneOfPojo.getJavaPojoName());
  }

  @Test
  void
      multiPojoMergeMethodGenerator_when_oneOfAndAnyOfCompositionWithDiscriminator_then_twoSinglePojoContainers() {
    final JavaAnyOfComposition anyOfComposition =
        JavaAnyOfCompositions.fromPojosAndDiscriminator(
            NonEmptyList.of(sampleObjectPojo1(), sampleObjectPojo2()),
            UntypedDiscriminator.fromPropertyName(Name.ofString("discrminatorName")));
    final JavaObjectPojo pojo =
        oneOfPojo(sampleObjectPojo1(), sampleObjectPojo2())
            .withAnyOfComposition(Optional.of(anyOfComposition))
            .withName(JavaPojoNames.invoiceName());

    final PList<SinglePojoContainer> singlePojoContainers = pojo.getSinglePojoContainers();
    final PList<MultiPojoContainer> multiPojoContainers = pojo.getMultiPojoContainer();

    assertEquals(
        PList.of("InvoiceOneOfContainerDto", "InvoiceAnyOfContainerDto").toHashSet(),
        singlePojoContainers.map(container -> container.getContainerName().asString()).toHashSet());

    assertEquals(0, multiPojoContainers.size());
  }

  @Test
  void
      multiPojoMergeMethodGenerator_when_oneOfAndAnyOfCompositionWithoutDiscriminator_then_singelAndMultiPojoContainer() {
    final JavaAnyOfComposition anyOfComposition =
        JavaAnyOfComposition.fromPojos(NonEmptyList.of(sampleObjectPojo1(), sampleObjectPojo2()));
    final JavaObjectPojo pojo =
        oneOfPojo(sampleObjectPojo1(), sampleObjectPojo2())
            .withAnyOfComposition(Optional.of(anyOfComposition))
            .withName(JavaPojoNames.invoiceName());

    final PList<SinglePojoContainer> singlePojoContainers = pojo.getSinglePojoContainers();
    final PList<MultiPojoContainer> multiPojoContainers = pojo.getMultiPojoContainer();

    assertEquals(
        PList.of("InvoiceOneOfContainerDto").toHashSet(),
        singlePojoContainers.map(container -> container.getContainerName().asString()).toHashSet());

    assertEquals(
        PList.of("InvoiceAnyOfContainerDto").toHashSet(),
        multiPojoContainers.map(container -> container.getContainerName().asString()).toHashSet());
  }

  @Test
  void getDiscriminatorFieldName_when_memberOfPojo_then_javaNameOfMember() {
    final JavaPojoMember member =
        TestJavaPojoMembers.requiredString().withPropertyName(PropertyName.fromString("point."));
    final JavaObjectPojo pojo = objectPojo(member);

    final JavaName fieldName =
        pojo.getDiscriminatorFieldName(discriminatorForProperty(Name.ofString("point.")));

    assertEquals(member.getName(), fieldName);
    assertEquals("point_", fieldName.asString());
  }

  @Test
  void getDiscriminatorFieldName_when_memberOfComposedPojos_then_javaNameOfMemberOfThisPojo() {
    final JavaObjectPojo parentPojo = oneOfPojo(sampleObjectPojo1(), sampleObjectPojo2());
    final JavaPojoMember discriminatorMember = TestJavaPojoMembers.requiredString();

    final JavaName fieldName =
        parentPojo.getDiscriminatorFieldName(
            discriminatorForProperty(discriminatorMember.getPropertyName().asName()));

    final JavaPojoMember parentMember =
        parentPojo
            .getAllMembers()
            .find(m -> m.getPropertyName().equals(discriminatorMember.getPropertyName()))
            .orElseThrow(IllegalStateException::new);
    assertEquals(parentMember.getName(), fieldName);
  }

  @Test
  void getDiscriminatorFieldName_when_noMemberForDiscriminator_then_defaultJavaNameOfProperty() {
    final JavaObjectPojo pojo = objectPojo(requiredEmail());

    final JavaName fieldName =
        pojo.getDiscriminatorFieldName(discriminatorForProperty(Name.ofString("first-name")));

    assertEquals(PropertyName.fromString("first-name").asJavaName(), fieldName);
  }

  @Test
  void wrap_when_propertyNameMappingForDefaultDto_then_memberMappedInEveryVariant() {
    final PojoMember readOnlyMember = PojoMembers.requiredString(PropertyScope.READ_ONLY);
    final PojoMember writeOnlyMember = PojoMembers.requiredBirthdate(PropertyScope.WRITE_ONLY);
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Object", "Dto"))
            .description("Description")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(PList.of(readOnlyMember, writeOnlyMember))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(anyTypeAllowed())
            .build();
    final TypeMappings typeMappings =
        TypeMappings.ofPropertyNameMappings(
            new PropertyNameMapping("ObjectDto", "requiredStringVal", "text"),
            new PropertyNameMapping("ObjectDto", "birthdate", "dayOfBirth"));

    final PList<JavaObjectPojo> javaObjectPojos =
        JavaObjectPojo.wrap(objectPojo, typeMappings)
            .asList()
            .toPList()
            .map(JavaObjectPojo.class::cast);

    assertEquals(
        PList.of(
            "ObjectDto: requiredStringVal -> text, birthdate -> dayOfBirth",
            "ObjectRequestDto: birthdate -> dayOfBirth",
            "ObjectResponseDto: requiredStringVal -> text"),
        javaObjectPojos
            .map(
                pojo ->
                    pojo.getClassName()
                        + ": "
                        + pojo.getMembers()
                            .map(member -> member.getPropertyName() + " -> " + member.getName())
                            .mkString(", "))
            .sort(Comparator.comparing(Function.identity())));
  }

  @Test
  void wrap_when_derivedPojo_then_mappingOfOriginDtoApplied() {
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Sample", "Dto"))
            .description("Description")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(PList.single(PojoMembers.requiredString()))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(anyTypeAllowed())
            .build()
            .deriveWithName(componentName("RootSample", "Dto", "Sample"));
    final TypeMappings typeMappings =
        TypeMappings.ofPropertyNameMappings(
            new PropertyNameMapping("SampleDto", "requiredStringVal", "text"),
            new PropertyNameMapping("RootSampleDto", "requiredStringVal", "ignored"));

    final JavaObjectPojo javaObjectPojo =
        (JavaObjectPojo) JavaObjectPojo.wrap(objectPojo, typeMappings).asList().head();

    assertEquals("RootSampleDto", javaObjectPojo.getClassName().asString());
    final JavaPojoMember member = javaObjectPojo.getMembers().head();
    assertEquals("text", member.getName().asString());
  }

  @Test
  void wrap_when_propertyNameMappingForOtherDtoOrProperty_then_memberNotMapped() {
    final ObjectPojo objectPojo =
        ObjectPojoBuilder.create()
            .name(componentName("Object", "Dto"))
            .description("Description")
            .nullability(NOT_NULLABLE)
            .pojoXml(PojoXml.noXmlDefinition())
            .members(PList.single(PojoMembers.requiredString()))
            .requiredAdditionalProperties(PList.empty())
            .constraints(Constraints.empty())
            .additionalProperties(anyTypeAllowed())
            .build();
    final TypeMappings typeMappings =
        TypeMappings.ofPropertyNameMappings(
            new PropertyNameMapping("OtherDto", "requiredStringVal", "text"),
            new PropertyNameMapping("Object", "requiredStringVal", "text"),
            new PropertyNameMapping("ObjectDto", "RequiredStringVal", "text"));

    final JavaObjectPojo javaObjectPojo =
        (JavaObjectPojo) JavaObjectPojo.wrap(objectPojo, typeMappings).asList().head();

    final JavaPojoMember member = javaObjectPojo.getMembers().head();
    assertEquals("requiredStringVal", member.getName().asString());
  }

  @Test
  void create_when_allOfPojosDeclarePropertyWithDifferentJavaNames_then_throwsException() {
    final JavaPojoMember member = TestJavaPojoMembers.requiredString();
    final JavaObjectPojo mapped =
        declaringPojo("Mapped", withMappedJavaName(member, JavaName.fromString("text")));
    final JavaObjectPojo unmapped = declaringPojo("Unmapped", member);

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, () -> JavaPojos.allOfPojo(mapped, unmapped));

    assertEquals(
        "Cannot create DTO AllOfPojo1Dto: The property 'stringVal' has different Java names in "
            + "the DTO and the schemas it is composed of (allOf, oneOf or anyOf): ['text' in "
            + "MappedDto, 'stringVal' in UnmappedDto]. Map the property with a "
            + "propertyNameMapping to the same Java name in every DTO declaring it.",
        exception.getMessage());
  }

  @Test
  void create_when_propertyMappedOnlyInSomeOneOfPojos_then_throwsException() {
    final JavaPojoMember type =
        TestJavaPojoMembers.requiredString().withPropertyName(PropertyName.fromString("type"));
    final JavaObjectPojo cat =
        declaringPojo("Cat", withMappedJavaName(type, JavaName.fromString("kind")));
    final JavaObjectPojo dog = declaringPojo("Dog", type);
    final JavaOneOfComposition oneOfComposition =
        JavaOneOfComposition.fromPojos(NonEmptyList.of(cat, dog));

    final OpenApiGeneratorException exception =
        assertThrows(OpenApiGeneratorException.class, () -> oneOfPojo(oneOfComposition));

    assertTrue(exception.getMessage().contains("'type'"), exception.getMessage());
    assertTrue(
        exception.getMessage().contains("['kind' in CatDto, 'type' in DogDto]"),
        exception.getMessage());
  }

  @Test
  void create_when_pojoDeclaresPropertyUnmappedWhichComposedPojoMaps_then_throwsException() {
    final JavaPojoMember member = TestJavaPojoMembers.requiredString();
    final JavaObjectPojo mapped =
        declaringPojo("Mapped", withMappedJavaName(member, JavaName.fromString("text")));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () ->
                JavaPojos.allOfPojo(mapped)
                    .withMembers(JavaPojoMembers.fromMembers(PList.single(member))));

    assertTrue(
        exception.getMessage().contains("['stringVal' in AllOfPojo1Dto, 'text' in MappedDto]"),
        exception.getMessage());
  }

  @Test
  void create_when_composedPojosMapPropertyConsistently_then_composedMemberHasMappedName() {
    final JavaPojoMember member =
        withMappedJavaName(TestJavaPojoMembers.requiredString(), JavaName.fromString("text"));
    final JavaObjectPojo pojo1 = objectPojo(member).withName(fromNameAndSuffix("First", "Dto"));
    final JavaObjectPojo pojo2 = objectPojo(member).withName(fromNameAndSuffix("Second", "Dto"));

    final JavaObjectPojo allOfPojo = JavaPojos.allOfPojo(pojo1, pojo2);

    assertEquals(
        PList.of("stringVal -> text"),
        allOfPojo.getAllMembers().map(m -> m.getPropertyName() + " -> " + m.getName()));
  }

  @Test
  void create_when_nestedComposedPojoMapsPropertyDeclaredUnmapped_then_attributedToDeclaringDto() {
    final JavaPojoMember member = TestJavaPojoMembers.requiredString();
    final JavaObjectPojo leaf =
        declaringPojo("Leaf", withMappedJavaName(member, JavaName.fromString("text")));
    final JavaObjectPojo mid =
        JavaPojos.allOfPojo(leaf)
            .withName(fromNameAndSuffix("Mid", "Dto"))
            .withSchemaName(SchemaName.ofString("Mid"));

    final OpenApiGeneratorException exception =
        assertThrows(
            OpenApiGeneratorException.class,
            () ->
                JavaPojos.allOfPojo(mid)
                    .withMembers(JavaPojoMembers.fromMembers(PList.single(member))));

    assertTrue(
        exception.getMessage().contains("['stringVal' in AllOfPojo1Dto, 'text' in LeafDto]"),
        exception.getMessage());
  }

  /** A pojo named {@code <name>Dto} declaring the given members. */
  private static JavaObjectPojo declaringPojo(String name, JavaPojoMember... members) {
    final JavaPojoName pojoName = fromNameAndSuffix(name, "Dto");
    return objectPojo(PList.fromArray(members).map(member -> member.withPojoName(pojoName)))
        .withName(pojoName)
        .withSchemaName(SchemaName.ofString(name));
  }

  private static JavaDiscriminator discriminatorForProperty(Name propertyName) {
    return JavaDiscriminator.wrap(
        Discriminator.typeDiscriminator(
            UntypedDiscriminator.fromPropertyName(propertyName),
            DiscriminatorType.fromStringType(StringType.noFormat())));
  }
}
