package com.github.muehmar.gradle.openapi.generator.java.model.pojo;

import ch.bluecare.commons.data.NonEmptyList;
import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.exception.OpenApiGeneratorException;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.DiscriminatableJavaComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.composition.JavaAllOfComposition;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MemberNameScope;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodSignature;
import com.github.muehmar.gradle.openapi.generator.java.model.name.QualifiedClassName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.QualifiedClassNames;
import com.github.muehmar.gradle.openapi.generator.settings.JavaModifier;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.warnings.Warning;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Value;

/**
 * The names of a generated dto and its builder which have to avoid each other, resolved once per
 * pojo and in a fixed order, so that the result neither depends on the order the generators run in
 * nor on where a name is looked up. See {@code doc/115_name_collisions.md}.
 *
 * <ol>
 *   <li><b>Contract names</b> - the api getters, the withers, the builder setters, the getters and
 *       setters of the required additional properties, the getters of the allOf, oneOf and anyOf
 *       members and the builder methods setting a composed dto - are referenced from outside the
 *       class and are therefore never renamed. Two contract methods with the same signature let the
 *       resolution fail, equally named ones with different parameter types are legal overloads.
 *   <li><b>Public framework methods</b> - {@code getPropertyCount()} - avoid the contract names. A
 *       rename changes the api of the dto, hence it is reported as a warning.
 *   <li><b>Fields</b>, shared by the dto and its builder, see {@link FieldNames}.
 *   <li><b>Anchors and validation methods</b> avoid all of the above and each other, resolved one
 *       after the other within the class declaring them: in the dto the json getter and then the
 *       validation getter of each property, followed by the {@code @Valid} getter of the additional
 *       properties, the {@code @Valid} getters of the oneOf and anyOf compositions and the
 *       validation methods of the required additional properties; in the builder the json setter of
 *       each property and in the validator the method validating the additional properties. The
 *       validation methods are private unless configured otherwise, in which case a rename changes
 *       the api of the dto and is reported as a warning too.
 * </ol>
 *
 * <p>The plain name is always tried first, so a schema without a collision keeps its names.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PojoNames {
  private static final JavaName ADDITIONAL_PROPERTIES_GETTER =
      JavaName.fromString("getAdditionalProperties_");
  private static final JavaName ADDITIONAL_PROPERTIES_VALIDATOR_NAME =
      JavaName.fromString("AdditionalProperties");
  private static final MethodSignature ADDITIONAL_PROPERTIES_SETTER =
      MethodSignature.singleArgument(
          JavaName.fromString("setAdditionalProperties"), QualifiedClassNames.MAP);

  FieldNames fieldNames;

  /** Public, carries the {@code @Min}/{@code @Max} constraints of min/maxProperties. */
  JavaName propertyCount;

  /** Private, carries {@code @Valid} and {@code @JsonAnyGetter}. */
  JavaName additionalPropertiesGetter;

  /**
   * The name the validator derives the method validating the additional properties from, i.e.
   * {@code is<Name>Valid()}.
   */
  JavaName additionalPropertiesValidatorName;

  @Getter(AccessLevel.NONE)
  Map<String, JavaName> jsonGetters;

  @Getter(AccessLevel.NONE)
  Map<String, JavaName> validationGetters;

  @Getter(AccessLevel.NONE)
  Map<String, JavaName> jsonSetters;

  /** The {@code @Valid} getters {@code getOneOf()} and {@code getAnyOf()}. */
  @Getter(AccessLevel.NONE)
  Map<DiscriminatableJavaComposition.Type, JavaName> compositionGetters;

  /** The {@code @Valid} getters {@code getInvalidOneOf()} and {@code getInvalidAnyOf()}. */
  @Getter(AccessLevel.NONE)
  Map<DiscriminatableJavaComposition.Type, JavaName> invalidCompositionGetters;

  /** The {@code get<Name>AsObject()} validation methods of the required additional properties. */
  @Getter(AccessLevel.NONE)
  Map<String, JavaName> asObjectGetters;

  /** The deep validation getters of the required additional properties. */
  @Getter(AccessLevel.NONE)
  Map<String, JavaName> deepValidationGetters;

  /**
   * The renames which change the api of the dto: of a public framework method, or of a validation
   * method if the validation methods are not private.
   */
  PList<Warning> warnings;

  /**
   * Resolves the names of {@code pojo}.
   *
   * @throws OpenApiGeneratorException if two contract methods have the same signature, as neither
   *     may be renamed
   */
  public static PojoNames resolve(JavaObjectPojo pojo, PojoSettings settings) {
    final PList<JavaPojoMember> members = pojo.getAllMembers();
    final PList<ContractMethod> dtoContracts = dtoContracts(pojo, settings);
    assertNoCollision(pojo, dtoContracts);
    assertNoCollision(pojo, builderContracts(pojo, settings));
    assertNoNormalisedNameCollision(pojo);

    final MemberNameScope frameworkScope =
        MemberNameScope.ofTakenNames(
            dtoContracts
                .map(ContractMethod::getName)
                .concat(fixedValidationGetters(members, settings)));
    final JavaName plainPropertyCount = MethodNames.Framework.propertyCount();
    final JavaName propertyCount = frameworkScope.resolveWithCounter(plainPropertyCount);
    final PList<Warning> warnings =
        propertyCount.equals(plainPropertyCount)
            ? PList.empty()
            : dtoContracts
                .filter(contract -> contract.getName().equals(plainPropertyCount))
                .flatMapOptional(ContractMethod::getPropertyName)
                .map(
                    propertyName ->
                        Warning.nameCollision(
                            pojo.getJavaPojoName(),
                            propertyName,
                            plainPropertyCount,
                            propertyCount));

    final PList<JavaName> validatorTakenNames =
        pojo.getMembers()
            .map(JavaPojoMember::getName)
            .concat(
                pojo.getRequiredAdditionalProperties()
                    .map(JavaRequiredAdditionalProperty::getName));

    return resolveAnchors(
        Optional.of(pojo.getJavaPojoName()),
        pojo.getFieldNames(),
        members,
        pojo.getDiscriminatableCompositions().map(DiscriminatableJavaComposition::getType),
        pojo.getRequiredAdditionalProperties(),
        dtoContracts.map(ContractMethod::getName).add(propertyCount),
        propertyCount,
        validatorTakenNames,
        warnings,
        settings);
  }

  /**
   * Resolves the names of a class declaring a single member without companion flag fields, e.g. the
   * value member of an array pojo.
   */
  public static PojoNames ofSingleMember(JavaPojoMember member, PojoSettings settings) {
    final PList<JavaPojoMember> members = PList.single(member);
    return resolveAnchors(
        Optional.empty(),
        FieldNames.empty(),
        members,
        PList.empty(),
        PList.empty(),
        members.flatMap(m -> m.getContractGetters(settings).map(MethodSignature::getName)),
        MethodNames.Framework.propertyCount(),
        members.map(JavaPojoMember::getName),
        PList.empty(),
        settings);
  }

  private static PojoNames resolveAnchors(
      Optional<JavaPojoName> pojoName,
      FieldNames fieldNames,
      PList<JavaPojoMember> members,
      PList<DiscriminatableJavaComposition.Type> compositionTypes,
      PList<JavaRequiredAdditionalProperty> requiredAdditionalProperties,
      PList<JavaName> takenDtoNames,
      JavaName propertyCount,
      PList<JavaName> validatorTakenNames,
      PList<Warning> warnings,
      PojoSettings settings) {
    MemberNameScope dtoScope =
        MemberNameScope.ofTakenNames(
            takenDtoNames.concat(fixedValidationGetters(members, settings)));
    final Map<String, JavaName> jsonGetters = new HashMap<>();
    final Map<String, JavaName> validationGetters = new HashMap<>();
    for (JavaPojoMember member : members) {
      final JavaName jsonGetter = dtoScope.resolveWithCounter(member.getJsonGetterName());
      dtoScope = dtoScope.add(PList.single(jsonGetter));
      final JavaName validationGetter =
          member.hasFixedValidationGetterName(settings)
              ? member.getValidationGetterName(settings)
              : dtoScope.resolveWithCounter(member.getValidationGetterName(settings));
      dtoScope = dtoScope.add(PList.single(validationGetter));
      jsonGetters.putIfAbsent(member.getName().asString(), jsonGetter);
      validationGetters.putIfAbsent(member.getName().asString(), validationGetter);
    }
    final ValidationMethodResolver validationMethods =
        new ValidationMethodResolver(dtoScope, pojoName, settings);
    for (JavaPojoMember member : members.distinct(m -> m.getName().asString())) {
      if (member.hasFixedValidationGetterName(settings)) {
        continue;
      }
      validationMethods.reportRename(
          member.getValidationGetterName(settings),
          validationGetters.get(member.getName().asString()));
    }
    final JavaName additionalPropertiesGetter =
        validationMethods.resolve(ADDITIONAL_PROPERTIES_GETTER);
    final Map<DiscriminatableJavaComposition.Type, JavaName> compositionGetters = new HashMap<>();
    final Map<DiscriminatableJavaComposition.Type, JavaName> invalidCompositionGetters =
        new HashMap<>();
    for (DiscriminatableJavaComposition.Type type : compositionTypes) {
      compositionGetters.put(
          type, validationMethods.resolve(MethodNames.Composition.getCompositionMethodName(type)));
      invalidCompositionGetters.put(
          type,
          validationMethods.resolve(MethodNames.Composition.getInvalidCompositionMethodName(type)));
    }
    final Map<String, JavaName> asObjectGetters = new HashMap<>();
    final Map<String, JavaName> deepValidationGetters = new HashMap<>();
    for (JavaRequiredAdditionalProperty property : requiredAdditionalProperties) {
      asObjectGetters.putIfAbsent(
          property.getName().asString(),
          validationMethods.resolve(property.getAsObjectGetterName()));
      deepValidationGetters.putIfAbsent(
          property.getName().asString(),
          validationMethods.resolve(property.getDeepValidationGetterName(settings)));
    }

    MemberNameScope builderScope =
        MemberNameScope.ofTakenNames(
            members.flatMap(m -> m.getContractSetters(settings).map(MethodSignature::getName)));
    final Map<String, JavaName> jsonSetters = new HashMap<>();
    for (JavaPojoMember member : members) {
      final JavaName jsonSetter =
          builderScope.resolveWithCounter(member.getJsonSetterName(settings));
      builderScope = builderScope.add(PList.single(jsonSetter));
      jsonSetters.putIfAbsent(member.getName().asString(), jsonSetter);
    }

    // The validator derives the name of a method from a property name - is<Name>Valid() - hence
    // the name validating the additional properties is resolved among the capitalised names.
    final MemberNameScope validatorScope =
        MemberNameScope.ofTakenNames(validatorTakenNames.map(JavaName::startUpperCase));
    final JavaName additionalPropertiesValidatorName =
        validatorScope.resolveWithUnderscore(ADDITIONAL_PROPERTIES_VALIDATOR_NAME).startLowerCase();

    return new PojoNames(
        fieldNames,
        propertyCount,
        additionalPropertiesGetter,
        additionalPropertiesValidatorName,
        jsonGetters,
        validationGetters,
        jsonSetters,
        compositionGetters,
        invalidCompositionGetters,
        asObjectGetters,
        deepValidationGetters,
        warnings.concat(validationMethods.getWarnings()));
  }

  /**
   * Resolves the validation methods of the dto one after the other, each avoiding the names taken
   * before it. A validation method is private unless configured otherwise: then a rename changes
   * the api of the dto and is reported.
   */
  private static class ValidationMethodResolver {
    private MemberNameScope scope;
    private final Optional<JavaPojoName> pojoName;
    private final boolean reportRenames;
    private PList<Warning> warnings = PList.empty();

    private ValidationMethodResolver(
        MemberNameScope scope, Optional<JavaPojoName> pojoName, PojoSettings settings) {
      this.scope = scope;
      this.pojoName = pojoName;
      this.reportRenames = settings.getValidationMethods().getModifier() != JavaModifier.PRIVATE;
    }

    private JavaName resolve(JavaName plainName) {
      final JavaName name = scope.resolveWithCounter(plainName);
      scope = scope.add(PList.single(name));
      reportRename(plainName, name);
      return name;
    }

    private void reportRename(JavaName plainName, JavaName name) {
      if (reportRenames && not(name.equals(plainName))) {
        pojoName.ifPresent(
            pojo ->
                warnings = warnings.add(Warning.validationMethodRenamed(pojo, plainName, name)));
      }
    }

    private PList<Warning> getWarnings() {
      return warnings;
    }

    private static boolean not(boolean value) {
      return !value;
    }
  }

  /**
   * An empty validation getter suffix makes the validation getter of a property carry the name of
   * its unsuffixed api getter. It cannot be renamed, as the suffix requests exactly this name.
   */
  private static PList<JavaName> fixedValidationGetters(
      PList<JavaPojoMember> members, PojoSettings settings) {
    return members
        .filter(member -> member.hasFixedValidationGetterName(settings))
        .map(member -> member.getValidationGetterName(settings));
  }

  private static PList<ContractMethod> dtoContracts(JavaObjectPojo pojo, PojoSettings settings) {
    final PList<ContractMethod> getters =
        pojo.getAllMembers()
            .flatMap(
                member ->
                    member
                        .getContractGetters(settings)
                        .map(getter -> ContractMethod.ofMember(getter, member, Kind.GETTER)));
    final PList<ContractMethod> withers =
        pojo.getWitherContent()
            .getMembersForWithers()
            .flatMap(
                member ->
                    member
                        .getContractWithers()
                        .map(wither -> ContractMethod.ofMember(wither, member, Kind.WITHER)));
    final PList<ContractMethod> allOfGetters =
        PList.fromOptional(pojo.getAllOfComposition())
            .map(JavaAllOfComposition::getPojos)
            .flatMap(NonEmptyList::toPList)
            .map(
                allOfPojo ->
                    new ContractMethod(
                        MethodSignature.noArguments(allOfPojo.getClassName().prefix("get")),
                        Optional.empty(),
                        String.format(
                            "the getter of the allOf member %s", allOfPojo.getClassName()),
                        Kind.GETTER));
    final PList<ContractMethod> oneOfAndAnyOfGetters =
        pojo.getDiscriminatableCompositions()
            .flatMap(
                composition ->
                    composition
                        .getPojos()
                        .toPList()
                        .map(
                            memberPojo ->
                                new ContractMethod(
                                    MethodSignature.noArguments(
                                        memberPojo.getClassName().prefix("get")),
                                    Optional.empty(),
                                    String.format(
                                        "the getter of the %s member %s",
                                        composition.getType().getName().startLowerCase(),
                                        memberPojo.getClassName()),
                                    Kind.GETTER)));
    final PList<ContractMethod> requiredAdditionalPropertyGetters =
        pojo.getRequiredAdditionalProperties()
            .map(
                property ->
                    ContractMethod.ofRequiredAdditionalProperty(
                        property.getContractGetter(), property, Kind.GETTER));
    return getters
        .concat(withers)
        .concat(allOfGetters)
        .concat(oneOfAndAnyOfGetters)
        .concat(requiredAdditionalPropertyGetters);
  }

  /**
   * The methods of the builder a setter of a property can clash with, i.e. the ones taking a single
   * argument: the setters of the properties and of the required additional properties, the method
   * setting the additional properties and the methods setting a member dto of a composition, which
   * the staged builder calls. {@code addAdditionalProperty} takes two arguments and {@code build()}
   * none, hence no setter clashes with them.
   */
  private static PList<ContractMethod> builderContracts(
      JavaObjectPojo pojo, PojoSettings settings) {
    final PList<ContractMethod> setters =
        pojo.getAllMembers()
            .flatMap(
                member ->
                    member
                        .getContractSetters(settings)
                        .map(
                            setter ->
                                ContractMethod.ofMember(setter, member, Kind.BUILDER_SETTER)));
    final PList<ContractMethod> requiredAdditionalPropertySetters =
        pojo.getAllPermanentRequiredAdditionalProperties()
            .flatMap(
                property ->
                    property
                        .getContractSetters(settings)
                        .map(
                            setter ->
                                ContractMethod.ofRequiredAdditionalProperty(
                                    setter, property, Kind.BUILDER_SETTER)));
    final PList<ContractMethod> frameworkMethods =
        pojo.getAdditionalProperties().isAllowed()
            ? PList.single(
                new ContractMethod(
                    ADDITIONAL_PROPERTIES_SETTER,
                    Optional.empty(),
                    "the builder method setting the additional properties",
                    Kind.BUILDER_SETTER))
            : PList.empty();
    return setters
        .concat(requiredAdditionalPropertySetters)
        .concat(frameworkMethods)
        .concat(compositionSetters(pojo, settings));
  }

  /**
   * The builder sets each member dto of a composition with {@code <prefix><ClassName>(<ClassName>
   * dto)}. A dto used in more than one composition of the pojo is set by the same method.
   */
  private static PList<ContractMethod> compositionSetters(
      JavaObjectPojo pojo, PojoSettings settings) {
    final PList<JavaObjectPojo> allOfPojos =
        PList.fromOptional(pojo.getAllOfComposition())
            .flatMap(composition -> composition.getPojos().toPList());
    final PList<JavaObjectPojo> oneOfAndAnyOfPojos =
        pojo.getDiscriminatableCompositions()
            .flatMap(composition -> composition.getPojos().toPList());
    return allOfPojos
        .concat(oneOfAndAnyOfPojos)
        .distinct(JavaObjectPojo::getClassName)
        .map(
            memberPojo ->
                new ContractMethod(
                    MethodSignature.singleArgument(
                        memberPojo.prefixedClassNameForMethod(settings.getBuilderMethodPrefix()),
                        QualifiedClassName.ofName(memberPojo.getClassName().asString())),
                    Optional.empty(),
                    String.format(
                        "the builder method setting the composed dto %s",
                        memberPojo.getClassName()),
                    Kind.BUILDER_SETTER));
  }

  /**
   * Two methods clash if their signatures are equal, i.e. their names and the erasures of their
   * parameter types. Sorted by the signature, so that a schema with more than one collision always
   * reports the same one.
   */
  private static void assertNoCollision(JavaObjectPojo pojo, PList<ContractMethod> contracts) {
    PList.fromIter(contracts.groupBy(contract -> contract.getSignature().asKey()).entrySet())
        .filter(entry -> entry.getValue().toPList().size() > 1)
        .sort(Comparator.comparing(Map.Entry::getKey))
        .headOption()
        .map(entry -> entry.getValue().toPList())
        .ifPresent(
            colliding -> {
              final ContractMethod first = colliding.head();
              final String owners =
                  colliding.map(ContractMethod::getOwnerDescription).mkString(", ");
              throw new OpenApiGeneratorException(
                  String.format(
                      "Cannot create DTO %s: The method '%s' is generated for each of %s. The "
                          + "method is part of the api of the %s and can therefore not be "
                          + "renamed, hence %s.",
                      pojo.getClassName(),
                      first.getSignature().asString(),
                      owners,
                      first.getKind().apiOf,
                      first.getKind().advice));
            });
  }

  /**
   * Besides its api, a property derives private methods from its name with an upper case first
   * letter, e.g. {@code is<Name>Valid()} of the validator or the accessors a composed dto reads
   * across classes, which take no arguments. Two properties whose names differ only in the case of
   * their first letter therefore always collide, even if the signatures of their api methods
   * differ. Checked after the contracts, which report a more specific collision if there is one.
   */
  private static void assertNoNormalisedNameCollision(JavaObjectPojo pojo) {
    final PList<JavaName> names =
        pojo.getAllMembers()
            .map(JavaPojoMember::getName)
            .concat(
                pojo.getRequiredAdditionalProperties().map(JavaRequiredAdditionalProperty::getName))
            .distinct(Function.identity());
    PList.fromIter(names.groupBy(JavaName::startUpperCase).values())
        .map(NonEmptyList::toPList)
        .filter(colliding -> colliding.size() > 1)
        .sort(Comparator.comparing(colliding -> colliding.head().startUpperCase().asString()))
        .headOption()
        .ifPresent(
            colliding -> {
              final JavaName normalised = colliding.head().startUpperCase();
              throw new OpenApiGeneratorException(
                  String.format(
                      "Cannot create DTO %s: The names of the properties %s differ only in the "
                          + "case of their first letter. Methods are derived from the name of a "
                          + "property with an upper case first letter, e.g. is%sValid(), hence "
                          + "both properties generate methods of the same name. Rename one of "
                          + "the properties.",
                      pojo.getClassName(),
                      colliding.map(name -> String.format("'%s'", name)).mkString(" and "),
                      normalised));
            });
  }

  public JavaName jsonGetter(JavaPojoMember member) {
    return lookup(jsonGetters, member, member.getJsonGetterName());
  }

  public JavaName validationGetter(JavaPojoMember member, PojoSettings settings) {
    return lookup(validationGetters, member, member.getValidationGetterName(settings));
  }

  public JavaName jsonSetter(JavaPojoMember member, PojoSettings settings) {
    return lookup(jsonSetters, member, member.getJsonSetterName(settings));
  }

  public JavaName compositionGetter(DiscriminatableJavaComposition.Type type) {
    return Optional.ofNullable(compositionGetters.get(type))
        .orElseGet(() -> MethodNames.Composition.getCompositionMethodName(type));
  }

  public JavaName invalidCompositionGetter(DiscriminatableJavaComposition.Type type) {
    return Optional.ofNullable(invalidCompositionGetters.get(type))
        .orElseGet(() -> MethodNames.Composition.getInvalidCompositionMethodName(type));
  }

  public JavaName asObjectGetter(JavaRequiredAdditionalProperty property) {
    return Optional.ofNullable(asObjectGetters.get(property.getName().asString()))
        .orElseGet(property::getAsObjectGetterName);
  }

  public JavaName deepValidationGetter(
      JavaRequiredAdditionalProperty property, PojoSettings settings) {
    return Optional.ofNullable(deepValidationGetters.get(property.getName().asString()))
        .orElseGet(() -> property.getDeepValidationGetterName(settings));
  }

  private static JavaName lookup(
      Map<String, JavaName> names, JavaPojoMember member, JavaName plainName) {
    final JavaName name = names.get(member.getName().asString());
    return name != null ? name : plainName;
  }

  private enum Kind {
    GETTER("dto", "rename one of the properties or configure different getter suffixes"),
    WITHER("dto", "rename one of the properties"),
    BUILDER_SETTER(
        "builder", "rename one of the properties or configure a different builderMethodPrefix");

    private final String apiOf;
    private final String advice;

    Kind(String apiOf, String advice) {
      this.apiOf = apiOf;
      this.advice = advice;
    }
  }

  /**
   * A contract method together with the name of the property generating it, or none for a method
   * the plugin generates for the dto itself.
   */
  @Value
  private static class ContractMethod {
    MethodSignature signature;
    Optional<JavaName> propertyName;
    String ownerDescription;
    Kind kind;

    private static ContractMethod ofMember(
        MethodSignature signature, JavaPojoMember member, Kind kind) {
      return new ContractMethod(
          signature,
          Optional.of(member.getName()),
          String.format("the property '%s'", member.getName()),
          kind);
    }

    private static ContractMethod ofRequiredAdditionalProperty(
        MethodSignature signature, JavaRequiredAdditionalProperty property, Kind kind) {
      return new ContractMethod(
          signature,
          Optional.of(property.getName()),
          String.format("the required additional property '%s'", property.getName()),
          kind);
    }

    private JavaName getName() {
      return signature.getName();
    }
  }
}
