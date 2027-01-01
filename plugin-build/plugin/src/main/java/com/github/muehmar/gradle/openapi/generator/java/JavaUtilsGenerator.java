package com.github.muehmar.gradle.openapi.generator.java;

import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.AdditionalPropertyClassGenerator.additionalPropertyClassGenerator;
import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.NullableAdditionalPropertyClassGenerator.nullableAdditionalPropertyClassGenerator;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.UtilsGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.TristateGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.AdditionalPropertyClassGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.NullableAdditionalPropertyClassGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.jackson.JacksonNullContainerGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.jackson.JacksonZonedDateTimeDeserializerGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.validation.email.EmailValidatorGenerator;
import com.github.muehmar.gradle.openapi.generator.java.model.JavaFileName;
import com.github.muehmar.gradle.openapi.generator.java.ref.OpenApiUtilRefs;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.writer.GeneratedFile;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.writer.Writer;

/**
 * Generates the helper classes into the util package of the DTOs, see {@link
 * PojoSettings#getUtilPackageName()}.
 */
public class JavaUtilsGenerator implements UtilsGenerator {
  @Override
  public PList<GeneratedFile> generateUtils(PojoSettings settings) {
    final PList<GeneratedFile> commonFiles =
        PList.of(
            utilFile(
                TristateGenerator.tristateClass(), OpenApiUtilRefs.TRISTATE_CLASSNAME, settings),
            utilFile(
                EmailValidatorGenerator.emailValidatorGenerator(),
                OpenApiUtilRefs.EMAIL_VALIDATOR_CLASSNAME,
                settings),
            utilFile(
                additionalPropertyClassGenerator(),
                AdditionalPropertyClassGenerator.CLASSNAME,
                settings),
            utilFile(
                nullableAdditionalPropertyClassGenerator(),
                NullableAdditionalPropertyClassGenerator.CLASSNAME,
                settings));
    final PList<GeneratedFile> jacksonFiles =
        PList.of(
            utilFile(
                JacksonNullContainerGenerator.containerClass(),
                OpenApiUtilRefs.JACKSON_NULL_CONTAINER_CLASSNAME,
                settings),
            utilFile(
                JacksonZonedDateTimeDeserializerGenerator.zonedDateTimeDeserializer(),
                OpenApiUtilRefs.ZONED_DATE_TIME_DESERIALIZER_CLASSNAME,
                settings));
    return settings.isJacksonJson() ? commonFiles.concat(jacksonFiles) : commonFiles;
  }

  private static GeneratedFile utilFile(
      Generator<Void, PojoSettings> generator, String className, PojoSettings settings) {
    final Writer writer = generator.generate(noData(), settings, javaWriter());
    final JavaFileName javaFileName =
        JavaFileName.fromPackageAndClassname(settings.getUtilPackageName(), className);
    return new GeneratedFile(javaFileName.asPath(), writer.asString());
  }

  private static Void noData() {
    return null;
  }
}
