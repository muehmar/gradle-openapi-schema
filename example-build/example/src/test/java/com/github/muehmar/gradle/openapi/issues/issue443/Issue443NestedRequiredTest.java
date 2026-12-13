package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The allOf composition of 'Envelope' makes the property 'PropertyName' of the 'Sample' required,
 * hence the copy EnvelopeSampleDto of the SampleDto is generated. The copy inherits the mapping of
 * 'PropertyName' to 'propertyNameUpper' from the SampleDto.
 */
class Issue443NestedRequiredTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void readValue_when_bothProperties_then_promotedDtoUsesMappedName() throws Exception {
    final EnvelopeDto dto =
        MAPPER.readValue(
            "{\"sample\":{\"propertyName\":1,\"PropertyName\":\"abc\"}}", EnvelopeDto.class);

    final Optional<EnvelopeSampleDto> sample = dto.getSampleOpt();
    assertEquals(Optional.of("abc"), sample.map(EnvelopeSampleDto::getPropertyNameUpper));
    assertEquals(Optional.of(1), sample.flatMap(EnvelopeSampleDto::getPropertyNameOpt));
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetter_then_specificationNamesAsKeys()
      throws Exception {
    final EnvelopeSampleDto sample =
        EnvelopeSampleDto.builder()
            .setPropertyNameUpper("abc")
            .andAllOptionals()
            .setPropertyName(1)
            .build();

    assertEquals(
        "{\"PropertyName\":\"abc\",\"propertyName\":1}", MAPPER.writeValueAsString(sample));
  }

  @Test
  void validate_when_promotedRequiredPropertyMissingInEnvelope_then_violationOnTheMappedName()
      throws Exception {
    final EnvelopeDto dto =
        MAPPER.readValue("{\"sample\":{\"propertyName\":1}}", EnvelopeDto.class);

    assertEquals(
        List.of("envelopeEnvelopeBaseDto.sample_.propertyNameUpper_ -> must not be null"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
