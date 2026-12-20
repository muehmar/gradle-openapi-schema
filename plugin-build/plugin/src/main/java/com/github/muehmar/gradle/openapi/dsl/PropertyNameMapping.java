package com.github.muehmar.gradle.openapi.dsl;

import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import java.io.Serializable;
import java.util.Optional;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Maps a property of a dto to a different Java name, while its JSON name stays the name in the
 * specification.
 */
@EqualsAndHashCode
@ToString
public class PropertyNameMapping implements Serializable {
  private String dtoName;
  private String propertyName;
  private String javaName;

  // DSL API
  public void setDtoName(String dtoName) {
    this.dtoName = dtoName;
  }

  // DSL API
  public void setPropertyName(String propertyName) {
    this.propertyName = propertyName;
  }

  // DSL API
  public void setJavaName(String javaName) {
    this.javaName = javaName;
  }

  String getDtoName() {
    return dtoName;
  }

  String getPropertyName() {
    return propertyName;
  }

  boolean mapsSamePropertyAs(PropertyNameMapping other) {
    return dtoName.equals(other.dtoName) && propertyName.equals(other.propertyName);
  }

  void assertComplete() {
    assertSet("dtoName", dtoName);
    assertSet("propertyName", propertyName);
    assertSet("javaName", javaName);
  }

  private void assertSet(String attribute, String value) {
    if (isBlank(value)) {
      throw new OpenApiGeneratorException(
          "Invalid configuration for propertyNameMapping with dtoName '%s', propertyName '%s' and "
              + "javaName '%s': %s must be set and must not be blank.",
          dtoName, propertyName, javaName, attribute);
    }
  }

  private static boolean isBlank(String value) {
    return Optional.ofNullable(value).map(String::trim).map(String::isEmpty).orElse(true);
  }

  public com.github.muehmar.gradle.openapi.generator.settings.PropertyNameMapping
      toSettingsPropertyNameMapping() {
    return new com.github.muehmar.gradle.openapi.generator.settings.PropertyNameMapping(
        dtoName, propertyName, javaName);
  }
}
