package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import com.github.muehmar.openapi.util.Tristate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The allOf composition of 'Casing', whose property 'PropertyName' is mapped to the Java name
 * 'propertyNameUpper', see issue #443. The composed dto contains both colliding properties as well
 * and inherits the mapped name from its member, without a mapping of its own.
 */
class Issue443CompositionTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  private static final String JSON =
      "{\"PropertyName\":\"abc\",\"extra\":\"x\",\"propertyName\":1}";

  @Test
  void readValue_when_bothProperties_then_compositionUsesMappedName() throws Exception {
    final CasingCompositionDto dto = MAPPER.readValue(JSON, CasingCompositionDto.class);

    assertEquals("abc", dto.getPropertyNameUpper());
    assertEquals(Optional.of(1), dto.getPropertyNameOpt());
    assertEquals(Optional.of("x"), dto.getExtraOpt());
  }

  @Test
  void getCasingDto_when_readValue_then_memberKeepsBothProperties() throws Exception {
    final CasingCompositionDto dto = MAPPER.readValue(JSON, CasingCompositionDto.class);

    final CasingDto casingDto = dto.getCasingDto();

    assertEquals("abc", casingDto.getPropertyNameUpper());
    assertEquals(Optional.of(1), casingDto.getPropertyNameOpt());
    // The property of the other member is passed to the member dto as additional property
    assertEquals(Tristate.ofValue("x"), casingDto.getAdditionalProperty("extra"));
    assertEquals(Tristate.ofAbsent(), casingDto.getAdditionalProperty("PropertyName"));
    assertEquals(
        "{\"PropertyName\":\"abc\",\"propertyName\":1,\"extra\":\"x\"}",
        MAPPER.writeValueAsString(casingDto));
  }

  @Test
  void writeValueAsString_when_readValue_then_roundTrips() throws Exception {
    final CasingCompositionDto dto = MAPPER.readValue(JSON, CasingCompositionDto.class);

    assertEquals(JSON, MAPPER.writeValueAsString(dto));
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetter_then_specificationNamesAsKeys()
      throws Exception {
    final CasingCompositionDto dto =
        CasingCompositionDto.builder()
            .setPropertyName(1)
            .setPropertyNameUpper("abc")
            .setExtra("x")
            .build();

    assertEquals(JSON, MAPPER.writeValueAsString(dto));
  }

  @Test
  void writeValueAsString_when_builtFromMemberDtos_then_specificationNamesAsKeys()
      throws Exception {
    final CasingDto casingDto =
        CasingDto.builder()
            .setPropertyNameUpper("abc")
            .andAllOptionals()
            .setPropertyName(1)
            .build();
    final ExtraDto extraDto = ExtraDto.builder().andAllOptionals().setExtra("x").build();

    final CasingCompositionDto dto =
        CasingCompositionDto.builder().setCasingDto(casingDto).setExtraDto(extraDto).build();

    assertEquals("abc", dto.getPropertyNameUpper());
    assertEquals(JSON, MAPPER.writeValueAsString(dto));
  }

  @Test
  void withPropertyNameUpper_when_called_then_memberConvertedWithTheNewValue() throws Exception {
    final CasingCompositionDto dto =
        MAPPER.readValue(JSON, CasingCompositionDto.class).withPropertyNameUpper("xyz");

    assertEquals("xyz", dto.getPropertyNameUpper());
    assertEquals("xyz", dto.getCasingDto().getPropertyNameUpper());
    assertEquals(Optional.of(1), dto.getCasingDto().getPropertyNameOpt());
  }

  @Test
  void validate_when_valid_then_noViolations() throws Exception {
    final CasingCompositionDto dto = MAPPER.readValue(JSON, CasingCompositionDto.class);

    assertEquals(Collections.emptyList(), formatViolations(validate(dto)));
    assertTrue(dto.isValid());
  }

  @Test
  void validate_when_mappedPropertyTooLong_then_violationOnTheMappedNameOfTheMember()
      throws Exception {
    final CasingCompositionDto dto =
        MAPPER.readValue(
            "{\"PropertyName\":\"abcdef\",\"propertyName\":1}", CasingCompositionDto.class);

    assertEquals(
        List.of("casingDto.propertyNameUpper_ -> size must be between 0 and 5"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
