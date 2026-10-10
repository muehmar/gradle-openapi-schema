package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.setter;

import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.MemberAndNames;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import java.util.Optional;

public class FlagAssignments {
  private FlagAssignments() {}

  /**
   * These assignments are meant to be used with the raw property, i.e. not wrapped with either
   * {@link Optional} or the Tristate class.
   */
  public static class Raw {
    public static String requiredNullableFlagAssignment(MemberAndNames mas) {
      return String.format("this.%s = true;", mas.getIsPresentFlagName());
    }

    public static String optionalNotNullableFlagAssignment(MemberAndNames mas) {
      return String.format(
          "this.%s = %s != null;", mas.getIsNotNullFlagName(), mas.getMember().getName());
    }

    public static String optionalNullableFlagAssignment(MemberAndNames mas) {
      return String.format(
          "this.%s = %s == null;", mas.getIsNullFlagName(), mas.getMember().getName());
    }
  }

  /**
   * These assignments are meant to be used with the wrapped property, i.e. wrapped with either
   * {@link Optional} or the Tristate class.
   */
  public static class Wrapped {
    public static String requiredNullableFlagAssignment(MemberAndNames mas) {
      return Raw.requiredNullableFlagAssignment(mas);
    }

    public static String optionalNotNullableFlagAssignment(MemberAndNames mas) {
      return String.format("this.%s = true;", mas.getIsNotNullFlagName());
    }

    public static String optionalNullableFlagAssignment(MemberAndNames mas) {
      return String.format(
          "this.%s = %s.%s;",
          mas.getIsNullFlagName(),
          mas.getMember().getName(),
          mas.getMember().tristateToIsNullFlag());
    }
  }

  /**
   * These assignments are meant to be used after the raw property has been assigned to its field,
   * i.e. they read the field instead of a variable named after the property, which may be shadowed
   * by a parameter of the method.
   */
  public static class Field {
    public static String optionalNotNullableFlagAssignment(MemberAndNames mas) {
      return String.format(
          "this.%s = this.%s != null;", mas.getIsNotNullFlagName(), mas.getMember().getName());
    }

    public static String optionalNullableFlagAssignment(MemberAndNames mas) {
      return String.format(
          "this.%s = this.%s == null;", mas.getIsNullFlagName(), mas.getMember().getName());
    }
  }

  /** The flag assignment after the raw property has been assigned to its field. */
  public static Optional<String> forAssignedField(MemberAndNames mas) {
    final JavaPojoMember member = mas.getMember();
    if (member.isRequiredAndNullable()) {
      return Optional.of(Raw.requiredNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNotNullable()) {
      return Optional.of(Field.optionalNotNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNullable()) {
      return Optional.of(Field.optionalNullableFlagAssignment(mas));
    }
    return Optional.empty();
  }

  public static Optional<String> forStandardMemberSetter(MemberAndNames mas) {
    final JavaPojoMember member = mas.getMember();
    if (member.isRequiredAndNullable()) {
      return Optional.of(Raw.requiredNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNotNullable()) {
      return Optional.of(Raw.optionalNotNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNullable()) {
      return Optional.of(Raw.optionalNullableFlagAssignment(mas));
    }
    return Optional.empty();
  }

  public static Generator<MemberAndNames, PojoSettings> forStandardMemberSetter() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .appendOptional((v, s, w) -> w.println(v), FlagAssignments::forStandardMemberSetter);
  }

  public static Optional<String> forWrappedMemberSetter(MemberAndNames mas) {
    final JavaPojoMember member = mas.getMember();
    if (member.isRequiredAndNullable()) {
      return Optional.of(Wrapped.requiredNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNotNullable()) {
      return Optional.of(Wrapped.optionalNotNullableFlagAssignment(mas));
    } else if (member.isOptionalAndNullable()) {
      return Optional.of(Wrapped.optionalNullableFlagAssignment(mas));
    }
    return Optional.empty();
  }

  public static Generator<MemberAndNames, PojoSettings> forWrappedMemberSetter() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .appendOptional((v, s, w) -> w.println(v), FlagAssignments::forWrappedMemberSetter);
  }
}
