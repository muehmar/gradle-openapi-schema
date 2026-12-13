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
 * The optional properties 'value' and 'Value' (nullable) both yield setValue(String) and
 * withValue(String), see issue #443. 'Value' is mapped to the Java name 'valueUpper', the required
 * and nullable 'nullableRequired' to 'mandatory': the getters, setters, withers and the flags of
 * the presence and null values use the mapped names, the JSON names stay the names in the
 * specification.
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
  void readValue_when_mappedPropertiesNull_then_nullAndNotAbsent() throws Exception {
    final String json = "{\"Value\":null,\"nullableRequired\":null}";

    final FlagsDto dto = MAPPER.readValue(json, FlagsDto.class);

    assertEquals(Tristate.ofNull(), dto.getValueUpperTristate());
    assertEquals(Optional.empty(), dto.getMandatoryOpt());
    assertEquals("default", dto.getMandatoryOr("default"));
    assertEquals(json, MAPPER.writeValueAsString(dto));
    assertEquals(Collections.emptyList(), formatViolations(validate(dto)));
    assertTrue(dto.isValid());
  }

  @Test
  void readValue_when_mappedNullablePropertyAbsent_then_absentAndNotWritten() throws Exception {
    final String json = "{\"nullableRequired\":null}";

    final FlagsDto dto = MAPPER.readValue(json, FlagsDto.class);

    assertEquals(Tristate.ofAbsent(), dto.getValueUpperTristate());
    assertEquals(json, MAPPER.writeValueAsString(dto));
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
  void writeValueAsString_when_builtWithOptionalAndTristateSetters_then_nullsWritten()
      throws Exception {
    final FlagsDto dto =
        FlagsDto.builder()
            .setMandatory(Optional.empty())
            .andAllOptionals()
            .setId(Optional.empty())
            .setValue(Optional.of("v"))
            .setValueUpper(Tristate.ofNull())
            .build();

    assertEquals(Tristate.ofNull(), dto.getValueUpperTristate());
    assertEquals(
        "{\"Value\":null,\"nullableRequired\":null,\"value\":\"v\"}",
        MAPPER.writeValueAsString(dto));
  }

  @Test
  void withValueUpper_when_called_then_onlyMappedPropertyChanged() throws Exception {
    final FlagsDto dto =
        FlagsDto.builder()
            .setMandatory("m")
            .andOptionals()
            .setValue("v")
            .setValueUpper("V")
            .build();

    final FlagsDto withValue = dto.withValueUpper("W");
    final FlagsDto withNull = dto.withValueUpper(Tristate.ofNull());
    final FlagsDto withAbsent = dto.withValueUpper(Tristate.ofAbsent());

    assertEquals(Tristate.ofValue("W"), withValue.getValueUpperTristate());
    assertEquals(Optional.of("v"), withValue.getValueOpt());
    assertEquals(
        "{\"Value\":null,\"nullableRequired\":\"m\",\"value\":\"v\"}",
        MAPPER.writeValueAsString(withNull));
    assertEquals(
        "{\"nullableRequired\":\"m\",\"value\":\"v\"}", MAPPER.writeValueAsString(withAbsent));
  }

  @Test
  void withMandatory_when_called_then_mappedRequiredPropertyChanged() throws Exception {
    final FlagsDto dto = FlagsDto.builder().setMandatory("m").andOptionals().build();

    assertEquals(Optional.of("n"), dto.withMandatory("n").getMandatoryOpt());
    assertEquals(
        "{\"nullableRequired\":null}",
        MAPPER.writeValueAsString(dto.withMandatory(Optional.empty())));
  }

  @Test
  void withValue_when_called_then_onlyUnmappedPropertyChanged() throws Exception {
    final FlagsDto dto =
        FlagsDto.builder()
            .setMandatory("m")
            .andOptionals()
            .setValue("v")
            .setValueUpper("V")
            .build();

    final FlagsDto withValue = dto.withValue("w");
    final FlagsDto withEmpty = dto.withValue(Optional.empty());

    assertEquals(Optional.of("w"), withValue.getValueOpt());
    assertEquals(Tristate.ofValue("V"), withValue.getValueUpperTristate());
    assertEquals(Optional.empty(), withEmpty.getValueOpt());
    assertEquals(Tristate.ofValue("V"), withEmpty.getValueUpperTristate());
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

  @Test
  void requestDto_when_builtWithMappedSetters_then_specificationNamesAsKeys() throws Exception {
    final FlagsRequestDto dto =
        FlagsRequestDto.builder()
            .setMandatory("m")
            .andOptionals()
            .setValue("v")
            .setValueUpper(Tristate.ofValue("V"))
            .build()
            .withValueUpper("W");

    assertEquals(
        "{\"Value\":\"W\",\"nullableRequired\":\"m\",\"value\":\"v\"}",
        MAPPER.writeValueAsString(dto));
  }

  @Test
  void requestDto_when_mappedRequiredNullablePropertyAbsent_then_violationOnTheMappedFlag()
      throws Exception {
    final FlagsRequestDto dto = MAPPER.readValue("{}", FlagsRequestDto.class);

    assertEquals(
        List.of("mandatoryPresent -> mandatory is required but it is not present"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }

  @Test
  void responseDto_when_builtWithMappedSetters_then_specificationNamesAsKeys() throws Exception {
    final FlagsResponseDto dto =
        FlagsResponseDto.builder()
            .setMandatory(Optional.empty())
            .andAllOptionals()
            .setId("id-1")
            .setValue("v")
            .setValueUpper("V")
            .build();

    assertEquals(Tristate.ofValue("V"), dto.getValueUpperTristate());
    assertEquals(
        "{\"Value\":\"V\",\"id\":\"id-1\",\"nullableRequired\":null,\"value\":\"v\"}",
        MAPPER.writeValueAsString(dto));
  }
}
