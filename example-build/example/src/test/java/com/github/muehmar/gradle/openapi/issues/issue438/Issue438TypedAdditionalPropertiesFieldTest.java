package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A property named after the additional properties, which carry a type, see issue #438. The dto
 * validates the type of each additional property and must read them from the renamed field, not
 * from the property.
 */
class Issue438TypedAdditionalPropertiesFieldTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void validate_when_additionalPropertyOfTheCorrectType_then_validAndBothWritten()
      throws Exception {
    final TypedAdditionalPropertiesFieldCollisionDto dto =
        MAPPER.readValue(
            "{\"additionalProperties\":\"aValue\",\"foo\":1}",
            TypedAdditionalPropertiesFieldCollisionDto.class);

    assertEquals("aValue", dto.getAdditionalProperties());
    assertEquals(1, dto.additionalProperties().size());
    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
    assertEquals("{\"additionalProperties\":\"aValue\",\"foo\":1}", MAPPER.writeValueAsString(dto));
  }
}
