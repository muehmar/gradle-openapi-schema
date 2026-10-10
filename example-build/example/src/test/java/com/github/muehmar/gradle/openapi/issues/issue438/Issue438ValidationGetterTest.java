package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.ConstraintViolation;
import org.junit.jupiter.api.Test;

/**
 * A property whose validation getter is named like the api getter of a sibling, see issue #438: the
 * validation getter of 'name' is getName_(), the api getter of 'name_'. The validation getter is an
 * anchor and therefore renamed, the constraints of both properties must still be evaluated.
 */
class Issue438ValidationGetterTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void validate_when_bothPropertiesValid_then_noViolations() throws Exception {
    final ValidationGetterCollisionDto dto =
        MAPPER.readValue("{\"name\":\"ab\",\"name_\":\"abc\"}", ValidationGetterCollisionDto.class);

    assertEquals("ab", dto.getName());
    assertEquals("abc", dto.getName_());
    assertEquals(Set.of(), validate(dto));
    assertTrue(dto.isValid());
  }

  @Test
  void validate_when_propertyTooShort_then_violationOnItsRenamedValidationGetter()
      throws Exception {
    final ValidationGetterCollisionDto dto =
        MAPPER.readValue("{\"name\":\"a\",\"name_\":\"abc\"}", ValidationGetterCollisionDto.class);

    assertEquals(Set.of("name_1"), propertyPaths(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void validate_when_siblingTooShort_then_violationOnTheSiblingsValidationGetter()
      throws Exception {
    final ValidationGetterCollisionDto dto =
        MAPPER.readValue("{\"name\":\"ab\",\"name_\":\"ab\"}", ValidationGetterCollisionDto.class);

    assertEquals(Set.of("name__"), propertyPaths(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void serialize_when_siblingNamedAfterTheValidationGetter_then_bothPropertiesWritten()
      throws Exception {
    final ValidationGetterCollisionDto dto =
        ValidationGetterCollisionDto.builder().setName("ab").setName_("abc").build();

    assertEquals("{\"name\":\"ab\",\"name_\":\"abc\"}", MAPPER.writeValueAsString(dto));
  }

  private static Set<String> propertyPaths(
      Set<ConstraintViolation<ValidationGetterCollisionDto>> violations) {
    return violations.stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
  }
}
