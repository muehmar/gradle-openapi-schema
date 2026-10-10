package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.containertype;

import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.listmapping.ListMemberMappingWriter.fullAutoListMemberMappingWriter;
import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.mapmapping.MapMemberMappingWriter.fullAutoMapMemberMappingWriter;

import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import io.github.muehmar.codegenerator.writer.Writer;

class ContainerRendering {
  private ContainerRendering() {}

  static String returnType(JavaPojoMember member) {
    return member
        .getJavaType()
        .getWriteableParameterizedClassName()
        .asStringWrappingNullableValueType();
  }

  static Writer returnMappedContainer(JavaPojoMember member, FieldNames fieldNames) {
    return member.getJavaType().isArrayType()
        ? fullAutoListMemberMappingWriter(member, fieldNames, "return ")
        : fullAutoMapMemberMappingWriter(member, fieldNames, "return ");
  }
}
