package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.setter.generator;

import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.Filters.isJacksonXml;
import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.jackson.JacksonAnnotationGenerator.*;
import static io.github.muehmar.codegenerator.Generator.constant;
import static io.github.muehmar.codegenerator.java.JavaModifier.PRIVATE;

import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.MemberAndNames;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.RefsGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.setter.FlagAssignments;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.Filters;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.java.JavaGenerators;
import io.github.muehmar.codegenerator.java.MethodGen;

public class JsonSetter {
  private JsonSetter() {}

  public static Generator<MemberAndNames, PojoSettings> jsonSetterGenerator() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append(jsonProperty(), MemberAndNames::getMember)
        .append(jsonDeserializeForMember(), MemberAndNames::getMember)
        .append(jacksonXmlProperty(), MemberAndNames::getMember)
        .append(jacksonXmlElementWrapper(), MemberAndNames::getMember)
        .append(setterMethod())
        .filter(Filters.<MemberAndNames>isJacksonJson().or(isJacksonXml()));
  }

  private static Generator<MemberAndNames, PojoSettings> setterMethod() {
    return JavaGenerators.<MemberAndNames, PojoSettings>methodGen()
        .modifiers(PRIVATE)
        .noGenericTypes()
        .returnType("Builder")
        .methodName((m, s) -> m.getJsonSetterName(s))
        .singleArgument(
            m ->
                new MethodGen.Argument(
                    m.getMember().getJavaType().getParameterizedClassName().asString(),
                    m.getMember().getName().asString()))
        .doesNotThrow()
        .content(methodContent())
        .build()
        .append(RefsGenerator.fieldRefs(), MemberAndNames::getMember);
  }

  private static Generator<MemberAndNames, PojoSettings> methodContent() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append(
            (mas, s, w) ->
                w.println("this.%s = %s;", mas.getMember().getName(), mas.getMember().getName()))
        .append(FlagAssignments.forStandardMemberSetter())
        .append(constant("return this;"));
  }
}
