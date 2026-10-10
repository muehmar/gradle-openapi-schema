package com.github.muehmar.gradle.openapi.generator.java.model.name;

import static com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties.additionalPropertiesName;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;

/**
 * The private fields of a dto, which its builder declares alike: the field of each property, the
 * field holding the additional properties and the companion flag field of each property carrying
 * one. See {@code doc/115_name_collisions.md}.
 *
 * <p>The property fields are named after the property and taken first. The field of the additional
 * properties and the companion flag fields are private and only read within the class declaring
 * them, hence they are resolved one after the other, each avoiding the names taken before it: the
 * plain name is kept unless it is taken, otherwise an underscore and then a counter is appended.
 *
 * <p>Part of {@code PojoNames}, but resolved without the settings, as no field name depends on
 * them.
 */
@EqualsAndHashCode
@ToString
public class FieldNames {
  private static final FieldNames EMPTY =
      new FieldNames(additionalPropertiesName(), Collections.emptyMap());

  private final JavaName additionalProperties;
  private final Map<FlagKey, JavaName> flags;

  private FieldNames(JavaName additionalProperties, Map<FlagKey, JavaName> flags) {
    this.additionalProperties = additionalProperties;
    this.flags = flags;
  }

  /** The fields of a class without siblings, i.e. every field keeps its plain name. */
  public static FieldNames empty() {
    return EMPTY;
  }

  /** Resolves the fields of a dto declaring {@code members}, in a fixed order. */
  public static FieldNames ofMembers(PList<JavaPojoMember> members) {
    MemberNameScope scope = MemberNameScope.ofTakenNames(members.map(JavaPojoMember::getName));
    final JavaName additionalProperties = scope.resolveWithUnderscore(additionalPropertiesName());
    scope = scope.add(PList.single(additionalProperties));

    final Map<FlagKey, JavaName> flags = new HashMap<>();
    for (JavaPojoMember member : members) {
      final Optional<FlagKind> flagKind = FlagKind.of(member);
      if (flagKind.isPresent()) {
        final FlagKey key = new FlagKey(member.getName().asString(), flagKind.get());
        if (!flags.containsKey(key)) {
          final JavaName flagName = scope.resolveWithUnderscore(flagKind.get().plainName(member));
          scope = scope.add(PList.single(flagName));
          flags.put(key, flagName);
        }
      }
    }
    return new FieldNames(additionalProperties, Collections.unmodifiableMap(flags));
  }

  public JavaName additionalProperties() {
    return additionalProperties;
  }

  /** The flag field of a required and nullable property. */
  public JavaName isPresentFlag(JavaPojoMember member) {
    return flag(member, FlagKind.IS_PRESENT);
  }

  /** The flag field of an optional and nullable property. */
  public JavaName isNullFlag(JavaPojoMember member) {
    return flag(member, FlagKind.IS_NULL);
  }

  /** The flag field of an optional and not nullable property. */
  public JavaName isNotNullFlag(JavaPojoMember member) {
    return flag(member, FlagKind.IS_NOT_NULL);
  }

  /**
   * Looked up by the name of the property: a caller rendering into this class may hold a member of
   * another pojo, e.g. the member dto of a composition. A flag this class does not declare keeps
   * its plain name.
   */
  private JavaName flag(JavaPojoMember member, FlagKind kind) {
    final JavaName flagName = flags.get(new FlagKey(member.getName().asString(), kind));
    return flagName != null ? flagName : kind.plainName(member);
  }

  private enum FlagKind {
    IS_PRESENT(JavaPojoMember::getIsPresentFlagName),
    IS_NULL(JavaPojoMember::getIsNullFlagName),
    IS_NOT_NULL(JavaPojoMember::getIsNotNullFlagName);

    private final Function<JavaPojoMember, JavaName> plainName;

    FlagKind(Function<JavaPojoMember, JavaName> plainName) {
      this.plainName = plainName;
    }

    private static Optional<FlagKind> of(JavaPojoMember member) {
      if (member.isRequiredAndNullable()) {
        return Optional.of(IS_PRESENT);
      } else if (member.isOptionalAndNullable()) {
        return Optional.of(IS_NULL);
      } else if (member.isOptionalAndNotNullable()) {
        return Optional.of(IS_NOT_NULL);
      } else {
        return Optional.empty();
      }
    }

    private JavaName plainName(JavaPojoMember member) {
      return plainName.apply(member);
    }
  }

  @Value
  private static class FlagKey {
    String memberName;
    FlagKind kind;
  }
}
