package com.github.muehmar.gradle.openapi.generator.mapper.resolver;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.model.Pojo;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import com.github.muehmar.gradle.openapi.generator.settings.PojoNameMapping;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import lombok.Value;

/**
 * Every DTO is written to a file named after its class name, i.e. its {@link PojoName}, hence two
 * different schemas which end up with the same name would silently overwrite each other, i.e. one
 * of them would be lost while the properties referencing it are typed with the other one. A name is
 * derived for inline schemas from the schema and the property they are defined in, which may clash
 * with the name derived for another inline schema or with the name of a schema in the components
 * section.
 *
 * <p>The same schema can be mapped more than once, e.g. a remote specification referenced from
 * several places is parsed once per reference, which results in identical pojos. These are not a
 * clash.
 */
public class PojoNameClashValidator {
  private PojoNameClashValidator() {}

  public static PList<Pojo> validate(PList<Pojo> pojos) {
    findClash(pojos.map(pojo -> new MappedPojo(pojo, pojo)))
        .ifPresent(
            clash -> {
              throw clash.toException();
            });
    return pojos;
  }

  /**
   * Applies the name mapping to the pojos and validates that the mapping does not lead to the same
   * name for different pojos.
   */
  public static PList<Pojo> applyNameMapping(PList<Pojo> pojos, PojoNameMapping pojoNameMapping) {
    final PList<MappedPojo> mappedPojos =
        pojos.map(pojo -> new MappedPojo(pojo, pojo.applyMapping(pojoNameMapping)));
    findClash(mappedPojos)
        .ifPresent(
            clash -> {
              throw clash.toException();
            });
    return mappedPojos.map(MappedPojo::getMapped);
  }

  private static Optional<Clash> findClash(PList<MappedPojo> pojos) {
    final Map<String, PList<MappedPojo>> pojosByFileName = new LinkedHashMap<>();
    pojos.forEach(
        pojo -> pojosByFileName.merge(pojo.fileName(), PList.single(pojo), PList::concat));
    return PList.fromIter(pojosByFileName.entrySet())
        .map(entry -> new Clash(entry.getKey(), entry.getValue().distinct(MappedPojo::getMapped)))
        .find(clash -> clash.differentPojos.size() > 1);
  }

  @Value
  private static class MappedPojo {
    Pojo original;
    Pojo mapped;

    /**
     * The file of a DTO is named after its class name, which is the {@link PojoName} (including the
     * suffix, which is the same for all pojos) escaped to a valid Java identifier. Comparing this
     * escaped name instead of the {@link PojoName} itself catches also names which differ only in
     * characters that get escaped, e.g. {@code Foo-Bar} and {@code Foo_Bar}.
     */
    String fileName() {
      return fileName(mapped);
    }

    String originalFileName() {
      return fileName(original);
    }

    private static String fileName(Pojo pojo) {
      return JavaPojoName.fromPojoName(pojo.getName().getPojoName()).asString();
    }

    String schemaName() {
      return mapped.getName().getSchemaName().asString();
    }

    String originalPojoName() {
      return original.getName().getPojoName().asString();
    }
  }

  @Value
  private static class Clash {
    String dtoName;
    PList<MappedPojo> differentPojos;

    OpenApiGeneratorException toException() {
      final PList<String> schemaNames = sorted(differentPojos.map(MappedPojo::schemaName));
      final PList<String> originalPojoNames =
          sorted(differentPojos.map(MappedPojo::originalPojoName));

      final boolean causedByNameMapping =
          differentPojos.map(MappedPojo::originalFileName).distinct(Function.identity()).size() > 1;
      if (causedByNameMapping) {
        return new OpenApiGeneratorException(
            "Cannot create DTO %s: The schema name mappings (constantSchemaNameMapping) map the "
                + "different DTOs [%s] of the schemas [%s] to the same name. Adjust the mappings "
                + "so that the DTO names differ.",
            dtoName, originalPojoNames.mkString(", "), schemaNames.mkString(", "));
      }

      if (schemaNames.distinct(Function.identity()).size() == 1) {
        return new OpenApiGeneratorException(
            "Cannot create DTO %s: The schema %s is defined differently in several specification "
                + "files. Rename the schema in all but one of the specifications so that the DTO "
                + "names differ.",
            dtoName, schemaNames.head());
      }

      if (schemaNames.exists(schemaName -> schemaName.contains("."))) {
        return new OpenApiGeneratorException(
            "Cannot create DTO %s: The different schemas [%s] lead to the same DTO name. The DTO "
                + "name of an inline schema is derived from the schema and the property it is "
                + "defined in. Rename the properties or schemas in the specification so that the "
                + "DTO names differ. Note that a propertyNameMapping changes only the Java name of "
                + "a property, not the name of a DTO derived from it.",
            dtoName, schemaNames.mkString(", "));
      }

      return new OpenApiGeneratorException(
          "Cannot create DTO %s: The different schemas [%s] lead to the same DTO name. Rename the "
              + "schemas in the specification so that the DTO names differ.",
          dtoName, schemaNames.mkString(", "));
    }

    private static PList<String> sorted(PList<String> values) {
      return values.sort(Comparator.naturalOrder());
    }
  }
}
