package com.github.muehmar.gradle.openapi.generator.java.generator.pojo;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.FlagValidationGetter;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.additionalproperties.FrameworkAdditionalPropertiesGetter;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.definition.AccessorProfile;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.member.TechnicalPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodNames;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaRequiredAdditionalProperty;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import lombok.Value;

/**
 * Detects the getters and fields a dto would declare twice. The names generated for a property are
 * derived from the property alone, so two properties - or a property and a method the plugin
 * generates for every dto - may end up with the same getter or field, and the dto would not
 * compile. Instead, the generation fails with a message naming the colliding properties and showing
 * how to map one of them to a different Java name with a {@code propertyNameMapping}. See {@code
 * doc/115_name_collisions.md}.
 *
 * <p>The check is deliberately simple: it compares the names of the getters without arguments and
 * of the fields, which covers the realistic collisions. Only declarations which are certainly
 * generated are considered, so that the check never rejects a dto which would compile. A collision
 * the check does not know about, e.g. one of two builder methods, is left to the compiler.
 */
public class NameCollisions {
  private NameCollisions() {}

  /** @throws OpenApiGeneratorException if {@code pojo} would declare a getter or a field twice */
  public static void assertNoCollision(JavaObjectPojo pojo, PojoSettings settings) {
    assertNoCollision(pojo, "method", getters(pojo, settings), "()");
    assertNoCollision(pojo, "field", fields(pojo), "");
  }

  /**
   * The properties of the dto. A property declared by several members of a composition is a single
   * property of the dto and generates its getters and fields once.
   */
  private static PList<JavaPojoMember> members(JavaObjectPojo pojo) {
    return pojo.getAllMembers().distinct(JavaPojoMember::getPropertyName);
  }

  private static PList<Declaration> getters(JavaObjectPojo pojo, PojoSettings settings) {
    final PList<Declaration> memberGetters =
        members(pojo)
            .flatMap(
                member ->
                    memberGetters(member, settings)
                        .map(name -> Declaration.ofMember(name, member)));
    final PList<Declaration> requiredAdditionalPropertyGetters =
        pojo.getRequiredAdditionalProperties()
            .flatMap(
                property ->
                    PList.of(
                            property.getName().prefixedMethodName("get"),
                            MethodNames.RequiredAdditionalProperty.internalValueGetterName(
                                property))
                        .map(name -> Declaration.ofRequiredAdditionalProperty(name, property)));
    return memberGetters
        .concat(requiredAdditionalPropertyGetters)
        .concat(compositionGetters(pojo))
        .concat(frameworkGetters(pojo));
  }

  /**
   * The api getter, the json getter if a json or xml library is used, and, if the property carries
   * its own constraints and validation is enabled, its validation getter and the
   * {@code @AssertTrue} method of its presence flag, otherwise the package-private getter of its
   * presence flag. Mirrors the getters chosen by {@code GetterGroupsDefinition}. An empty
   * validation getter suffix lets the validation getter take the name of the api getter, which is
   * left to the compiler.
   */
  private static PList<JavaName> memberGetters(JavaPojoMember member, PojoSettings settings) {
    final AccessorProfile profile = AccessorProfile.of(member);
    final PList<JavaName> jsonGetter =
        settings.isJacksonJson()
            ? PList.single(member.getGetterName().append("Json"))
            : PList.empty();
    final boolean validated = settings.isEnableValidation() && profile.hasOwnConstraints();
    final boolean hasValidationGetterSuffix =
        !settings.getValidationMethods().getGetterSuffix().isEmpty();
    final PList<JavaName> validationGetter =
        validated && hasValidationGetterSuffix
            ? PList.single(member.getValidationGetterName(settings))
            : PList.empty();
    final PList<JavaName> flagGetter;
    if (validated && profile.hasPresenceFlag()) {
      flagGetter = PList.single(FlagValidationGetter.flagName(member));
    } else if (profile.hasReadableFlagAccessor()) {
      flagGetter = PList.single(member.getFlagGetterName());
    } else {
      flagGetter = PList.empty();
    }
    return PList.single(member.getGetterNameWithSuffix(settings))
        .concat(jsonGetter)
        .concat(validationGetter)
        .concat(flagGetter);
  }

  /** The getters {@code get<Dto>()} of the members of the compositions. */
  private static PList<Declaration> compositionGetters(JavaObjectPojo pojo) {
    final PList<Declaration> allOfGetters =
        PList.fromOptional(pojo.getAllOfComposition())
            .flatMap(composition -> composition.getPojos().toPList())
            .map(
                allOfPojo ->
                    Declaration.ofDto(
                        allOfPojo.getClassName().prefix("get"),
                        String.format(
                            "the getter of the allOf member %s", allOfPojo.getClassName())));
    final PList<Declaration> oneOfAndAnyOfGetters =
        pojo.getDiscriminatableCompositions()
            .flatMap(
                composition ->
                    composition
                        .getPojos()
                        .toPList()
                        .map(
                            memberPojo ->
                                Declaration.ofDto(
                                    memberPojo.getClassName().prefix("get"),
                                    String.format(
                                        "the getter of the %s member %s",
                                        composition.getType().getName().startLowerCase(),
                                        memberPojo.getClassName()))));
    return allOfGetters.concat(oneOfAndAnyOfGetters);
  }

  /** The getters every dto carries which a property can collide with. */
  private static PList<Declaration> frameworkGetters(JavaObjectPojo pojo) {
    final Declaration propertyCount =
        Declaration.ofDto(
            MethodNames.getPropertyCountMethodName(),
            "the method returning the number of properties");
    final PList<Declaration> additionalPropertiesGetters =
        pojo.getAdditionalProperties().isAllowed()
            ? PList.of(
                Declaration.ofDto(
                    JavaName.fromString("getAdditionalProperties"),
                    "the getter of the additional properties"),
                Declaration.ofDto(
                    JavaName.fromString(FrameworkAdditionalPropertiesGetter.METHOD_NAME),
                    "the private getter of the additional properties"))
            : PList.empty();
    return additionalPropertiesGetters.cons(propertyCount);
  }

  /** The fields of the properties, their presence flags and the additional properties. */
  private static PList<Declaration> fields(JavaObjectPojo pojo) {
    final PList<Declaration> memberFields =
        members(pojo)
            .flatMap(
                member ->
                    member
                        .getTechnicalMembers()
                        .map(TechnicalPojoMember::getName)
                        .map(name -> Declaration.ofMember(name, member)));
    return memberFields.add(
        Declaration.ofDto(
            pojo.getAdditionalProperties().asTechnicalPojoMember().getName(),
            "the field holding the additional properties"));
  }

  /**
   * Sorted by the name, so that a schema with more than one collision always reports the same one,
   * and the colliding declarations in the order they were collected.
   */
  private static void assertNoCollision(
      JavaObjectPojo pojo, String kind, PList<Declaration> declarations, String parentheses) {
    final Map<String, List<Declaration>> byName = new TreeMap<>();
    declarations.forEach(
        declaration ->
            byName
                .computeIfAbsent(declaration.getName().asString(), name -> new ArrayList<>())
                .add(declaration));
    byName.values().stream()
        .filter(colliding -> colliding.size() > 1)
        .findFirst()
        .map(PList::fromIter)
        .ifPresent(
            colliding -> {
              throw new OpenApiGeneratorException(
                  String.format(
                      "Cannot create DTO %s: The %s '%s%s' is generated for each of %s.%s",
                      pojo.getClassName(),
                      kind,
                      colliding.head().getName(),
                      parentheses,
                      colliding.map(Declaration::getOwnerDescription).mkString(", "),
                      advice(colliding)));
            });
  }

  /**
   * Shows how to map the last colliding property, as it is most likely the oddly named one. A
   * collision without a mappable property can only be resolved in the specification.
   */
  private static String advice(PList<Declaration> colliding) {
    return colliding
        .reverse()
        .flatMapOptional(Declaration::getMember)
        .headOption()
        .map(
            member ->
                String.format(
                    " Rename one of the properties in the specification or map one of them to a "
                        + "different Java name with a propertyNameMapping, e.g.:%n%n"
                        + "propertyNameMapping {%n"
                        + "    dtoName = \"%s\"%n"
                        + "    propertyName = \"%s\"%n"
                        + "    javaName = \"<a different name>\"%n"
                        + "}",
                    member.getPojoName(), member.getPropertyName()))
        .orElse(" Rename one of them in the specification.");
  }

  @Value
  private static class Declaration {
    JavaName name;
    String ownerDescription;
    Optional<JavaPojoMember> member;

    private static Declaration ofMember(JavaName name, JavaPojoMember member) {
      return new Declaration(
          name, String.format("the property '%s'", member.getPropertyName()), Optional.of(member));
    }

    private static Declaration ofRequiredAdditionalProperty(
        JavaName name, JavaRequiredAdditionalProperty property) {
      return new Declaration(
          name,
          String.format("the required additional property '%s'", property.getPropertyName()),
          Optional.empty());
    }

    private static Declaration ofDto(JavaName name, String description) {
      return new Declaration(name, description, Optional.empty());
    }
  }
}
