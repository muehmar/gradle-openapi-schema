package com.github.muehmar.gradle.openapi.generator.java.generator.shared.apitype;

import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.apitype.ConversionGenerationMode.NO_NULL_CHECK;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.listmapping.MapListMethod;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.listmapping.UnmapListMethod;
import com.github.muehmar.gradle.openapi.generator.java.model.name.LocalVariableName;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaArrayType;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.java.model.type.api.ApiType;
import com.github.muehmar.gradle.openapi.generator.java.ref.JavaRefs;
import io.github.muehmar.codegenerator.writer.Writer;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

/**
 * Renders the function which converts the items of a list between the internal type and the api
 * type. Items which are lists themselves are converted on every level of the nesting, as possibly
 * only the items of the innermost list have an api type, e.g. for a list of lists of enums.
 */
public class DeepTypeConversion {
  private static final String FUNCTION_IDENTITY = "Function.identity()";

  private final BiFunction<ApiType, String, Writer> conversion;
  private final BiFunction<Writer, Writer, PList<Writer>> listMethodFunctions;
  private final String listMethodName;
  private final UnaryOperator<LocalVariableName> escapeVariableName;

  private DeepTypeConversion(
      BiFunction<ApiType, String, Writer> conversion,
      BiFunction<Writer, Writer, PList<Writer>> listMethodFunctions,
      String listMethodName,
      UnaryOperator<LocalVariableName> escapeVariableName) {
    this.conversion = conversion;
    this.listMethodFunctions = listMethodFunctions;
    this.listMethodName = listMethodName;
    this.escapeVariableName = escapeVariableName;
  }

  /** Function from the internal type to the api type. */
  public static Writer toApiTypeFunction(JavaType itemType) {
    return new DeepTypeConversion(
            (apiType, variable) ->
                ToApiTypeConversionRenderer.toApiTypeConversion(apiType, variable, NO_NULL_CHECK),
            (mapItem, mapList) -> PList.of(mapItem, identity(), mapList, identity()),
            MapListMethod.METHOD_NAME,
            UnaryOperator.identity())
        .function(itemType, 1);
  }

  /**
   * Function from the api type to the internal type.
   *
   * @param escapeVariableName Escapes the names of the lambda parameters which are in conflict with
   *     other local variables or method arguments.
   */
  public static Writer fromApiTypeFunction(
      JavaType itemType, UnaryOperator<LocalVariableName> escapeVariableName) {
    return new DeepTypeConversion(
            (apiType, variable) ->
                FromApiTypeConversionRenderer.fromApiTypeConversion(
                    apiType, variable, NO_NULL_CHECK),
            (unmapItem, unmapList) -> PList.of(identity(), unmapList, identity(), unmapItem),
            UnmapListMethod.METHOD_NAME,
            escapeVariableName)
        .function(itemType, 1);
  }

  private Writer function(JavaType type, int level) {
    final String variable = variableName("i", level);
    return type.onArrayType()
        .filter(arrayType -> arrayType.getItemType().hasApiTypeDeep())
        .map(arrayType -> lambda(variable, listConversion(arrayType, variable, level)))
        .orElseGet(() -> typeConversionFunction(type, variable));
  }

  private Writer listConversion(JavaArrayType arrayType, String variable, int level) {
    final Writer convertItem = function(arrayType.getItemType(), level + 1);
    final Writer convertList = typeConversionFunction(arrayType, variableName("l", level));
    final PList<Writer> functions = listMethodFunctions.apply(convertItem, convertList);
    return javaWriter()
        .print(
            "%s(%s, %s)", listMethodName, variable, functions.map(Writer::asString).mkString(", "))
        .refs(functions.flatMap(Writer::getRefs));
  }

  private Writer typeConversionFunction(JavaType type, String variable) {
    return type.getApiType()
        .map(apiType -> lambda(variable, conversion.apply(apiType, variable)))
        .orElseGet(DeepTypeConversion::identity);
  }

  private String variableName(String name, int level) {
    final String nameForLevel = level == 1 ? name : name + level;
    return escapeVariableName.apply(LocalVariableName.of(nameForLevel)).asString();
  }

  private static Writer lambda(String variable, Writer body) {
    return javaWriter().print("%s -> %s", variable, body.asString()).refs(body.getRefs());
  }

  private static Writer identity() {
    return javaWriter().print(FUNCTION_IDENTITY).ref(JavaRefs.JAVA_UTIL_FUNCTION);
  }
}
