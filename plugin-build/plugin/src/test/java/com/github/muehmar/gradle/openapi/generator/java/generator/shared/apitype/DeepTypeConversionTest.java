package com.github.muehmar.gradle.openapi.generator.java.generator.shared.apitype;

import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.model.Type;
import com.github.muehmar.gradle.openapi.generator.model.type.ArrayType;
import com.github.muehmar.gradle.openapi.generator.model.type.StringType;
import com.github.muehmar.gradle.openapi.generator.settings.ClassTypeMapping;
import com.github.muehmar.gradle.openapi.generator.settings.ClassTypeMappings;
import com.github.muehmar.gradle.openapi.generator.settings.TypeMappings;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class DeepTypeConversionTest {
  private static final ClassTypeMapping STRING_MAPPING =
      ClassTypeMappings.STRING_MAPPING_WITH_CONVERSION;
  private static final ClassTypeMapping LIST_MAPPING =
      ClassTypeMappings.LIST_MAPPING_WITH_CONVERSION;

  @Test
  void toApiTypeFunction_when_noApiType_then_identity() {
    assertEquals("Function.identity()", toApiType(listOf(StringType.noFormat())));
  }

  @Test
  void toApiTypeFunction_when_mappedString_then_singleConversion() {
    assertEquals(
        "i -> CustomString.fromString(i)", toApiType(StringType.noFormat(), STRING_MAPPING));
  }

  @Test
  void toApiTypeFunction_when_nestedLists_then_convertedOnEveryLevelWithDistinctVariables() {
    assertEquals(
        "i -> mapList(i, i2 -> mapList(i2, i3 -> CustomString.fromString(i3), "
            + "Function.identity(), Function.identity(), Function.identity()), "
            + "Function.identity(), Function.identity(), Function.identity())",
        toApiType(listOf(listOf(StringType.noFormat())), STRING_MAPPING));
  }

  @Test
  void toApiTypeFunction_when_mappedListOfMappedString_then_listAndItemsConverted() {
    assertEquals(
        "i -> mapList(i, i2 -> CustomString.fromString(i2), Function.identity(), "
            + "l -> CustomList.fromList(l), Function.identity())",
        toApiType(listOf(StringType.noFormat()), STRING_MAPPING, LIST_MAPPING));
  }

  @Test
  void fromApiTypeFunction_when_mappedListOfMappedString_then_listAndItemsConverted() {
    assertEquals(
        "i -> unmapList(i, Function.identity(), l -> CustomList.toList(l), Function.identity(), "
            + "i2 -> CustomString.toString(i2))",
        fromApiType(listOf(StringType.noFormat()), STRING_MAPPING, LIST_MAPPING));
  }

  private static String toApiType(Type itemType, ClassTypeMapping... mappings) {
    return DeepTypeConversion.toApiTypeFunction(wrap(itemType, mappings)).asString().trim();
  }

  private static String fromApiType(Type itemType, ClassTypeMapping... mappings) {
    return DeepTypeConversion.fromApiTypeFunction(
            wrap(itemType, mappings), UnaryOperator.identity())
        .asString()
        .trim();
  }

  private static JavaType wrap(Type type, ClassTypeMapping... mappings) {
    return JavaType.wrap(type, TypeMappings.ofClassTypeMappings(mappings));
  }

  private static Type listOf(Type itemType) {
    return ArrayType.ofItemType(itemType, NOT_NULLABLE);
  }
}
