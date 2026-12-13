package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * A property named like a private validation method of the dto, see issue #438. The validation
 * methods are never called by generated code, hence they are renamed with a counter; bean
 * validation still finds them, only the property path of a violation moves.
 */
class Issue438ValidationMethodTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void validate_when_oneOfMemberValid_then_valid() throws Exception {
    final OneOfValidationMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"oneOf\":\"ab\",\"invalidOneOf\":\"c\"}", OneOfValidationMethodCollisionDto.class);

    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
    assertEquals("{\"invalidOneOf\":\"c\",\"oneOf\":\"ab\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_oneOfMemberInvalid_then_violationThroughTheRenamedGetter() throws Exception {
    final OneOfValidationMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"oneOf\":\"a\",\"invalidOneOf\":\"c\"}", OneOfValidationMethodCollisionDto.class);

    assertFalse(dto.isValid());
    // The member is reported through the renamed getInvalidOneOf1().
    assertEquals(
        Set.of(
            "validAgainstNoOneOfSchema",
            "invalidOneOf1[OneOfValidationMethodCollisionLeaf].oneOf_"),
        paths(dto));
  }

  @Test
  void validate_when_anyOfMemberValid_then_valid() throws Exception {
    final AnyOfValidationMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"anyOf\":\"ab\",\"invalidAnyOf\":\"c\"}", AnyOfValidationMethodCollisionDto.class);

    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
  }

  @Test
  void validate_when_anyOfMemberInvalid_then_violationThroughTheRenamedGetter() throws Exception {
    final AnyOfValidationMethodCollisionDto dto =
        MAPPER.readValue(
            "{\"anyOf\":\"a\",\"invalidAnyOf\":\"c\"}", AnyOfValidationMethodCollisionDto.class);

    assertFalse(dto.isValid());
    // The member is reported through the renamed getInvalidAnyOf1().
    assertEquals(
        Set.of(
            "validAgainstNoAnyOfSchema",
            "invalidAnyOf1[AnyOfValidationMethodCollisionLeaf].anyOf_"),
        paths(dto));
  }

  @Test
  void validate_when_requiredAdditionalPropertyPresent_then_allPropertiesReadable()
      throws Exception {
    final RequiredAdditionalPropertyCollisionDto dto =
        MAPPER.readValue(
            "{\"name\":\"n\",\"nameAsObject\":\"o\",\"nameInternal\":\"i\"}",
            RequiredAdditionalPropertyCollisionDto.class);

    assertEquals("n", dto.getName());
    assertEquals("o", dto.getNameAsObject());
    assertEquals("i", dto.getNameInternal());
    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
  }

  @Test
  void validate_when_requiredAdditionalPropertyMissing_then_violationOnTheRenamedMethod()
      throws Exception {
    final RequiredAdditionalPropertyCollisionDto dto =
        MAPPER.readValue(
            "{\"nameAsObject\":\"o\",\"nameInternal\":\"i\"}",
            RequiredAdditionalPropertyCollisionDto.class);

    assertFalse(dto.isValid());
    assertEquals(Set.of("nameAsObject1"), paths(dto));
  }

  @Test
  void validate_when_deepValidatedRequiredAdditionalPropertyInvalid_then_violationOnRenamedGetter()
      throws Exception {
    final RequiredAdditionalPropertyDeepValidationCollisionDto dto =
        MAPPER.readValue(
            "{\"item\":{\"value\":\"a\"},\"item_\":\"x\"}",
            RequiredAdditionalPropertyDeepValidationCollisionDto.class);

    assertEquals("x", dto.getItem_());
    assertFalse(dto.isValid());
    // Reported through the renamed deep validation getter getItem_1() and, like every additional
    // property, through the @Valid getter of the additional properties.
    assertEquals(Set.of("item_1.value_", "additionalProperties_[item].value_"), paths(dto));
  }

  @Test
  void validate_when_deepValidatedRequiredAdditionalPropertyValid_then_valid() throws Exception {
    final RequiredAdditionalPropertyDeepValidationCollisionDto dto =
        MAPPER.readValue(
            "{\"item\":{\"value\":\"ab\"},\"item_\":\"x\"}",
            RequiredAdditionalPropertyDeepValidationCollisionDto.class);

    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
  }

  private static <T> Set<String> paths(T dto) {
    return validate(dto).stream()
        .map(v -> v.getPropertyPath().toString())
        .collect(Collectors.toSet());
  }
}
