package com.github.muehmar.gradle.openapi.integration;

import static com.github.muehmar.gradle.openapi.Util.writeFile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.Resources;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.BuildTask;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;

class IncrementalBuildTest {
  private static final String MODULE_NAME = "incrementalbuild";

  @Test
  void runTwice_when_noModification_then_secondTimeTaskIsUpToDate() throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);

    final BuildResult result =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());

    final BuildResult secondResult =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTaskSecondTime = secondResult.task(":generateV1Model");
    assertNotNull(generateTaskSecondTime);
    assertEquals(TaskOutcome.UP_TO_DATE, generateTaskSecondTime.getOutcome());
  }

  @Test
  void runTwice_when_inputSpecChanged_then_secondTimeTaskWasExecutedAgain() throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);

    final BuildResult result =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());

    writeFile(
        project.getOpenApiSpec(),
        Resources.readString(
            TemporaryProject.INTEGRATION_RESOURCE_BASE_PATH
                + "/"
                + MODULE_NAME
                + "/changedOpenapi.yml"));

    final BuildResult secondResult =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTaskSecondTime = secondResult.task(":generateV1Model");
    assertNotNull(generateTaskSecondTime);
    assertEquals(TaskOutcome.SUCCESS, generateTaskSecondTime.getOutcome());
  }

  @Test
  void runTwice_when_inputPluginConfigChanged_then_secondTimeTaskWasExecutedAgain()
      throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);

    final BuildResult result =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());

    writeFile(
        project.getBuildFile(),
        Resources.readString(TemporaryProject.INTEGRATION_RESOURCE_BASE_PATH + "/build.gradle")
            .replace("suffix = \"Dto\"", "suffix = \"\""));

    final BuildResult secondResult =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTaskSecondTime = secondResult.task(":generateV1Model");
    assertNotNull(generateTaskSecondTime);
    assertEquals(TaskOutcome.SUCCESS, generateTaskSecondTime.getOutcome());
  }

  @Test
  void runTwice_when_outputChanged_then_secondTimeTaskWasExecutedAgain() throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);

    final BuildResult result =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());

    Files.delete(
        Path.of(
            project.getProjectDir().getRoot().getPath()
                + "/build/generated/openapi/openapischema/api/model/UserDto.java"));

    final BuildResult secondResult =
        GradleRunner.create()
            .withProjectDir(project.getProjectDir().getRoot())
            .withPluginClasspath()
            .withArguments("generateV1Model")
            .build();

    final BuildTask generateTaskSecondTime = secondResult.task(":generateV1Model");
    assertNotNull(generateTaskSecondTime);
    assertEquals(TaskOutcome.SUCCESS, generateTaskSecondTime.getOutcome());
  }

  @Test
  void run_when_legacyUtilFilesPresent_then_deletedButOtherFilesKept() throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);
    runGenerateV1Model(project);
    final Path legacyDirectory = createLegacyUtilDirectory(project);
    final Path legacyTristate = legacyDirectory.resolve("Tristate.java");
    final Path otherFile = legacyDirectory.resolve("Other.java");
    Files.writeString(legacyTristate, "package com.github.muehmar.openapi.util;");
    Files.writeString(otherFile, "package com.github.muehmar.openapi.util;");
    changeSpec(project);

    final BuildResult result = runGenerateV1Model(project);

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());
    assertFalse(Files.exists(legacyTristate));
    assertTrue(Files.exists(otherFile));
  }

  @Test
  void run_when_onlyLegacyUtilFilesPresent_then_legacyDirectoryDeleted() throws IOException {
    final TemporaryProject project = TemporaryProject.createStandard(MODULE_NAME);
    runGenerateV1Model(project);
    final Path legacyDirectory = createLegacyUtilDirectory(project);
    Files.writeString(
        legacyDirectory.resolve("Tristate.java"), "package com.github.muehmar.openapi.util;");
    Files.writeString(
        legacyDirectory.resolve("JacksonNullContainer.java"),
        "package com.github.muehmar.openapi.util;");
    changeSpec(project);

    final BuildResult result = runGenerateV1Model(project);

    final BuildTask generateTask = result.task(":generateV1Model");
    assertNotNull(generateTask);
    assertEquals(TaskOutcome.SUCCESS, generateTask.getOutcome());
    assertFalse(Files.exists(legacyDirectory));
  }

  private static BuildResult runGenerateV1Model(TemporaryProject project) {
    return GradleRunner.create()
        .withProjectDir(project.getProjectDir().getRoot())
        .withPluginClasspath()
        .withArguments("generateV1Model")
        .build();
  }

  private static Path createLegacyUtilDirectory(TemporaryProject project) throws IOException {
    final Path legacyDirectory =
        project
            .getProjectDir()
            .getRoot()
            .toPath()
            .resolve("build/generated/openapi/com/github/muehmar/openapi/util");
    Files.createDirectories(legacyDirectory);
    return legacyDirectory;
  }

  private static void changeSpec(TemporaryProject project) throws IOException {
    writeFile(
        project.getOpenApiSpec(),
        Resources.readString(
            TemporaryProject.INTEGRATION_RESOURCE_BASE_PATH
                + "/"
                + MODULE_NAME
                + "/changedOpenapi.yml"));
  }
}
