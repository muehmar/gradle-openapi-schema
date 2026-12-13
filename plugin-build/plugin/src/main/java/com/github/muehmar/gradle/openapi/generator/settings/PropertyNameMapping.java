package com.github.muehmar.gradle.openapi.generator.settings;

import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import java.io.Serializable;
import lombok.Value;

/**
 * Maps the property {@code propertyName} of the dto {@code dtoName} to the Java name {@code
 * javaName}. The JSON name of the property stays the name in the specification, every identifier in
 * the generated code derives from {@code javaName} instead.
 *
 * <p>The {@code dtoName} is the name of the generated class including the suffix. It is matched
 * against the name of the default dto of a schema, hence its request and response dtos get the same
 * mappings.
 */
@Value
public class PropertyNameMapping implements Serializable {
  String dtoName;
  String propertyName;
  String javaName;

  public boolean matches(PojoName defaultDtoName, Name property) {
    return dtoName.equals(defaultDtoName.asString()) && propertyName.equals(property.asString());
  }
}
