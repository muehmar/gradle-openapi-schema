package com.github.muehmar.gradle.openapi.generator.java.model;

import static com.github.muehmar.gradle.openapi.generator.settings.TestPojoSettings.defaultTestSettings;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojos;
import com.github.muehmar.gradle.openapi.generator.java.ref.OpenApiUtilRefs;
import com.github.muehmar.gradle.openapi.generator.settings.PackageName;
import org.junit.jupiter.api.Test;

class JavaFileNameTest {
  @Test
  void fromPackageAndClassname_when_calledForUtilPackage_then_correctPath() {
    final JavaFileName javaFileName =
        JavaFileName.fromPackageAndClassname(
            defaultTestSettings().getUtilPackageName(), OpenApiUtilRefs.TRISTATE_CLASSNAME);

    assertEquals("com/github/muehmar/util/Tristate.java", javaFileName.asPath().toString());
  }

  /**
   * A package name with a leading dot results from the default package name of a project without a
   * group. The generated code does not compile in this case, but the files must still be written
   * into the output directory instead of the root of the file system.
   */
  @Test
  void fromPackageAndClassname_when_packageWithLeadingDot_then_relativePath() {
    final JavaFileName javaFileName =
        JavaFileName.fromPackageAndClassname(
            PackageName.fromString(".api.model.util"), OpenApiUtilRefs.TRISTATE_CLASSNAME);

    assertEquals("api/model/util/Tristate.java", javaFileName.asPath().toString());
  }

  @Test
  void fromSettingsAndPojo_when_calledForArrayPojo_then_correctPath() {
    final JavaFileName javaFileName =
        JavaFileName.fromSettingsAndPojo(defaultTestSettings(), JavaPojos.arrayPojo());

    assertEquals("com/github/muehmar/PosologyDto.java", javaFileName.asPath().toString());
  }
}
