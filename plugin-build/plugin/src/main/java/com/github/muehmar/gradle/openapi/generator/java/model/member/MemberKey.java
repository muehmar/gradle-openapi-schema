package com.github.muehmar.gradle.openapi.generator.java.model.member;

import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;

import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyName;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Key of a member, i.e. if two members have the same key, they represent the same property. They
 * may not necessarily be fully interchangeable, as two members may have different constraints (this
 * also includes necessity and nullability). The two members can be represented by the same
 * technical member but the constraints need to be validated independently.
 */
@EqualsAndHashCode
@ToString
public class MemberKey {
  private final PropertyName propertyName;
  private final JavaType javaType;

  private MemberKey(PropertyName propertyName, JavaType javaType) {
    this.propertyName = propertyName;
    this.javaType = javaType;
  }

  public static MemberKey memberKey(PropertyName propertyName, JavaType javaType) {
    return new MemberKey(propertyName, javaType.withNullability(NOT_NULLABLE));
  }
}
