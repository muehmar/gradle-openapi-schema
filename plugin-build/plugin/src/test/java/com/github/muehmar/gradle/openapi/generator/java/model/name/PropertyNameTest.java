package com.github.muehmar.gradle.openapi.generator.java.model.name;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import org.junit.jupiter.api.Test;

class PropertyNameTest {

  @Test
  void equals_when_sameName_then_equal() {
    final PropertyName fromString = PropertyName.fromString("first-name");
    final PropertyName fromName = PropertyName.fromName(Name.ofString("first-name"));

    assertEquals(fromString, fromName);
    assertEquals(fromString.hashCode(), fromName.hashCode());
  }

  @Test
  void equals_when_differentNameWithSameJavaName_then_notEqual() {
    final PropertyName dashed = PropertyName.fromString("first-name");
    final PropertyName underscored = PropertyName.fromString("first_name");

    assertEquals(dashed.asJavaName().asString(), underscored.asJavaName().asString());
    assertNotEquals(dashed, underscored);
  }

  @Test
  void asJavaName_when_nameIsNoValidIdentifier_then_escaped() {
    assertEquals("first_name", PropertyName.fromString("first-name").asJavaName().asString());
    assertEquals("point_", PropertyName.fromString("point.").asJavaName().asString());
  }

  @Test
  void asJavaName_when_nameIsValidIdentifier_then_unchanged() {
    assertEquals("firstName", PropertyName.fromString("firstName").asJavaName().asString());
  }

  @Test
  void asStringAndToString_when_nameIsNoValidIdentifier_then_rawName() {
    final PropertyName propertyName = PropertyName.fromString("first-name");

    assertEquals("first-name", propertyName.asString());
    assertEquals("first-name", propertyName.toString());
    assertEquals(Name.ofString("first-name"), propertyName.asName());
  }
}
