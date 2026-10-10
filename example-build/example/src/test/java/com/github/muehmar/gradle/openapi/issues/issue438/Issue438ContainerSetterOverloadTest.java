package com.github.muehmar.gradle.openapi.issues.issue438;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Two builder setters named setName_ - the one for the nullable items of the list 'name' and the
 * one of the property 'name_' - are legal overloads, see issue #438. They must not let the
 * generation fail, and each must set its own property.
 */
class Issue438ContainerSetterOverloadTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void build_when_bothOverloadsUsed_then_eachSetsItsOwnProperty() throws Exception {
    final ContainerSetterOverloadDto dto =
        ContainerSetterOverloadDto.builder()
            .setName_(Arrays.asList(Optional.of("a"), Optional.empty()))
            .setName_("aValue")
            .build();

    assertEquals(Arrays.asList(Optional.of("a"), Optional.empty()), dto.getName());
    assertEquals("aValue", dto.getName_());
    assertEquals("{\"name\":[\"a\",null],\"name_\":\"aValue\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void deserialize_when_bothPropertiesPresent_then_bothMapped() throws Exception {
    final ContainerSetterOverloadDto dto =
        MAPPER.readValue(
            "{\"name\":[\"a\",null],\"name_\":\"aValue\"}", ContainerSetterOverloadDto.class);

    final List<Optional<String>> expected = Arrays.asList(Optional.of("a"), Optional.empty());
    assertEquals(expected, dto.getName());
    assertEquals("aValue", dto.getName_());
  }
}
