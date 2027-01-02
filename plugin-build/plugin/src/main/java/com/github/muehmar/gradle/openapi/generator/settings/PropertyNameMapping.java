package com.github.muehmar.gradle.openapi.generator.settings;

import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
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
 * against the name of the default dto of a schema - either the class name or the unescaped name, in
 * case the schema name contains characters which are not allowed in a class name -, hence its
 * request and response dtos get the same mappings. A dto which is a copy of another dto, e.g.
 * created by the promotion of nested required properties, is matched by the name of the dto it is
 * copied from, i.e. it inherits its mappings.
 */
@Value
public class PropertyNameMapping implements Serializable {
  String dtoName;
  String propertyName;
  String javaName;

  public boolean matches(PojoName originDtoName, Name property) {
    return matchesDtoName(originDtoName) && propertyName.equals(property.asString());
  }

  private boolean matchesDtoName(PojoName originDtoName) {
    final String className = JavaPojoName.fromPojoName(originDtoName).asString();
    return dtoName.equals(className) || dtoName.equals(originDtoName.asString());
  }
}
