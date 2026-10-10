package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder;

import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.RefsGenerator.ref;

import com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.ref.JavaRefs;
import io.github.muehmar.codegenerator.Generator;

class MemberDeclarationGenerator {
  private MemberDeclarationGenerator() {}

  /** The fields of the builder, named like the fields of the dto. */
  public static <B> Generator<JavaObjectPojo, B> memberDeclarationGenerator() {
    return (pojo, settings, writer) ->
        Generator.<JavaObjectPojo, B>emptyGen()
            .appendList(memberDeclaration(pojo.getFieldNames()), JavaObjectPojo::getAllMembers)
            .append(additionalPropertiesDeclaration(), JavaObjectPojo::getAdditionalProperties)
            .generate(pojo, settings, writer);
  }

  private static <B> Generator<JavaPojoMember, B> memberDeclaration(FieldNames fieldNames) {
    return MemberDeclarationGenerator.<B>normalMemberDeclaration()
        .append(memberIsPresentFlagDeclaration(fieldNames))
        .append(memberIsNullFlagDeclaration(fieldNames))
        .append(memberIsNotNullFlagDeclaration(fieldNames));
  }

  private static <B> Generator<JavaPojoMember, B> normalMemberDeclaration() {
    return ((member, settings, writer) ->
        writer.println(
            "private %s %s;", member.getJavaType().getParameterizedClassName(), member.getName()));
  }

  private static <B> Generator<JavaPojoMember, B> memberIsPresentFlagDeclaration(
      FieldNames fieldNames) {
    final Generator<JavaPojoMember, B> generator =
        (member, settings, writer) ->
            writer.println("private boolean %s = false;", fieldNames.isPresentFlag(member));
    return generator.filter(JavaPojoMember::isRequiredAndNullable);
  }

  private static <B> Generator<JavaPojoMember, B> memberIsNullFlagDeclaration(
      FieldNames fieldNames) {
    final Generator<JavaPojoMember, B> generator =
        (member, settings, writer) ->
            writer.println("private boolean %s = false;", fieldNames.isNullFlag(member));
    return generator.filter(JavaPojoMember::isOptionalAndNullable);
  }

  private static <B> Generator<JavaPojoMember, B> memberIsNotNullFlagDeclaration(
      FieldNames fieldNames) {
    final Generator<JavaPojoMember, B> generator =
        (member, settings, writer) ->
            writer.println("private boolean %s = true;", fieldNames.isNotNullFlag(member));
    return generator.filter(JavaPojoMember::isOptionalAndNotNullable);
  }

  private static <B> Generator<JavaAdditionalProperties, B> additionalPropertiesDeclaration() {
    return Generator.<JavaAdditionalProperties, B>emptyGen()
        .append(
            (props, settings, writer) ->
                writer.println(
                    "private Map<String, Object> %s = new HashMap<>();", props.getFieldName()))
        .append(ref(JavaRefs.JAVA_UTIL_MAP))
        .append(ref(JavaRefs.JAVA_UTIL_HASH_MAP));
  }
}
