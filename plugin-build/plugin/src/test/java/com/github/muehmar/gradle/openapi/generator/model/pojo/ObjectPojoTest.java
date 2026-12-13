package com.github.muehmar.gradle.openapi.generator.model.pojo;

import static com.github.muehmar.gradle.openapi.generator.model.name.ComponentNames.componentName;
import static com.github.muehmar.gradle.openapi.generator.model.name.PojoNames.pojoName;
import static org.junit.jupiter.api.Assertions.assertEquals;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.model.AdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.model.PojoMember;
import com.github.muehmar.gradle.openapi.generator.model.PojoMembers;
import com.github.muehmar.gradle.openapi.generator.model.Pojos;
import com.github.muehmar.gradle.openapi.generator.model.PropertyScope;
import com.github.muehmar.gradle.openapi.generator.model.name.ComponentName;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import com.github.muehmar.gradle.openapi.generator.model.type.ObjectType;
import com.github.muehmar.gradle.openapi.generator.model.type.StandardObjectType;
import com.github.muehmar.gradle.openapi.generator.model.type.StringType;
import com.github.muehmar.gradle.openapi.generator.settings.PojoNameMapping;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ObjectPojoTest {

  @ParameterizedTest
  @CsvSource({"DEFAULT, false", "READ_ONLY, true", "WRITE_ONLY, true"})
  void containsNoneDefaultPropertyScope_when_allPropertyScopes_then_expectedFlag(
      PropertyScope scope, boolean expectedFlag) {
    final PojoMember requiredString = PojoMembers.requiredString(PropertyScope.DEFAULT);
    final PojoMember requiredBirthdate = PojoMembers.requiredBirthdate(scope);
    final ObjectPojo objectPojo = Pojos.objectPojo(PList.of(requiredBirthdate, requiredString));

    assertEquals(expectedFlag, objectPojo.containsNoneDefaultPropertyScope());
  }

  @ParameterizedTest
  @CsvSource({"DEFAULT, false", "READ_ONLY, true", "WRITE_ONLY, true"})
  void containsNoneDefaultPropertyScope_when_allPropertyScopesInCompositionPojo_then_expectedFlag(
      PropertyScope scope, boolean expectedFlag) {
    final PojoMember requiredString = PojoMembers.requiredString(PropertyScope.DEFAULT);
    final PojoMember requiredBirthdate = PojoMembers.requiredBirthdate(scope);
    final ObjectPojo objectPojo = Pojos.objectPojo(PList.of(requiredBirthdate, requiredString));
    final ObjectPojo anyOfPojo = Pojos.anyOfPojo(objectPojo);

    assertEquals(expectedFlag, anyOfPojo.containsNoneDefaultPropertyScope());
  }

  @Test
  void replaceObjectReference_when_referenceTypeMatchesMember_then_typeTypeUsed() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(
                PojoMembers.requiredUsername(),
                PojoMembers.ofType(StandardObjectType.ofName(referenceName))));

    final ObjectPojo mappedPojo =
        objectPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(PojoMembers.requiredUsername(), mappedPojo.getMembers().apply(0));
    assertEquals(referenceType, mappedPojo.getMembers().apply(1).getType());
  }

  @Test
  void replaceObjectReference_when_typeTypeDoesNotMatchMember_then_pojoUnchanged() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectType originalType = StandardObjectType.ofName(pojoName("Object", "Dto"));
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(originalType)));

    final ObjectPojo mappedPojo =
        objectPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(objectPojo, mappedPojo);
  }

  @Test
  void replaceObjectReference_when_referenceTypeMatchesAdditionalProperty_then_typeTypeUsed() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername()),
            AdditionalProperties.allowed(StandardObjectType.ofName(referenceName)));

    final ObjectPojo mappedPojo =
        objectPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(PojoMembers.requiredUsername(), mappedPojo.getMembers().apply(0));
    assertEquals(referenceType, mappedPojo.getAdditionalProperties().getType());
  }

  @Test
  void replaceObjectReference_when_typeTypeDoesNotMatchAdditionalProperty_then_pojoUnchanged() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectType originalType = StandardObjectType.ofName(pojoName("Object", "Dto"));
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername()), AdditionalProperties.allowed(originalType));

    final ObjectPojo mappedPojo =
        objectPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(objectPojo, mappedPojo);
  }

  @Test
  void replaceObjectReference_when_referenceTypeMatchesAllOfMember_then_typeTypeUsed() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(referenceType)));
    final ObjectPojo allOfPojo = Pojos.allOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        allOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(
        Optional.of(referenceType),
        mappedPojo
            .getAllOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(pojo -> pojo.getMembers().apply(1).getType()));
  }

  @Test
  void replaceObjectReference_when_typeTypeDoesNotMatchAllOfMember_then_pojoUnchanged() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectType originalType = StandardObjectType.ofName(pojoName("Object", "Dto"));
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(originalType)));
    final ObjectPojo allOfPojo = Pojos.allOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        allOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(allOfPojo, mappedPojo);
  }

  @Test
  void replaceObjectReference_when_referenceTypeMatchesOneOfMember_then_typeTypeUsed() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(referenceType)));
    final ObjectPojo oneOfPojo = Pojos.oneOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        oneOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(
        Optional.of(referenceType),
        mappedPojo
            .getOneOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(pojo -> pojo.getMembers().apply(1).getType()));
  }

  @Test
  void replaceObjectReference_when_typeTypeDoesNotMatchOneOfMember_then_pojoUnchanged() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectType originalType = StandardObjectType.ofName(pojoName("Object", "Dto"));
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(originalType)));
    final ObjectPojo oneOfPojo = Pojos.oneOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        oneOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(oneOfPojo, mappedPojo);
  }

  @Test
  void replaceObjectReference_when_referenceTypeMatchesAnyOfMember_then_typeTypeUsed() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(referenceType)));
    final ObjectPojo anyOfPojo = Pojos.anyOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        anyOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(
        Optional.of(referenceType),
        mappedPojo
            .getAnyOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(pojo -> pojo.getMembers().apply(1).getType()));
  }

  @Test
  void replaceObjectReference_when_typeTypeDoesNotMatchAnyOfMember_then_pojoUnchanged() {
    final PojoName referenceName = pojoName("MemberReference", "Dto");
    final StringType referenceType = StringType.noFormat();
    final ObjectType originalType = StandardObjectType.ofName(pojoName("Object", "Dto"));
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(PojoMembers.requiredUsername(), PojoMembers.ofType(originalType)));
    final ObjectPojo anyOfPojo = Pojos.anyOfPojo(objectPojo);

    final ObjectPojo mappedPojo =
        anyOfPojo.replaceObjectType(referenceName, "description", referenceType);

    assertEquals(anyOfPojo, mappedPojo);
  }

  @Test
  void applyMapping_when_calledForSimpleObjectPojo_then_nameMappedCorrectly() {
    final ObjectPojo objectPojo =
        Pojos.objectPojo(
            PList.of(
                PojoMembers.requiredUsername(),
                PojoMembers.ofType(StandardObjectType.ofName(pojoName("Member", "Dto")))),
            AdditionalProperties.allowed(
                StandardObjectType.ofName(pojoName("AdditionalProperty", "Dto"))));

    final ObjectPojo mappedPojo = objectPojo.applyMapping(name -> name.appendToName("Mapped"));

    assertEquals("ObjectPojoMappedDto", mappedPojo.getName().getPojoName().asString());
    assertEquals(
        "AdditionalPropertyMappedDto",
        mappedPojo
            .getAdditionalProperties()
            .getType()
            .asObjectType()
            .map(ObjectType::getName)
            .map(PojoName::asString)
            .orElse(""));
    assertEquals(
        "MemberMappedDto",
        mappedPojo
            .getMembers()
            .apply(1)
            .getType()
            .asObjectType()
            .map(ObjectType::getName)
            .map(PojoName::asString)
            .orElse(""));
  }

  @Test
  void applyMapping_when_calledForOneOfObjectPojo_then_nameMappedCorrectly() {
    final ObjectPojo objectPojo =
        Pojos.oneOfPojo(
            NonEmptyList.single(Pojos.objectPojo(PList.of(PojoMembers.requiredUsername()))));

    final ObjectPojo mappedPojo = objectPojo.applyMapping(name -> name.appendToName("Mapped"));

    assertEquals("OneOfPojoMappedDto", mappedPojo.getName().getPojoName().asString());
    assertEquals(
        "ObjectPojoMappedDto",
        mappedPojo
            .getOneOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(ObjectPojo::getName)
            .map(ComponentName::getPojoName)
            .map(PojoName::asString)
            .orElse(""));
  }

  @Test
  void applyMapping_when_calledForAnyOfMapping_then_nameMappedCorrectly() {
    final ObjectPojo objectPojo =
        Pojos.anyOfPojo(
            NonEmptyList.single(Pojos.objectPojo(PList.of(PojoMembers.requiredUsername()))));

    final ObjectPojo mappedPojo = objectPojo.applyMapping(name -> name.appendToName("Mapped"));

    assertEquals("AnyOfPojoMappedDto", mappedPojo.getName().getPojoName().asString());
    assertEquals(
        "ObjectPojoMappedDto",
        mappedPojo
            .getAnyOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(ObjectPojo::getName)
            .map(ComponentName::getPojoName)
            .map(PojoName::asString)
            .orElse(""));
  }

  @Test
  void applyMapping_when_calledForAllOfMapping_then_nameMappedCorrectly() {
    final ObjectPojo objectPojo =
        Pojos.allOfPojo(
            NonEmptyList.single(Pojos.objectPojo(PList.of(PojoMembers.requiredUsername()))));

    final ObjectPojo mappedPojo = objectPojo.applyMapping(name -> name.appendToName("Mapped"));

    assertEquals("AllOfPojoMappedDto", mappedPojo.getName().getPojoName().asString());
    assertEquals(
        "ObjectPojoMappedDto",
        mappedPojo
            .getAllOfComposition()
            .flatMap(comp -> comp.getPojos().head().asObjectPojo())
            .map(ObjectPojo::getName)
            .map(ComponentName::getPojoName)
            .map(PojoName::asString)
            .orElse(""));
  }

  @Test
  void getOriginName_when_notDerived_then_ownName() {
    final ObjectPojo objectPojo = Pojos.objectPojo(PList.empty());

    assertEquals(objectPojo.getName().getPojoName(), objectPojo.getOriginName());
  }

  @Test
  void getOriginName_when_derivedTwice_then_nameOfFirstPojo() {
    final ObjectPojo objectPojo =
        Pojos.objectPojo(PList.empty()).withName(componentName("Sample", "Dto"));

    final ObjectPojo derived =
        objectPojo
            .deriveWithName(componentName("RootSample", "Dto", "Sample"))
            .deriveWithName(componentName("OtherRootSample", "Dto", "Sample"));

    assertEquals("OtherRootSampleDto", derived.getName().getPojoName().asString());
    assertEquals("SampleDto", derived.getOriginName().asString());
  }

  @Test
  void applyMapping_when_derivedPojo_then_originNameMappedToo() {
    final ObjectPojo derived =
        Pojos.objectPojo(PList.empty())
            .withName(componentName("Sample", "Dto"))
            .deriveWithName(componentName("RootSample", "Dto", "Sample"));

    final ObjectPojo mapped =
        derived.applyMapping(PojoNameMapping.replaceConstant("Sample", "Example"));

    assertEquals("RootExampleDto", mapped.getName().getPojoName().asString());
    assertEquals("ExampleDto", mapped.getOriginName().asString());
  }
}
