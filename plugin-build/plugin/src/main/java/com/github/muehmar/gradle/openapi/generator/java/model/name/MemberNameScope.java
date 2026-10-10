package com.github.muehmar.gradle.openapi.generator.java.model.name;

import ch.bluecare.commons.data.PList;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * The names already taken within a single generated class, used to rename a name which would
 * collide with them. The names of a dto are resolved with it by {@link FieldNames} and {@code
 * PojoNames}, see {@code doc/115_name_collisions.md}.
 *
 * <p>A scope holds one kind of name at a time - methods or fields - as a method and a field of the
 * same name do not collide in Java.
 */
@EqualsAndHashCode
@ToString
public class MemberNameScope {
  private final PList<String> takenNames;

  private MemberNameScope(PList<String> takenNames) {
    this.takenNames = takenNames;
  }

  public static MemberNameScope ofTakenNames(PList<JavaName> names) {
    return new MemberNameScope(names.map(JavaName::asString));
  }

  /** The same scope with the given names additionally taken. */
  public MemberNameScope add(PList<JavaName> names) {
    return new MemberNameScope(takenNames.concat(names.map(JavaName::asString)));
  }

  /**
   * {@code plainName}, or the name suffixed with the lowest free counter if it is taken, e.g.
   * {@code getNameJson1()} next to the api getter {@code getNameJson()}. The rule for the anchors.
   */
  public JavaName resolveWithCounter(JavaName plainName) {
    if (isFree(plainName)) {
      return plainName;
    }
    for (int counter = 1; ; counter++) {
      final JavaName candidate = plainName.append(String.valueOf(counter));
      if (isFree(candidate)) {
        return candidate;
      }
    }
  }

  /**
   * {@code plainName}, or the name suffixed with an underscore and then the lowest free counter if
   * it is taken, e.g. {@code isNamePresent_} next to the property {@code isNamePresent}. The rule
   * for the private fields and the framework methods, e.g. {@code getPropertyCount_()}.
   */
  public JavaName resolveWithUnderscore(JavaName plainName) {
    if (isFree(plainName)) {
      return plainName;
    }
    final JavaName underscored = plainName.append("_");
    if (isFree(underscored)) {
      return underscored;
    }
    for (int counter = 1; ; counter++) {
      final JavaName candidate = underscored.append(String.valueOf(counter));
      if (isFree(candidate)) {
        return candidate;
      }
    }
  }

  private boolean isFree(JavaName name) {
    return not(takenNames.exists(taken -> taken.equals(name.asString())));
  }

  private static boolean not(boolean value) {
    return !value;
  }
}
