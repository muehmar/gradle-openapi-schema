package com.github.muehmar.gradle.openapi.generator.java.model.name;

import com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties;
import lombok.EqualsAndHashCode;

/**
 * This name describes a property which is intended to be used as information within any message of
 * a warning or exception. It consists of the generated DTO class and the name of the property in
 * the specification.
 */
@EqualsAndHashCode
public class PropertyInfoName {
  private final String name;

  private PropertyInfoName(String name) {
    this.name = name;
  }

  public static PropertyInfoName fromPojoNameAndPropertyName(
      JavaPojoName pojoName, PropertyName propertyName) {
    return new PropertyInfoName(String.format("%s.%s", pojoName, propertyName));
  }

  /**
   * The name of the pseudo-property holding the additional properties of a DTO, used for the
   * validation of the additional properties.
   */
  public static PropertyInfoName forAdditionalProperties(JavaPojoName pojoName) {
    return fromPojoNameAndPropertyName(
        pojoName,
        PropertyName.fromName(
            JavaAdditionalProperties.additionalPropertiesName().getOriginalName()));
  }

  public String asString() {
    return name;
  }

  @Override
  public String toString() {
    return asString();
  }
}
