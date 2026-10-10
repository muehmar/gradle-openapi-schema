package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A property named after the private field holding the additional properties, see issue #438. The
 * field is private and has to give way to the property; the property and the additional properties
 * must both survive a round trip.
 */
class Issue438AdditionalPropertiesFieldTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void deserialize_when_propertyNamedAfterTheAdditionalPropertiesField_then_bothMapped()
      throws Exception {
    final AdditionalPropertiesFieldCollisionDto dto =
        MAPPER.readValue(
            "{\"additionalProperties\":\"aValue\",\"foo\":\"bar\"}",
            AdditionalPropertiesFieldCollisionDto.class);

    assertEquals("aValue", dto.getAdditionalProperties());
    assertEquals(1, dto.additionalProperties().size());
    assertEquals("foo", dto.additionalProperties().get(0).getName());
    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
  }

  @Test
  void serialize_when_propertyNamedAfterTheAdditionalPropertiesField_then_bothWritten()
      throws Exception {
    final AdditionalPropertiesFieldCollisionDto dto =
        AdditionalPropertiesFieldCollisionDto.builder()
            .setAdditionalProperties("aValue")
            .andAllOptionals()
            .addAdditionalProperty("foo", "bar")
            .build();

    assertEquals(
        "{\"additionalProperties\":\"aValue\",\"foo\":\"bar\"}", MAPPER.writeValueAsString(dto));
  }
}
