package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;
import static io.github.muehmar.codegenerator.Generator.constant;
import static io.github.muehmar.codegenerator.Generator.newLine;
import static io.github.muehmar.codegenerator.java.JavaModifier.PRIVATE;
import static io.github.muehmar.codegenerator.writer.Writer.javaWriter;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.MemberAndNames;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.setter.FlagAssignments;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.definition.AccessorProfile;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.apitype.ConversionGenerationMode;
import com.github.muehmar.gradle.openapi.generator.java.generator.shared.apitype.ToApiTypeConversionRenderer;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaDiscriminator;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import io.github.muehmar.codegenerator.java.MethodGen.Argument;
import io.github.muehmar.codegenerator.java.MethodGenBuilder;
import io.github.muehmar.codegenerator.writer.Writer;
import java.util.Optional;
import lombok.Value;

public class DtoSetterGenerator {
  private DtoSetterGenerator() {}

  public static Generator<JavaObjectPojo, PojoSettings> dtoSetterGenerator() {
    return Generator.<JavaObjectPojo, PojoSettings>emptyGen()
        .appendList(dtoSetters(), ParentPojoAndComposedPojos::fromParentPojo, newLine());
  }

  private static Generator<ParentPojoAndComposedPojos, PojoSettings> dtoSetters() {
    return Generator.<ParentPojoAndComposedPojos, PojoSettings>emptyGen()
        .appendList(singleDtoSetter(), ParentPojoAndComposedPojos::getComposedPojos, newLine());
  }

  private static Generator<ParentPojoAndComposedPojo, PojoSettings> singleDtoSetter() {
    return MethodGenBuilder.<ParentPojoAndComposedPojo, PojoSettings>create()
        .modifiers(PRIVATE)
        .noGenericTypes()
        .returnType("Builder")
        .methodName(
            (pojo, settings) ->
                pojo.prefixedClassNameForMethod(settings.getBuilderMethodPrefix()).asString())
        .singleArgument(
            pojo -> new Argument(pojo.getComposedPojo().getClassName().asString(), "dto"))
        .doesNotThrow()
        .content(dtoSetterContent())
        .build();
  }

  private static Generator<ParentPojoAndComposedPojo, PojoSettings> dtoSetterContent() {
    final Generator<PojosAndMember, PojoSettings> singleMemberSetter =
        setSingleNonDiscriminatorAndNonNullableContainerValueMember()
            .append(setSingleNullableContainerValueMember())
            .append(assignSingleCrossDtoMember())
            .append(setSingleDiscriminatorMember());
    return Generator.<ParentPojoAndComposedPojo, PojoSettings>emptyGen()
        .appendList(singleMemberSetter, ParentPojoAndComposedPojo::getMembers)
        .append(setNullableAdditionalProperties())
        .append(setNotNullableAdditionalProperties())
        .append(constant("return this;"));
  }

  private static Generator<PojosAndMember, PojoSettings>
      setSingleNonDiscriminatorAndNonNullableContainerValueMember() {
    return Generator.<PojosAndMember, PojoSettings>emptyGen()
        .append(
            (member, s, w) ->
                w.println(
                    "%s(dto.%s());",
                    member.prefixedMethodName(s.getBuilderMethodPrefix()),
                    member.getGetterNameWithSuffix(s)))
        .filter(PojosAndMember::isNotDiscriminatorAndNotNullableContainerValueMember)
        .filter(PojosAndMember::isReadThroughApi);
  }

  private static Generator<PojosAndMember, PojoSettings> setSingleNullableContainerValueMember() {
    return Generator.<PojosAndMember, PojoSettings>emptyGen()
        .append(
            (member, s, w) ->
                w.println(
                    "%s_(dto.%s());",
                    member.prefixedMethodName(s.getBuilderMethodPrefix()),
                    member.getGetterNameWithSuffix(s)))
        .filter(PojosAndMember::isNullableContainerValueType)
        .filter(PojosAndMember::isReadThroughApi);
  }

  /**
   * Assigns a property read across classes straight to the fields of the builder. The cross-dto
   * accessors return the internal representation, which is what the fields of the builder hold, so
   * no api conversion runs on either side: the api setters of the builder take the api type, and a
   * round trip through a user-defined conversion is not guaranteed to be lossless. A property
   * carrying a presence flag is assigned only if set, i.e. present or explicitly {@code null}.
   */
  private static Generator<PojosAndMember, PojoSettings> assignSingleCrossDtoMember() {
    final Generator<PojosAndMember, PojoSettings> assignments =
        (member, s, w) ->
            member.crossDtoAssignments(s).foldLeft(w, (writer, line) -> writer.println(line));
    final Generator<PojosAndMember, PojoSettings> conditionalAssignments =
        Generator.<PojosAndMember, PojoSettings>emptyGen()
            .append(
                (member, s, w) -> w.println("if (dto.%s()) {", member.crossDtoFlagAccessorName()))
            .append(assignments, 1)
            .append(constant("}"));
    return Generator.<PojosAndMember, PojoSettings>emptyGen()
        .append(assignments.filter(member -> not(member.hasCrossDtoFlagAccessor())))
        .append(conditionalAssignments.filter(PojosAndMember::hasCrossDtoFlagAccessor))
        .filter(PojosAndMember::isReadAcrossClasses)
        .filter(member -> not(member.isDiscriminatorMember()));
  }

  private static Generator<PojosAndMember, PojoSettings> setSingleDiscriminatorMember() {
    return Generator.<PojosAndMember, PojoSettings>emptyGen()
        .append(
            (member, s, w) -> {
              final Writer discriminatorValue = member.getDiscriminatorValue();
              return w.println(
                      "%s(%s);",
                      member.prefixedMethodName(s.getBuilderMethodPrefix()),
                      discriminatorValue.asString())
                  .refs(discriminatorValue.getRefs());
            })
        .filter(PojosAndMember::isDiscriminatorMember);
  }

  private static <B> Generator<ParentPojoAndComposedPojo, B> setNotNullableAdditionalProperties() {
    return Generator.<ParentPojoAndComposedPojo, B>constant(
            String.format("dto.%s()", MethodNames.Framework.additionalProperties()))
        .append(
            constant(".forEach(prop -> addAdditionalProperty(prop.getName(), prop.getValue()));"),
            2)
        .filter(ParentPojoAndComposedPojo::hasNotNullableAdditionalProperties)
        .filter(ppcp -> ppcp.getComposedPojo().getAdditionalProperties().isAllowed());
  }

  private static <B> Generator<ParentPojoAndComposedPojo, B> setNullableAdditionalProperties() {
    return Generator.<ParentPojoAndComposedPojo, B>constant(
            String.format("dto.%s()", MethodNames.Framework.additionalProperties()))
        .append(
            constant(
                ".forEach(prop -> addAdditionalProperty(prop.getName(), prop.getValue().orElse(null)));"),
            2)
        .filter(ParentPojoAndComposedPojo::hasNullableAdditionalProperties)
        .filter(ppcp -> ppcp.getComposedPojo().getAdditionalProperties().isAllowed());
  }

  @Value
  private static class ParentPojoAndComposedPojos {
    JavaObjectPojo parentPojo;
    Optional<JavaDiscriminator> discriminator;
    NonEmptyList<JavaObjectPojo> composedPojos;

    private static PList<ParentPojoAndComposedPojos> fromParentPojo(JavaObjectPojo parentPojo) {
      final PList<ParentPojoAndComposedPojos> mappedAllOf =
          PList.fromOptional(
              parentPojo
                  .getAllOfComposition()
                  .map(
                      composition ->
                          new ParentPojoAndComposedPojos(
                              parentPojo, Optional.empty(), composition.getPojos())));
      final PList<ParentPojoAndComposedPojos> mappedOneOfAndAnyOf =
          parentPojo
              .getDiscriminatableCompositions()
              .map(
                  composition ->
                      new ParentPojoAndComposedPojos(
                          parentPojo, composition.getDiscriminator(), composition.getPojos()));
      return mappedAllOf.concat(mappedOneOfAndAnyOf);
    }

    public PList<ParentPojoAndComposedPojo> getComposedPojos() {
      return composedPojos
          .toPList()
          .map(
              composedPojo ->
                  new ParentPojoAndComposedPojo(parentPojo, discriminator, composedPojo));
    }
  }

  @Value
  private static class ParentPojoAndComposedPojo {
    JavaObjectPojo parentPojo;
    Optional<JavaDiscriminator> discriminator;
    JavaObjectPojo composedPojo;

    public JavaName prefixedClassNameForMethod(String prefix) {
      return composedPojo.prefixedClassNameForMethod(prefix);
    }

    private PList<PojosAndMember> getMembers() {
      return composedPojo
          .getAllMembers()
          .map(member -> new PojosAndMember(parentPojo, discriminator, composedPojo, member));
    }

    private boolean hasNullableAdditionalProperties() {
      return composedPojo.getAdditionalProperties().getType().getNullability().isNullable();
    }

    private boolean hasNotNullableAdditionalProperties() {
      return not(hasNullableAdditionalProperties());
    }
  }

  @Value
  private static class PojosAndMember {
    JavaObjectPojo parentPojo;
    Optional<JavaDiscriminator> discriminator;
    JavaObjectPojo composedPojo;
    JavaPojoMember member;

    private JavaName prefixedMethodName(String prefix) {
      return member.prefixedMethodName(prefix);
    }

    public JavaName getGetterNameWithSuffix(PojoSettings settings) {
      return member.getGetterNameWithSuffix(settings);
    }

    /**
     * The expression for the fixed discriminator value of the composed pojo. Returned as {@link
     * Writer} as the conversion of an api-typed member registers the refs of the classes used by
     * the conversion, which are needed for the imports of the generated dto.
     */
    Writer getDiscriminatorValue() {
      final Name schemaName = composedPojo.getSchemaName().getOriginalName();
      return discriminator
          .map(
              d ->
                  d.getValueForSchemaName(
                      schemaName,
                      strValue -> javaWriter().print("\"%s\"", strValue),
                      enumName -> enumDiscriminatorValue(d, schemaName)))
          .orElseGet(Writer::javaWriter);
    }

    private Writer enumDiscriminatorValue(JavaDiscriminator d, Name schemaName) {
      final String stringValue = String.format("\"%s\"", d.getStringValueForSchemaName(schemaName));
      // An enum property always has an api type (the enum itself or a mapped custom type with a
      // conversion), as a mapping without conversion for a discriminator property is rejected when
      // the pojo is created.
      return member
          .getJavaType()
          .getApiType()
          .map(
              apiType ->
                  ToApiTypeConversionRenderer.toApiTypeConversion(
                      apiType, stringValue, ConversionGenerationMode.NO_NULL_CHECK))
          .orElseThrow(
              () ->
                  new OpenApiGeneratorException(
                      String.format(
                          "Unable to determine the discriminator value for the property '%s' of schema '%s'.",
                          member.getName(), schemaName)));
    }

    /**
     * Whether the member dto exposes the property through its public api, i.e. the parent reads it
     * through the api getter and passes it to its api setter.
     */
    private boolean isReadThroughApi() {
      return not(isReadAcrossClasses());
    }

    /** Whether the parent reads the property across classes, see {@link AccessorProfile}. */
    private boolean isReadAcrossClasses() {
      return AccessorProfile.of(member).hasCrossDtoValueAccessor();
    }

    /**
     * Whether the parent reads the presence flag of the member dto. Both this call site and the
     * declaration derive the accessor from the member's type within {@code composedPojo}, hence
     * they always agree.
     */
    private boolean hasCrossDtoFlagAccessor() {
      return AccessorProfile.of(member).hasCrossDtoFlagAccessor();
    }

    private JavaName crossDtoFlagAccessorName() {
      return MethodNames.CrossDto.flagAccessorName(member);
    }

    /**
     * The assignment of the internal value to the field of the builder, followed by the assignment
     * of the companion flag. Both use the names resolved for the parent, and the flag is the one of
     * the parent's member, which may be less restrictive than the member of {@code composedPojo} if
     * several composed dtos declare the property.
     */
    private PList<String> crossDtoAssignments(PojoSettings settings) {
      final MemberAndNames target =
          new MemberAndNames(parentMember(), parentPojo.getNames(settings));
      final String valueAssignment =
          String.format(
              "this.%s = dto.%s();",
              target.getMember().getName(), MethodNames.CrossDto.valueAccessorName(member));
      return PList.single(valueAssignment)
          .concat(PList.fromOptional(FlagAssignments.forAssignedField(target)));
    }

    private JavaPojoMember parentMember() {
      return parentPojo
          .getAllMembers()
          .find(parentMember -> parentMember.getMemberKey().equals(member.getMemberKey()))
          .orElseThrow(
              () ->
                  new OpenApiGeneratorException(
                      String.format(
                          "Unable to find the property '%s' of schema '%s' in the composed schema '%s'.",
                          member.getName(),
                          composedPojo.getSchemaName().getOriginalName(),
                          parentPojo.getSchemaName().getOriginalName())));
    }

    private boolean isNotDiscriminatorAndNotNullableContainerValueMember() {
      return not(isDiscriminatorMember()) && not(isNullableContainerValueType());
    }

    private boolean isNullableContainerValueType() {
      return not(isDiscriminatorMember()) && member.getJavaType().isNullableContainerValueType();
    }

    private boolean isDiscriminatorMember() {
      return discriminator
          .filter(discriminator -> discriminator.getPropertyName().equals(member.getName()))
          .isPresent();
    }
  }
}
