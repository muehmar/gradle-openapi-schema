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
 * The properties 'propertyName' and 'PropertyName' both yield getPropertyName(), see issue #443.
 * 'PropertyName' is mapped to the Java name 'propertyNameUpper': the api uses the mapped name,
 * while the JSON name stays the name in the specification.
 */
class Issue443Test {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void readValue_when_bothProperties_then_mappedPropertyReadFromItsSpecificationName()
      throws Exception {
    final CasingDto dto =
        MAPPER.readValue("{\"propertyName\":1,\"PropertyName\":\"abc\"}", CasingDto.class);

    assertEquals(Optional.of(1), dto.getPropertyNameOpt());
    assertEquals("abc", dto.getPropertyNameUpper());
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetter_then_specificationNamesAsKeys()
      throws Exception {
    final CasingDto dto =
        CasingDto.builder()
            .setPropertyNameUpper("abc")
            .andAllOptionals()
            .setPropertyName(1)
            .build();

    assertEquals("{\"PropertyName\":\"abc\",\"propertyName\":1}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void writeValueAsString_when_readValue_then_roundTrips() throws Exception {
    final String json = "{\"PropertyName\":\"abc\",\"propertyName\":1}";

    final CasingDto dto = MAPPER.readValue(json, CasingDto.class);

    assertEquals(json, MAPPER.writeValueAsString(dto));
  }

  @Test
  void withPropertyNameUpper_when_called_then_onlyMappedPropertyChanged() throws Exception {
    final CasingDto dto =
        CasingDto.builder()
            .setPropertyNameUpper("abc")
            .andAllOptionals()
            .setPropertyName(1)
            .build()
            .withPropertyNameUpper("xyz");

    assertEquals("xyz", dto.getPropertyNameUpper());
    assertEquals(Optional.of(1), dto.getPropertyNameOpt());
    assertEquals("{\"PropertyName\":\"xyz\",\"propertyName\":1}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void build_when_additionalPropertiesWithTheJsonNames_then_explicitPropertiesWin()
      throws Exception {
    final CasingDto dto =
        CasingDto.builder()
            .setPropertyNameUpper("abc")
            .andAllOptionals()
            .setPropertyName(1)
            .addAdditionalProperty("PropertyName", "x")
            .addAdditionalProperty("propertyName", "y")
            .build();

    assertEquals("abc", dto.getPropertyNameUpper());
    assertEquals(Optional.of(1), dto.getPropertyNameOpt());
    assertEquals(Tristate.ofAbsent(), dto.getAdditionalProperty("PropertyName"));
    assertEquals(Tristate.ofAbsent(), dto.getAdditionalProperty("propertyName"));
    assertEquals("{\"PropertyName\":\"abc\",\"propertyName\":1}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_valid_then_noViolations() throws Exception {
    final CasingDto dto =
        MAPPER.readValue("{\"propertyName\":1,\"PropertyName\":\"abc\"}", CasingDto.class);

    assertEquals(Collections.emptyList(), formatViolations(validate(dto)));
    assertTrue(dto.isValid());
  }

  @Test
  void validate_when_mappedPropertyTooLong_then_violationOnTheMappedName() throws Exception {
    final CasingDto dto =
        MAPPER.readValue("{\"propertyName\":1,\"PropertyName\":\"abcdef\"}", CasingDto.class);

    assertEquals(
        List.of("propertyNameUpper_ -> size must be between 0 and 5"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void validate_when_mappedRequiredPropertyMissing_then_violationOnTheMappedName()
      throws Exception {
    final CasingDto dto = MAPPER.readValue("{\"propertyName\":1}", CasingDto.class);

    assertEquals(
        List.of("propertyNameUpper_ -> must not be null"), formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
