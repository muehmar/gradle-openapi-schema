package com.github.muehmar.gradle.openapi.issues.issue450;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import org.junit.jupiter.api.Test;

/**
 * Issue 450: a property name mapping can refer to the dto by the name of the generated class as
 * well as by the unescaped name if the name of the schema contains characters which get escaped.
 */
class Issue450Test {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();
  private static final String JSON = "{\"Name\":\"upper\",\"name\":\"lower\"}";

  @Test
  void getters_when_mappedWithClassName_then_mappedNameUsed() throws Exception {
    final Class_NameDto dto = MAPPER.readValue(JSON, Class_NameDto.class);

    assertEquals("lower", dto.getName());
    assertEquals("upper", dto.getNameUpper());
    assertEquals(JSON, MAPPER.writeValueAsString(dto));
  }

  @Test
  void getters_when_mappedWithUnescapedName_then_mappedNameUsed() throws Exception {
    final Schema_NameDto dto = MAPPER.readValue(JSON, Schema_NameDto.class);

    assertEquals("lower", dto.getName());
    assertEquals("upper", dto.getNameUpper());
    assertEquals(JSON, MAPPER.writeValueAsString(dto));
  }
}
