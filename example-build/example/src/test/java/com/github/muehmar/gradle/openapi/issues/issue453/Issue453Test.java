package com.github.muehmar.gradle.openapi.issues.issue453;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

/**
 * Issue 453: an anyOf which is not valid against the schema described by the discriminator, but
 * against another one, must be reported as violation instead of throwing an exception.
 */
class Issue453Test {
  private static final String DISCRIMINATOR_VIOLATION =
      "validAgainstTheCorrectAnyOfSchema -> Not valid against the schema described by the"
          + " anyOf-discriminator";

  @Test
  void validate_when_constraintOfDiscriminatorSchemaViolated_then_violations() throws Exception {
    final PetDto dto = readPet("{\"type\":\"Cat\",\"name\":\"Tom\",\"lives\":12}");

    assertEquals(
        Arrays.asList(
            "invalidAnyOf[Cat].lives_ -> must be less than or equal to 9", DISCRIMINATOR_VIOLATION),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void validate_when_unknownEnumValueForDiscriminatorSchema_then_violations() throws Exception {
    final PetDto dto = readPet("{\"type\":\"Cat\",\"name\":\"Tom\",\"color\":\"green\"}");

    assertEquals(
        Arrays.asList(
            "invalidAnyOf[Cat].color_ -> must match \"black|white\"", DISCRIMINATOR_VIOLATION),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void validate_when_unknownDiscriminator_then_violation() throws Exception {
    final PetDto dto = readPet("{\"type\":\"Bird\",\"name\":\"Tweety\"}");

    assertEquals(
        Collections.singletonList(DISCRIMINATOR_VIOLATION), formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void validate_when_validAgainstSchemaOfDiscriminator_then_noViolation() throws Exception {
    final PetDto dto = readPet("{\"type\":\"Cat\",\"name\":\"Tom\"}");

    assertEquals(0, validate(dto).size());
    assertTrue(dto.isValid());
  }

  private static PetDto readPet(String json) throws Exception {
    return MapperFactory.jsonMapper().readValue(json, PetDto.class);
  }
}
