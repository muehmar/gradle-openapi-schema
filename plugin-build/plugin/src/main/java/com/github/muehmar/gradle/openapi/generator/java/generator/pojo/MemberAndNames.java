package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.PojoNames;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import lombok.Value;

/**
 * A member together with the names resolved for the class it is generated into, see {@link
 * PojoNames}.
 */
@Value
public class MemberAndNames {
  JavaPojoMember member;
  PojoNames names;

  /** The members of a pojo, each paired with the names resolved for the pojo. */
  public static PList<MemberAndNames> forPojo(JavaObjectPojo pojo, PojoSettings settings) {
    return forMembers(pojo.getAllMembers(), pojo, settings);
  }

  /** A subset of the members of a pojo, paired with the names resolved for the whole pojo. */
  public static PList<MemberAndNames> forMembers(
      PList<JavaPojoMember> members, JavaObjectPojo pojo, PojoSettings settings) {
    final PojoNames names = pojo.getNames(settings);
    return members.map(member -> new MemberAndNames(member, names));
  }

  /**
   * The single member of a class without companion flag fields, e.g. the value member of an array
   * pojo.
   */
  public static MemberAndNames singleMember(JavaPojoMember member, PojoSettings settings) {
    return new MemberAndNames(member, PojoNames.ofSingleMember(member, settings));
  }

  public FieldNames getFieldNames() {
    return names.getFieldNames();
  }

  public JavaName getJsonGetterName() {
    return names.jsonGetter(member);
  }

  public JavaName getValidationGetterName(PojoSettings settings) {
    return names.validationGetter(member, settings);
  }

  public JavaName getJsonSetterName(PojoSettings settings) {
    return names.jsonSetter(member, settings);
  }

  public JavaName getIsPresentFlagName() {
    return names.getFieldNames().isPresentFlag(member);
  }

  public JavaName getIsNullFlagName() {
    return names.getFieldNames().isNullFlag(member);
  }

  public JavaName getIsNotNullFlagName() {
    return names.getFieldNames().isNotNullFlag(member);
  }
}
