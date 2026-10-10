package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.composition;

import static com.github.muehmar.gradle.openapi.generator.java.generator.pojo.RefsGenerator.ref;
import static com.github.muehmar.gradle.openapi.util.Booleans.not;
import static io.github.muehmar.codegenerator.Generator.constant;
import static io.github.muehmar.codegenerator.Generator.newLine;
import static io.github.muehmar.codegenerator.java.JavaModifier.PRIVATE;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAllOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAnyOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaOneOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.member.TechnicalPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.ref.JavaRefs;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.java.MethodGenBuilder;
import java.util.function.Function;
import lombok.Value;

public class ConversionMethodGenerator {
  private ConversionMethodGenerator() {}

  public static Generator<JavaObjectPojo, PojoSettings> conversionMethodGenerator() {
    return Generator.<JavaObjectPojo, PojoSettings>emptyGen()
        .appendList(asSingleDtoMethod(), ConversionMethodGenerator::getComposedPojos, newLine());
  }

  private static Iterable<ParentAndComposedPojo> getComposedPojos(JavaObjectPojo pojo) {
    return PList.of(pojo.getAllOfComposition().map(JavaAllOfComposition::getPojos))
        .add(pojo.getOneOfComposition().map(JavaOneOfComposition::getPojos))
        .add(pojo.getAnyOfComposition().map(JavaAnyOfComposition::getPojos))
        .flatMapOptional(Function.identity())
        .flatMap(NonEmptyList::toPList)
        .map(composedPojo -> new ParentAndComposedPojo(pojo, composedPojo));
  }

  private static Generator<ParentAndComposedPojo, PojoSettings> asSingleDtoMethod() {
    return MethodGenBuilder.<ParentAndComposedPojo, PojoSettings>create()
        .modifiers(PRIVATE)
        .noGenericTypes()
        .returnType(pc -> pc.getComposedPojo().getClassName().asString())
        .methodName(
            pc -> MethodNames.Composition.asConversionMethodName(pc.getComposedPojo()).asString())
        .noArguments()
        .doesNotThrow()
        .content(asDtoMethodContent())
        .build();
  }

  private static Generator<ParentAndComposedPojo, PojoSettings> asDtoMethodContent() {
    final Generator<JavaName, PojoSettings> memberGen = (name, s, w) -> w.println("%s,", name);
    return Generator.<ParentAndComposedPojo, PojoSettings>emptyGen()
        .append(
            (pc, s, w) ->
                w.println(
                    "Map<String, Object> props = new HashMap<>(%s);",
                    pc.getParentPojo().getAdditionalProperties().getFieldName()))
        .appendList(addPropertyToMap(), ParentAndComposedPojo::getAdditionalPropertiesMembers)
        .append((pc, s, w) -> w.println("return new %s(", pc.getComposedPojo().getClassName()))
        .appendList(
            memberGen.indent(1),
            pojo -> pojo.getComposedPojoAndMembers().flatMap(PojoAndMember::getFieldNames))
        .append(constant("props"), 1)
        .append(w -> w.println(");"))
        .append(ref(JavaRefs.JAVA_UTIL_MAP))
        .append(ref(JavaRefs.JAVA_UTIL_HASH_MAP));
  }

  private static Generator<PojoAndMember, PojoSettings> addPropertyToMap() {
    return Generator.<PojoAndMember, PojoSettings>emptyGen()
        .append(addPropertyToMapCondition())
        .append(
            (pam, s, w) ->
                w.println(
                    "props.put(\"%s\", %s);",
                    pam.getMember().getName().getOriginalName(), pam.getMember().getName()),
            1)
        .append(constant("}"));
  }

  private static Generator<PojoAndMember, PojoSettings> addPropertyToMapCondition() {
    return ConversionMethodGenerator.addPropertyToMapNotNullableCondition()
        .append(addPropertyToMapRequiredNullableCondition())
        .append(addPropertyToMapOptionalNullableCondition());
  }

  private static Generator<PojoAndMember, PojoSettings> addPropertyToMapNotNullableCondition() {
    return Generator.<PojoAndMember, PojoSettings>emptyGen()
        .append((pam, s, w) -> w.println("if (%s != null) {", pam.getMember().getName()))
        .filter(pam -> pam.getMember().isNotNullable());
  }

  private static Generator<PojoAndMember, PojoSettings>
      addPropertyToMapRequiredNullableCondition() {
    return Generator.<PojoAndMember, PojoSettings>emptyGen()
        .append((pam, s, w) -> w.println("if (%s) {", pam.getIsPresentFlagName()))
        .filter(pam -> pam.getMember().isRequiredAndNullable());
  }

  private static Generator<PojoAndMember, PojoSettings>
      addPropertyToMapOptionalNullableCondition() {
    return Generator.<PojoAndMember, PojoSettings>emptyGen()
        .append(
            (pam, s, w) ->
                w.println(
                    "if (%s != null || %s) {", pam.getMember().getName(), pam.getIsNullFlagName()))
        .filter(pam -> pam.getMember().isOptionalAndNullable());
  }

  @Value
  private static class ParentAndComposedPojo {
    JavaObjectPojo parentPojo;
    JavaObjectPojo composedPojo;

    PList<PojoAndMember> getAdditionalPropertiesMembers() {
      return parentPojo
          .getAllMembers()
          .filter(
              m1 ->
                  not(composedPojo.getAllMembers().exists(m2 -> m1.getName().equals(m2.getName()))))
          .map(m -> new PojoAndMember(parentPojo, m));
    }

    /**
     * Paired with the parent, not the composed pojo: the names are rendered inside the parent's
     * conversion method and therefore name the parent's own fields.
     */
    PList<PojoAndMember> getComposedPojoAndMembers() {
      return composedPojo.getAllMembers().map(m -> new PojoAndMember(parentPojo, m));
    }
  }

  @Value
  private static class PojoAndMember {
    JavaObjectPojo pojo;
    JavaPojoMember member;

    private PList<JavaName> getFieldNames() {
      return member.getTechnicalMembers(pojo.getFieldNames()).map(TechnicalPojoMember::getName);
    }

    private JavaName getIsPresentFlagName() {
      return pojo.getFieldNames().isPresentFlag(member);
    }

    private JavaName getIsNullFlagName() {
      return pojo.getFieldNames().isNullFlag(member);
    }
  }
}
