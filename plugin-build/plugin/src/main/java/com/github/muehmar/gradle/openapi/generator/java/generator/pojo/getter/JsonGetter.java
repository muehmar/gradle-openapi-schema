package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter;

import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.RefsGenerator.ref;
import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.Filters.isJacksonXml;
import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.jackson.JacksonAnnotationGenerator.*;
import static io.github.muehmar.codegenerator.java.JavaModifier.PRIVATE;

import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.MemberAndNames;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.RefsGenerator;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.Filters;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.ref.OpenApiUtilRefs;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.java.JavaGenerators;

public class JsonGetter {
  private JsonGetter() {}

  public static Generator<MemberAndNames, PojoSettings> jsonGetterGenerator() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append(jsonProperty(), MemberAndNames::getMember)
        .append(jsonFormat(), MemberAndNames::getMember)
        .append(jsonIncludeNonNull(), MemberAndNames::getMember)
        .append(jacksonXmlProperty(), MemberAndNames::getMember)
        .append(jacksonXmlElementWrapper(), MemberAndNames::getMember)
        .append(getterMethod())
        .filter(Filters.<MemberAndNames>isJacksonJson().or(isJacksonXml()));
  }

  private static Generator<MemberAndNames, PojoSettings> getterMethod() {
    return JavaGenerators.<MemberAndNames, PojoSettings>methodGen()
        .modifiers(PRIVATE)
        .noGenericTypes()
        .returnType(m -> methodReturnType(m.getMember()))
        .methodName(MemberAndNames::getJsonGetterName)
        .noArguments()
        .doesNotThrow()
        .content(methodContent())
        .build()
        .append(RefsGenerator.fieldRefs(), MemberAndNames::getMember);
  }

  private static String methodReturnType(JavaPojoMember member) {
    return member.isNullable()
        ? "Object"
        : member.getJavaType().getParameterizedClassName().asString();
  }

  private static Generator<MemberAndNames, PojoSettings> methodContent() {
    return notNullableMethodContent()
        .append(requiredNullableMethodContent())
        .append(optionalNullableMethodContent());
  }

  private static Generator<MemberAndNames, PojoSettings> notNullableMethodContent() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append((mas, s, w) -> w.println("return %s;", mas.getMember().getName()))
        .filter(mas -> mas.getMember().isNotNullable());
  }

  private static Generator<MemberAndNames, PojoSettings> requiredNullableMethodContent() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append(
            (mas, s, w) ->
                w.println(
                    "return %s ? new JacksonNullContainer<>(%s) : null;",
                    mas.getIsPresentFlagName(), mas.getMember().getName()))
        .append(ref(OpenApiUtilRefs.JACKSON_NULL_CONTAINER))
        .filter(mas -> mas.getMember().isRequiredAndNullable());
  }

  private static Generator<MemberAndNames, PojoSettings> optionalNullableMethodContent() {
    return Generator.<MemberAndNames, PojoSettings>emptyGen()
        .append(
            (mas, s, w) ->
                w.println(
                    "return %s ? new JacksonNullContainer<>(%s) : %s;",
                    mas.getIsNullFlagName(), mas.getMember().getName(), mas.getMember().getName()))
        .append(ref(OpenApiUtilRefs.JACKSON_NULL_CONTAINER))
        .filter(mas -> mas.getMember().isOptionalAndNullable());
  }
}
