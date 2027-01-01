package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.issues.issue443.util.Tristate;
import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The optional properties 'value' and 'Value' (nullable) both yield setValue(String) and
 * withValue(String), see issue #443. 'Value' is mapped to the Java name 'valueUpper', the required
 * and nullable 'nullableRequired' to 'mandatory': the getters, setters and the flags of the
 * presence and null values use the mapped names, the JSON names stay the names in the
 * specification. The request dto inherits the mappings.
 */
class Issue443FlagsTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void readValue_when_allPropertiesWithValues_then_mappedGettersReturnValues() throws Exception {
    final FlagsDto dto =
        MAPPER.readValue(
            "{\"Value\":\"V\",\"id\":\"id-1\",\"nullableRequired\":\"m\",\"value\":\"v\"}",
            FlagsDto.class);

    assertEquals(Optional.of("v"), dto.getValueOpt());
    assertEquals(Tristate.ofValue("V"), dto.getValueUpperTristate());
    assertEquals(Optional.of("m"), dto.getMandatoryOpt());
    assertEquals("m", dto.getMandatoryOr("default"));
  }

  @Test
  void readValue_when_mappedPropertiesNullOrAbsent_then_nullDistinguishedFromAbsent()
      throws Exception {
    final String nullJson = "{\"Value\":null,\"nullableRequired\":null}";
    final String absentJson = "{\"nullableRequired\":null}";

    final FlagsDto nullDto = MAPPER.readValue(nullJson, FlagsDto.class);
    final FlagsDto absentDto = MAPPER.readValue(absentJson, FlagsDto.class);

    assertEquals(Tristate.ofNull(), nullDto.getValueUpperTristate());
    assertEquals(Optional.empty(), nullDto.getMandatoryOpt());
    assertEquals("default", nullDto.getMandatoryOr("default"));
    assertEquals(nullJson, MAPPER.writeValueAsString(nullDto));
    assertEquals(Collections.emptyList(), formatViolations(validate(nullDto)));
    assertTrue(nullDto.isValid());

    assertEquals(Tristate.ofAbsent(), absentDto.getValueUpperTristate());
    assertEquals(absentJson, MAPPER.writeValueAsString(absentDto));
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetters_then_specificationNamesAsKeys()
      throws Exception {
    final FlagsDto dto =
        FlagsDto.builder()
            .setMandatory("m")
            .andAllOptionals()
            .setId("id-1")
            .setValue("v")
            .setValueUpper("V")
            .build();

    assertEquals(
        "{\"Value\":\"V\",\"id\":\"id-1\",\"nullableRequired\":\"m\",\"value\":\"v\"}",
        MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_mappedRequiredNullablePropertyAbsent_then_violationOnTheMappedFlag()
      throws Exception {
    final FlagsDto dto = MAPPER.readValue("{\"Value\":null}", FlagsDto.class);

    assertEquals(
        List.of("mandatoryPresent -> mandatory is required but it is not present"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void requestDto_when_readValueAndWriteValueAsString_then_mappedNamesAndSpecificationKeys()
      throws Exception {
    final String json = "{\"Value\":null,\"nullableRequired\":\"m\",\"value\":\"v\"}";

    final FlagsRequestDto dto = MAPPER.readValue(json, FlagsRequestDto.class);

    assertEquals(Tristate.ofNull(), dto.getValueUpperTristate());
    assertEquals(Optional.of("m"), dto.getMandatoryOpt());
    assertEquals(Optional.of("v"), dto.getValueOpt());
    assertEquals(json, MAPPER.writeValueAsString(dto));
  }
}
