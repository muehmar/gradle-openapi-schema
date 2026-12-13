package com.github.muehmar.gradle.openapi.generator.java.model.pojo;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMemberBuilder;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMemberXml;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodSignature;
import com.github.muehmar.gradle.openapi.generator.java.model.name.QualifiedClassNames;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.model.Necessity;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import lombok.Value;

@Value
public class JavaRequiredAdditionalProperty {
  JavaName name;
  JavaType javaType;

  public static JavaRequiredAdditionalProperty fromNameAndType(Name name, JavaType javaType) {
    return new JavaRequiredAdditionalProperty(JavaName.fromName(name), javaType);
  }

  public String getDescription() {
    return String.format("Additional Property '%s'", name);
  }

  public JavaPojoMember asMember(JavaPojoName pojoName) {
    return JavaPojoMemberBuilder.fullJavaPojoMemberBuilder()
        .pojoName(pojoName)
        .name(name)
        .description(getDescription())
        .javaType(javaType)
        .necessity(Necessity.REQUIRED)
        .type(JavaPojoMember.MemberType.ALL_OF_MEMBER)
        .memberXml(JavaPojoMemberXml.noDefinition())
        .build();
  }

  /** The public getter of the property, part of the api of the dto. */
  public MethodSignature getContractGetter() {
    return MethodSignature.noArguments(name.startUpperCase().prefix("get"));
  }

  /**
   * The plain name of the private validation method checking the presence of a property of a
   * specific type, {@code get<Name>AsObject()}. Renamed on a collision, see {@code PojoNames}.
   */
  public JavaName getAsObjectGetterName() {
    return name.startUpperCase().prefix("get").append("AsObject");
  }

  /**
   * The plain name of the private getter validating the property deep, {@code get<Name><suffix>()}.
   * Renamed on a collision, see {@code PojoNames}.
   */
  public JavaName getDeepValidationGetterName(PojoSettings settings) {
    return name.startUpperCase()
        .prefix("get")
        .append(settings.getValidationMethods().getGetterSuffix());
  }

  /**
   * The setters of the property in the builder, overloaded with one taking an {@code Optional} if
   * the property is nullable.
   */
  public PList<MethodSignature> getContractSetters(PojoSettings settings) {
    final JavaName setterName = name.prefixedMethodName(settings.getBuilderMethodPrefix());
    final MethodSignature setter =
        MethodSignature.singleArgument(setterName, javaType.getApiErasure());
    return isNullable()
        ? PList.of(setter, MethodSignature.singleArgument(setterName, QualifiedClassNames.OPTIONAL))
        : PList.single(setter);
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
