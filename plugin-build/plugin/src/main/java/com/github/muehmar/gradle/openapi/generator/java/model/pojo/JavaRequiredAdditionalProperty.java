package com.github.muehmar.gradle.openapi.generator.java.model.pojo;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;

import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMemberBuilder;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMemberXml;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyName;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.model.Necessity;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import java.util.Optional;
import lombok.Value;

@Value
public class JavaRequiredAdditionalProperty {
  PropertyName propertyName;
  JavaType javaType;

  public static JavaRequiredAdditionalProperty fromNameAndType(Name name, JavaType javaType) {
    return new JavaRequiredAdditionalProperty(PropertyName.fromName(name), javaType);
  }

  /** The name every identifier of this property in the generated code derives from. */
  public JavaName getName() {
    return propertyName.asJavaName();
  }

  public String getDescription() {
    return String.format("Additional Property '%s'", propertyName);
  }

  public JavaPojoMember asMember(JavaPojoName pojoName) {
    return JavaPojoMemberBuilder.fullJavaPojoMemberBuilder()
        .pojoName(pojoName)
        .propertyName(propertyName)
        .description(getDescription())
        .javaType(javaType)
        .necessity(Necessity.REQUIRED)
        .type(JavaPojoMember.MemberType.ALL_OF_MEMBER)
        .memberXml(JavaPojoMemberXml.noDefinition())
        .mappedJavaName(Optional.empty())
        .build();
  }

  public boolean hasApiType() {
    return javaType.getApiType().isPresent();
  }

  public boolean hasNoApiType() {
    return not(hasApiType());
  }

  public boolean isAnyType() {
    return javaType.isAnyType();
  }

  public boolean isNotAnyType() {
    return not(isAnyType());
  }

  public boolean isNullable() {
    return javaType.getNullability().isNullable();
  }

  public boolean isNotNullable() {
    return not(isNullable());
  }
}
