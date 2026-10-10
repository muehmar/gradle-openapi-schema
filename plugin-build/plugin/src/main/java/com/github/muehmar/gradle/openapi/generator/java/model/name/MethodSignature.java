package com.github.muehmar.gradle.openapi.generator.java.model.name;

import ch.bluecare.commons.data.PList;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * The name of a method together with the erasures of its parameter types. Two methods of the same
 * class clash if and only if their signatures are equal; methods of the same name but different
 * erased parameter types are legal overloads. See {@code doc/115_name_collisions.md}.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MethodSignature {
  JavaName name;

  /** The qualified class names of the erasures, which tell two equally named classes apart. */
  PList<QualifiedClassName> erasedParameterTypes;

  public static MethodSignature noArguments(JavaName name) {
    return new MethodSignature(name, PList.empty());
  }

  public static MethodSignature singleArgument(JavaName name, QualifiedClassName erasedType) {
    return new MethodSignature(name, PList.single(erasedType));
  }

  /** The signature as it would be written in Java, with the simple names of the erasures. */
  public String asString() {
    final String parameters =
        erasedParameterTypes.map(type -> type.getClassName().asString()).mkString(", ");
    return String.format("%s(%s)", name, parameters);
  }

  /** Unique per signature, sortable. */
  public String asKey() {
    return String.format(
        "%s(%s)", name, erasedParameterTypes.map(QualifiedClassName::asString).mkString(","));
  }
}
