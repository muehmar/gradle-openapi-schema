package com.github.muehmar.gradle.openapi.issues.issue438validationsuffix;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;

/**
 * The json getter and the validation getter are both anchors resolved in the scope of the dto, so
 * they have to avoid each other too, see issue #438. With a {@code validationMethods.getterSuffix}
 * of {@code Json} both anchors of 'name' plainly resolve to {@code getNameJson()}, which the
 * sibling 'nameJson' occupies; resolved independently they declare one name twice.
 */
class Issue438ValidationSuffixTest {

  @Test
  void validate_when_bothPropertiesValid_then_noViolations() {
    final JsonAndValidationAnchorCollisionDto dto =
        JsonAndValidationAnchorCollisionDto.fullBuilder().setName("ab").setNameJson("abc").build();

    assertEquals(Set.of(), validate(dto));
    assertTrue(dto.isValid());
  }

  @Test
  void validate_when_propertyTooShort_then_violationOnItsOwnValidationGetter() {
    final JsonAndValidationAnchorCollisionDto dto =
        JsonAndValidationAnchorCollisionDto.fullBuilder().setName("a").setNameJson("abc").build();

    assertEquals(Set.of("nameJson2"), propertyPaths(validate(dto)));
  }

  @Test
  void validate_when_siblingTooShort_then_violationOnTheSiblingsValidationGetter() {
    final JsonAndValidationAnchorCollisionDto dto =
        JsonAndValidationAnchorCollisionDto.fullBuilder().setName("ab").setNameJson("ab").build();

    assertEquals(Set.of("nameJsonJson1"), propertyPaths(validate(dto)));
  }

  private static Set<String> propertyPaths(
      Set<ConstraintViolation<JsonAndValidationAnchorCollisionDto>> violations) {
    return violations.stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
  }
}
