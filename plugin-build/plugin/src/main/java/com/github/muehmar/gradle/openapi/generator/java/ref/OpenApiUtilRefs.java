package com.github.muehmar.gradle.openapi.generator.java.ref;

import com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.AdditionalPropertyClassGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.additionalproperties.NullableAdditionalPropertyClassGenerator;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;

/**
 * References to the helper classes, which are generated into the util package of the DTOs, see
 * {@link PojoSettings#getUtilPackageName()}.
 */
public class OpenApiUtilRefs {
  private OpenApiUtilRefs() {}

  public static final String TRISTATE_CLASSNAME = "Tristate";
  public static final String JACKSON_NULL_CONTAINER_CLASSNAME = "JacksonNullContainer";
  public static final String EMAIL_VALIDATOR_CLASSNAME = "EmailValidator";
  public static final String ZONED_DATE_TIME_DESERIALIZER_CLASSNAME = "ZonedDateTimeDeserializer";

  public static String tristate(PojoSettings settings) {
    return utilRef(settings, TRISTATE_CLASSNAME);
  }

  public static String jacksonNullContainer(PojoSettings settings) {
    return utilRef(settings, JACKSON_NULL_CONTAINER_CLASSNAME);
  }

  public static String emailValidator(PojoSettings settings) {
    return utilRef(settings, EMAIL_VALIDATOR_CLASSNAME);
  }

  public static String additionalProperty(PojoSettings settings) {
    return utilRef(settings, AdditionalPropertyClassGenerator.CLASSNAME);
  }

  public static String nullableAdditionalProperty(PojoSettings settings) {
    return utilRef(settings, NullableAdditionalPropertyClassGenerator.CLASSNAME);
  }

  public static String zonedDateTimeDeserializer(PojoSettings settings) {
    return utilRef(settings, ZONED_DATE_TIME_DESERIALIZER_CLASSNAME);
  }

  private static String utilRef(PojoSettings settings, String className) {
    return settings.getUtilPackageName().qualifiedClassName(className);
  }
}
