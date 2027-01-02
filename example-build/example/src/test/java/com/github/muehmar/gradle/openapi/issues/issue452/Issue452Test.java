package com.github.muehmar.gradle.openapi.issues.issue452;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.util.MapperFactory;
import org.junit.jupiter.api.Test;

/** Issue 452: a specification with an unquoted version, i.e. a number in YAML, is supported. */
class Issue452Test {
  @Test
  void deserialize_when_specWithUnquotedVersion_then_dtoGenerated() throws Exception {
    final UserDto dto =
        MapperFactory.jsonMapper().readValue("{\"name\":\"Dexter\"}", UserDto.class);

    assertEquals("Dexter", dto.getName());
  }
}
