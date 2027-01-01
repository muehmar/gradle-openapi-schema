package com.github.muehmar.gradle.openapi.task;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.dsl.SingleSchemaExtension;
import com.github.muehmar.gradle.openapi.dsl.WarningsConfig;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.GeneratorFactory;
import com.github.muehmar.gradle.openapi.generator.Generators;
import com.github.muehmar.gradle.openapi.generator.mapper.MapResult;
import com.github.muehmar.gradle.openapi.generator.mapper.PojoMapperFactory;
import com.github.muehmar.gradle.openapi.generator.mapper.SpecificationMapper;
import com.github.muehmar.gradle.openapi.generator.mapper.resolver.PojoNameClashValidator;
import com.github.muehmar.gradle.openapi.generator.model.Pojo;
import com.github.muehmar.gradle.openapi.generator.model.specification.MainDirectory;
import com.github.muehmar.gradle.openapi.generator.model.specification.OpenApiSpec;
import com.github.muehmar.gradle.openapi.generator.settings.Language;
import com.github.muehmar.gradle.openapi.generator.settings.PojoNameMapping;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.util.Suppliers;
import com.github.muehmar.gradle.openapi.warnings.WarningsContext;
import com.github.muehmar.gradle.openapi.warnings.WarningsHandler;
import com.github.muehmar.gradle.openapi.writer.BaseDirFileWriter;
import com.github.muehmar.gradle.openapi.writer.FileWriter;
import com.github.muehmar.gradle.openapi.writer.GeneratedFile;
import com.github.muehmar.gradle.openapi.writer.GeneratedFileClashValidator;
import com.github.muehmar.gradle.openapi.writer.GeneratedFileClashValidator.OriginatedFile;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.DefaultTask;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.file.FileCollection;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputDirectory;

public class GenerateSchemasTask extends DefaultTask {
  private static final Path LEGACY_UTIL_PACKAGE_PATH =
      Path.of("com", "github", "muehmar", "openapi", "util");
  private static final List<String> LEGACY_UTIL_CLASS_NAMES =
      List.of(
          "Tristate",
          "AdditionalProperty",
          "NullableAdditionalProperty",
          "EmailValidator",
          "JacksonNullContainer",
          "ZonedDateTimeDeserializer");

  private final String inputSpec;
  private final MainDirectory mainDirectory;
  private final Provider<FileCollection> usedSpecifications;
  private final Provider<String> outputDir;
  private final Provider<PojoSettings> pojoSettings;
  private final Provider<WarningsConfig> warningsConfig;
  private final Provider<String> sourceSet;
  private final Supplier<MapResult> cachedMapping;

  @Inject
  @SuppressWarnings("java:S1604")
  public GenerateSchemasTask(Project project, SingleSchemaExtension extension, String taskName) {
    setGroup("openapi schema generator");

    inputSpec = extension.getInputSpec();
    mainDirectory = deviateMainDirectory(inputSpec);

    cachedMapping = Suppliers.cached(this::executeMapping);

    sourceSet = project.getProviders().provider(extension::getSourceSet);
    usedSpecifications = usedSpecificationsProvider(project, extension);
    outputDir = project.getProviders().provider(() -> extension.getOutputDir(project));
    pojoSettings =
        project.getProviders().provider(() -> extension.toPojoSettings(project, taskName));
    warningsConfig = project.getProviders().provider(extension::getWarnings);

    // Use an inner class instead of a lambda to support incremental build properly
    doLast(
        new Action<Task>() {
          @Override
          public void execute(Task task) {
            runTask();
          }
        });
  }

  private void runTask() {
    WarningsContext.resetWarningsForTask(pojoSettings.get().getTaskIdentifier());
    final MapResult mapResult = cachedMapping.get();
    final Generators generators = GeneratorFactory.create(Language.JAVA);

    final PList<GeneratedFile> files = generateFiles(mapResult, generators);

    cleanOutputDir();
    deleteLegacyUtilFiles();

    files.forEach(this::writeFile);

    handleWarnings();
  }

  private PList<GeneratedFile> generateFiles(MapResult mapResult, Generators generators) {
    final PList<OriginatedFile> pojoFiles =
        mapResult
            .getPojos()
            .flatMap(
                pojo ->
                    createPojo(pojo, generators)
                        .map(
                            file ->
                                OriginatedFile.ofSchema(
                                    pojo.getName().getSchemaName().asString(), file)));
    final PList<OriginatedFile> utilFiles =
        generators
            .getUtilsGenerator()
            .generateUtils(pojoSettings.get())
            .map(file -> new OriginatedFile("the utility classes", file));
    return GeneratedFileClashValidator.validate(pojoFiles.concat(utilFiles));
  }

  private void handleWarnings() {
    pojoSettings.get().validate();
    if (not(warningsConfig.get().getDisableWarnings())) {
      WarningsHandler.handleWarnings(
          pojoSettings.get().getTaskIdentifier(), warningsConfig.get().getFailingWarningTypes());
    }
  }

  private NonEmptyList<GeneratedFile> createPojo(Pojo pojo, Generators generators) {
    return generators.getPojoGenerator().generatePojo(pojo, pojoSettings.get());
  }

  private void cleanOutputDir() {
    final Path directory =
        Path.of(outputDir.get()).resolve(pojoSettings.get().getPackageName().asPath());
    if (Files.exists(directory)) {
      try (final Stream<Path> paths = Files.walk(directory)) {
        paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
      } catch (IOException e) {
        throw new OpenApiGeneratorException(
            "Error while cleaning the output directory: " + e.getMessage(), e);
      }
    }
  }

  /**
   * Removes the helper classes which were generated into a fixed package before version 5. They
   * would otherwise stay in the output directory, which is a source directory, and conflict with
   * the helper classes generated into the util package of the DTOs. Only these known files are
   * deleted, the directory itself only if it is empty afterwards.
   */
  private void deleteLegacyUtilFiles() {
    final Path legacyDirectory = Path.of(outputDir.get()).resolve(LEGACY_UTIL_PACKAGE_PATH);
    if (not(Files.isDirectory(legacyDirectory))) {
      return;
    }
    try {
      for (final String className : LEGACY_UTIL_CLASS_NAMES) {
        Files.deleteIfExists(legacyDirectory.resolve(className + ".java"));
      }
      try (final Stream<Path> remaining = Files.list(legacyDirectory)) {
        if (remaining.findAny().isEmpty()) {
          Files.delete(legacyDirectory);
        }
      }
    } catch (IOException e) {
      throw new OpenApiGeneratorException(
          "Error while deleting the legacy utility classes: " + e.getMessage(), e);
    }
  }

  private void writeFile(GeneratedFile file) {
    final FileWriter fileWriter = new BaseDirFileWriter(outputDir.get());
    fileWriter.writeFile(file);
  }

  private MapResult executeMapping() {
    final SpecificationMapper specificationMapper =
        PojoMapperFactory.create(pojoSettings.get().getSuffix());
    final Path specPath = Path.of(inputSpec);
    final OpenApiSpec openApiSpec = OpenApiSpec.fromPath(specPath.getFileName());
    final PojoNameMapping pojoNameMapping = pojoSettings.get().pojoNameMapping();
    final MapResult mapResult =
        specificationMapper.map(
            mainDirectory, openApiSpec, pojoSettings.get().getExcludedSchemas());
    return MapResult.of(
        PojoNameClashValidator.applyNameMapping(mapResult.getPojos(), pojoNameMapping),
        mapResult.getUsedSpecs());
  }

  private Provider<FileCollection> usedSpecificationsProvider(
      Project project, SingleSchemaExtension extension) {
    return project
        .getProviders()
        .provider(
            () -> {
              if (extension.getResolveInputSpecs()) {
                final Object[] specs =
                    cachedMapping
                        .get()
                        .getUsedSpecs()
                        .map(spec -> spec.asPathWithMainDirectory(mainDirectory).toString())
                        .toArray(String.class);
                return project.files(specs);
              } else {
                return project.files(inputSpec);
              }
            });
  }

  private static MainDirectory deviateMainDirectory(String inputSpec) {
    final Path specPath = Path.of(inputSpec);
    return MainDirectory.fromPath(Optional.ofNullable(specPath.getParent()).orElse(Path.of("")));
  }

  @InputFiles
  public Provider<FileCollection> getUsedSpecifications() {
    return usedSpecifications;
  }

  @OutputDirectory
  public Provider<String> getOutputDir() {
    return outputDir;
  }

  @Input
  public Provider<PojoSettings> getPojoSettings() {
    return pojoSettings;
  }

  @Input
  public Provider<String> getSourceSet() {
    return sourceSet;
  }
}
