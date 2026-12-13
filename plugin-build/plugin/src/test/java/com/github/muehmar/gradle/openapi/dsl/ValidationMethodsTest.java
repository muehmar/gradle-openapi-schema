package com.github.muehmar.gradle.openapi.dsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gradle.api.InvalidUserDataException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidationMethodsTest {

  @Test
  void getGetterSuffixOrDefault_when_notSet_then_underscore() {
    assertEquals("_", ValidationMethods.allUndefined().getGetterSuffixOrDefault());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "Raw", "json", "RawJson"})
  void getGetterSuffixOrDefault_when_set_then_returnsIt(String suffix) {
    final ValidationMethods validationMethods = new ValidationMethods(null, suffix, null);

    assertEquals(suffix, validationMethods.getGetterSuffixOrDefault());
  }

  @Test
  void getGetterSuffixOrDefault_when_suffixOfTheJsonGetter_then_rejected() {
    final ValidationMethods validationMethods = new ValidationMethods(null, "Json", null);

    final InvalidUserDataException exception =
        assertThrows(InvalidUserDataException.class, validationMethods::getGetterSuffixOrDefault);

    assertTrue(exception.getMessage().contains("'Json'"), exception.getMessage());
    assertTrue(exception.getMessage().contains("getterSuffix"), exception.getMessage());
  }
}
