package com.github.muehmar.gradle.openapi.generator.java.generator.shared.jackson;

import com.github.muehmar.gradle.openapi.generator.java.ref.JacksonRefs;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;

public class JacksonNullContainerGenerator {
  private JacksonNullContainerGenerator() {}

  public static Generator<Void, PojoSettings> containerClass() {
    return (data, settings, writer) ->
        writer
            .println("package %s;", settings.getUtilPackageName())
            .println()
            .println("import com.fasterxml.jackson.annotation.JsonValue;")
            .println()
            .println("public class JacksonNullContainer<T> {")
            .tab(1)
            .println("private final T value;")
            .println()
            .tab(1)
            .println("public JacksonNullContainer(T value) {")
            .tab(2)
            .println("this.value = value;")
            .tab(1)
            .println("}")
            .println()
            .tab(1)
            .println("@JsonValue")
            .ref(JacksonRefs.JSON_VALUE)
            .tab(1)
            .println("public T getValue() {")
            .tab(2)
            .println("return value;")
            .tab(1)
            .println("}")
            .println("}");
  }
}
