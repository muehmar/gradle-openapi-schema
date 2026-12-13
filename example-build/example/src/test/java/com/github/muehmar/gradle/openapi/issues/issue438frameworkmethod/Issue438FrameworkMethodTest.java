package com.github.muehmar.gradle.openapi.issues.issue438frameworkmethod;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * A property colliding with the public framework method {@code getPropertyCount()}, see issue #438.
 * The method carries the {@code @Min}/{@code @Max} constraints of {@code minProperties} / {@code
 * maxProperties} and must stay getter-shaped for bean validation to discover it, hence it is
 * renamed to {@code getPropertyCount1()} and the property keeps its own getter. The renamed method
 * carries no underscore, which would take the place of the validation getter of the property.
 */
class Issue438FrameworkMethodTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void getPropertyCount_when_propertyOfThatName_then_returnsTheProperty() throws Exception {
    final FrameworkMethodCollisionDto dto =
        MAPPER.readValue("{\"propertyCount\":\"aValue\"}", FrameworkMethodCollisionDto.class);

    assertEquals("aValue", dto.getPropertyCount());
  }

  @Test
  void getPropertyCount1_when_propertyOfThatName_then_countsTheProperties() throws Exception {
    final FrameworkMethodCollisionDto dto =
        MAPPER.readValue("{\"propertyCount\":\"aValue\"}", FrameworkMethodCollisionDto.class);

    // The renamed framework method still counts the present properties.
    assertEquals(1, dto.getPropertyCount1());
  }

  @Test
  void serialize_when_propertyNamedAfterTheFrameworkMethod_then_propertyWritten() throws Exception {
    final FrameworkMethodCollisionDto dto =
        FrameworkMethodCollisionDto.builder().setPropertyCount("aValue").build();

    assertEquals("{\"propertyCount\":\"aValue\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_fewerPropertiesThanMinProperties_then_violationOnTheRenamedMethod()
      throws Exception {
    final FrameworkMethodCollisionDto dto =
        MAPPER.readValue("{\"propertyCount\":\"aValue\"}", FrameworkMethodCollisionDto.class);

    // The renamed method still carries the @Min of minProperties.
    assertFalse(dto.isValid());
    assertEquals(Set.of("propertyCount1"), propertyPaths(dto));
  }

  @Test
  void validate_when_propertyTooShort_then_violationOnTheValidationGetterOfTheProperty()
      throws Exception {
    final FrameworkMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"propertyCount\":\"abc\",\"other\":\"anotherValue\"}",
            FrameworkMethodCollisionDto.class);

    // The same property path as without the collision, for the default suffix '_'.
    assertFalse(dto.isValid());
    assertEquals(Set.of("propertyCount_"), propertyPaths(dto));
  }

  @Test
  void validate_when_minPropertiesReached_then_valid() throws Exception {
    final FrameworkMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"propertyCount\":\"aValue\",\"other\":\"anotherValue\"}",
            FrameworkMethodCollisionDto.class);

    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
  }

  private static Set<String> propertyPaths(FrameworkMethodCollisionDto dto) {
    return validate(dto).stream()
        .map(v -> v.getPropertyPath().toString())
        .collect(Collectors.toSet());
  }
}
