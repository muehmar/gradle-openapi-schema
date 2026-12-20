package com.github.muehmar.gradle.openapi.generator.java.model.name;

import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import lombok.EqualsAndHashCode;

/**
 * The name of a property as defined in the specification. It identifies the property, i.e. two
 * members with the same {@link PropertyName} represent the same property. It is the JSON name of
 * the property, i.e. its default serialized name, which XML serialization may override with {@code
 * xml.name}. The identifiers in the generated code derive from the {@link JavaName} of a member
 * instead.
 */
@EqualsAndHashCode
public class PropertyName {
  private final Name name;

  private PropertyName(Name name) {
    this.name = name;
  }

  public static PropertyName fromName(Name name) {
    return new PropertyName(name);
  }

  public static PropertyName fromString(String name) {
    return new PropertyName(Name.ofString(name));
  }

  /** The default {@link JavaName} of the property, used unless the property is mapped. */
  public JavaName asJavaName() {
    return JavaName.fromName(name);
  }

  public Name asName() {
    return name;
  }

  public String asString() {
    return name.asString();
  }

  @Override
  public String toString() {
    return asString();
  }
}
