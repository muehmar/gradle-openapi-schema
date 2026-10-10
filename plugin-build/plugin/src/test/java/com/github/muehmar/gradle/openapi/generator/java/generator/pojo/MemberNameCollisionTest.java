package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.requiredStringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.member.TestJavaPojoMembers.stringNamed;
import static com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos.objectPojo;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.OPTIONAL;
import static com.github.muehmar.gradle.openapi.generator.model.Necessity.REQUIRED;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NULLABLE;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultValidationMethods;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;

import au.com.origin.snapshots.Expect;
import au.com.origin.snapshots.annotations.SnapshotName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.snapshot.SnapshotTest;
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

    // 'name' anchors serialization at getNameJson()/setNameJson(), which is also the api getter and
    // the standard builder setter of the sibling 'nameJson'.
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

    // With this prefix the builder setters are named like the getters, so the dto and the builder
    // would share a name scope if they were not kept apart.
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

    // The constraints of 'name' are carried by getName_(), which is also the api getter of the
    // sibling 'name_'.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("name_"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("presenceFlagFieldCollidingWithPropertyOfSibling")
  void generatePojo_when_siblingNamedAfterThePresenceFlag_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // A required and nullable 'name' carries the companion field isNamePresent, which is also the
    // field of the sibling property 'isNamePresent'.
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", REQUIRED, NULLABLE), requiredStringNamed("isNamePresent"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("notNullFlagFieldCollidingWithPropertyOfSibling")
  void generatePojo_when_siblingNamedAfterTheNotNullFlag_then_fieldsDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // An optional and not-nullable 'name' carries the companion field isNameNotNull.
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

    // An optional and nullable 'name' carries the companion field isNameNull.
    final JavaObjectPojo pojo =
        objectPojo(stringNamed("name", OPTIONAL, NULLABLE), requiredStringNamed("isNameNull"));

    final String content = generator.generate(pojo, defaultTestSettings(), javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }

  @Test
  @SnapshotName("jsonAndValidationAnchorsOfTheSameMemberColliding")
  void generatePojo_when_validationSuffixIsJson_then_theTwoAnchorsOfAMemberDoNotCollide() {
    final ObjectPojoGenerator generator = new ObjectPojoGenerator();

    // With this suffix both anchors of 'name' plainly resolve to getNameJson(), the sibling's api.
    final JavaObjectPojo pojo =
        objectPojo(requiredStringNamed("name"), requiredStringNamed("nameJson"));

    final PojoSettings settings =
        defaultTestSettings()
            .withValidationMethods(defaultValidationMethods().withGetterSuffix("Json"));

    final String content = generator.generate(pojo, settings, javaWriter()).asString();

    expect.toMatchSnapshot(content);
  }
}
