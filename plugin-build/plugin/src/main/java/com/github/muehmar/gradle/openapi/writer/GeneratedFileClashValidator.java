package com.github.muehmar.gradle.openapi.writer;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import lombok.Value;

/**
 * Every class is written to a file named after it, hence two different classes with the same name
 * would silently overwrite each other. Besides the DTO of each schema, DTOs are derived from the
 * schemas only while generating the code, e.g. the Request and Response DTOs of a schema with
 * readOnly or writeOnly properties, which may clash with the DTO of another schema. This is the
 * final check over all generated files, before any of them is written.
 *
 * <p>Files with the same path and identical content are not a clash, e.g. the same schema of a
 * remote specification which is referenced from several places.
 */
public class GeneratedFileClashValidator {
  private GeneratedFileClashValidator() {}

  public static PList<GeneratedFile> validate(PList<OriginatedFile> files) {
    final Map<Path, PList<OriginatedFile>> filesByPath = new LinkedHashMap<>();
    files.forEach(file -> filesByPath.merge(file.getPath(), PList.single(file), PList::concat));
    PList.fromIter(filesByPath.values())
        .find(sameFiles -> sameFiles.distinct(OriginatedFile::getContent).size() > 1)
        .ifPresent(
            clashingFiles -> {
              throw clashException(clashingFiles);
            });
    return files.map(OriginatedFile::getFile);
  }

  private static OpenApiGeneratorException clashException(PList<OriginatedFile> clashingFiles) {
    final Path path = clashingFiles.head().getPath();
    final PList<String> origins =
        clashingFiles
            .map(OriginatedFile::getOrigin)
            .distinct(Function.identity())
            .sort(Comparator.naturalOrder());
    return new OpenApiGeneratorException(
        "Cannot create class %s: Different classes with this name are generated from [%s], which "
            + "would overwrite each other in the file %s. Besides the DTO of each schema, DTOs are "
            + "derived from the schemas, e.g. the Request and Response DTOs of a schema with "
            + "readOnly or writeOnly properties or the DTOs named after a schema and a member of "
            + "its allOf composition. Rename the schemas in the specification or adjust the schema "
            + "name mappings (constantSchemaNameMapping) so that the class names differ.",
        className(path), origins.mkString(", "), path);
  }

  private static String className(Path path) {
    return path.getFileName().toString().replaceFirst("\\.java$", "");
  }

  /** A generated file and a description of what it is generated from, e.g. {@code schema User}. */
  @Value
  public static class OriginatedFile {
    String origin;
    GeneratedFile file;

    public static OriginatedFile ofSchema(String schemaName, GeneratedFile file) {
      return new OriginatedFile("schema " + schemaName, file);
    }

    Path getPath() {
      return file.getFile();
    }

    String getContent() {
      return file.getContent();
    }
  }
}
