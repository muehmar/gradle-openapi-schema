package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import com.github.muehmar.openapi.util.Tristate;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Two companion flags of the same name, see issue #438: isNameNotNull is the flag of the optional
 * 'name' and of the optional and nullable 'nameNot'. Each property must keep its own flag, so that
 * an explicit null is told apart from an absent property for both of them.
 */
class Issue438FlagFieldBetweenFlagsTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void deserialize_when_bothAbsent_then_validAndNothingWritten() throws Exception {
    final FlagFieldCollisionBetweenFlagsDto dto =
        MAPPER.readValue("{}", FlagFieldCollisionBetweenFlagsDto.class);

    assertEquals(Optional.empty(), dto.getNameOpt());
    assertEquals(Tristate.ofAbsent(), dto.getNameNotTristate());
    assertTrue(dto.isValid());
    assertEquals("{}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void deserialize_when_nullablePropertyExplicitlyNull_then_validAndNullWritten() throws Exception {
    final FlagFieldCollisionBetweenFlagsDto dto =
        MAPPER.readValue("{\"nameNot\":null}", FlagFieldCollisionBetweenFlagsDto.class);

    assertEquals(Optional.empty(), dto.getNameOpt());
    assertEquals(Tristate.ofNull(), dto.getNameNotTristate());
    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
    assertEquals("{\"nameNot\":null}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_notNullablePropertyExplicitlyNull_then_invalid() throws Exception {
    final FlagFieldCollisionBetweenFlagsDto dto =
        MAPPER.readValue("{\"name\":null}", FlagFieldCollisionBetweenFlagsDto.class);

    assertEquals(Tristate.ofAbsent(), dto.getNameNotTristate());
    assertFalse(dto.isValid());
    assertEquals(
        Set.of("nameNotNull"),
        validate(dto).stream()
            .map(v -> v.getPropertyPath().toString())
            .collect(Collectors.toSet()));
  }

  @Test
  void serialize_when_bothPresent_then_bothWritten() throws Exception {
    final FlagFieldCollisionBetweenFlagsDto dto =
        MAPPER.readValue(
            "{\"name\":\"a\",\"nameNot\":\"b\"}", FlagFieldCollisionBetweenFlagsDto.class);

    assertEquals(Optional.of("a"), dto.getNameOpt());
    assertEquals(Tristate.ofValue("b"), dto.getNameNotTristate());
    assertTrue(dto.isValid());
    assertEquals("{\"name\":\"a\",\"nameNot\":\"b\"}", MAPPER.writeValueAsString(dto));
  }
}
