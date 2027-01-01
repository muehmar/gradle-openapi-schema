package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.github.muehmar.gradle.openapi.issues.issue443.util.Tristate;
import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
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
  void validate_when_mappedPropertyTooLong_then_violationOnTheMappedName() throws Exception {
    final CasingDto dto =
        MAPPER.readValue("{\"propertyName\":1,\"PropertyName\":\"abcdef\"}", CasingDto.class);

    assertEquals(
        List.of("propertyNameUpper_ -> size must be between 0 and 5"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
