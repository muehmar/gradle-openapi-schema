package com.github.muehmar.gradle.openapi.generator.java.model.member;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.generator.enumpojo.EnumGenerator.EnumContent;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsNotNullFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsNullFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsPresentFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyInfoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyName;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.model.Necessity;
import com.github.muehmar.gradle.openapi.generator.model.Nullability;
import com.github.muehmar.gradle.openapi.generator.model.PojoMember;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumType;
import com.github.muehmar.gradle.openapi.generator.settings.GetterSuffixes;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.generator.settings.TypeMappings;
import io.github.muehmar.pojobuilder.annotations.PojoBuilder;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.With;

/**
 * This member corresponds to a property in the specification. To support all possible states af a
 * member, a single {@link JavaPojoMember} may result in more than one {@link TechnicalPojoMember}
 * in a pojo.
 */
@EqualsAndHashCode
@ToString
@With
public class JavaPojoMember {
  private final JavaPojoName pojoName;

  @With(AccessLevel.NONE)
  private final PropertyName propertyName;

  /**
   * The Java name of the property, see {@link #getName()}. It is resolved when the member is
   * created, from a property name mapping or else from the {@link #propertyName}, and changed only
   * by {@link #withPropertyName(PropertyName)}, which derives it from the new property name.
   */
  @With(AccessLevel.NONE)
  private final JavaName javaName;

  private final String description;
  private final JavaType javaType;
  private final Necessity necessity;
  private final MemberType type;
  private final JavaPojoMemberXml memberXml;

  private static final String TRISTATE_TO_PROPERTY =
      "onValue(val -> val).onNull(() -> null).onAbsent(() -> null)";
  private static final String TRISTATE_TO_ISNULL_FLAG =
      "onValue(ignore -> false).onNull(() -> true).onAbsent(() -> false)";

  private JavaPojoMember(
      JavaPojoName pojoName,
      PropertyName propertyName,
      JavaName javaName,
      String description,
      JavaType javaType,
      Necessity necessity,
      MemberType type,
      JavaPojoMemberXml memberXml) {
    this.pojoName = pojoName;
    this.javaType = javaType;
    this.propertyName = propertyName;
    this.javaName = javaName;
    this.description = description;
    this.necessity = necessity;
    this.type = type;
    this.memberXml = memberXml;
  }

  /**
   * Creates a member for the property {@code propertyName}. Its Java name is {@code mappedJavaName}
   * if present, else the default Java name of the property.
   */
  @PojoBuilder(builderName = "JavaPojoMemberBuilder")
  static JavaPojoMember javaPojoMember(
      JavaPojoName pojoName,
      PropertyName propertyName,
      Optional<JavaName> mappedJavaName,
      String description,
      JavaType javaType,
      Necessity necessity,
      MemberType type,
      JavaPojoMemberXml memberXml) {
    return new JavaPojoMember(
        pojoName,
        propertyName,
        mappedJavaName.orElseGet(propertyName::asJavaName),
        description,
        javaType,
        necessity,
        type,
        memberXml);
  }

  /**
   * Wraps the member of the pojo {@code pojoName}, which is a dto generated for the schema of the
   * dto {@code originPojoName}. A property name mapping for the property of {@code originPojoName}
   * applies to every dto generated for the schema, i.e. to the request and response dtos too, and
   * to the dtos derived from it (see {@link
   * com.github.muehmar.gradle.openapi.generator.model.pojo.ObjectPojo#getOriginName()}). The inline
   * enums of a mapped property are named after the mapped name, as the property names they derive
   * from in the specification may collide.
   */
  public static JavaPojoMember wrap(
      PojoMember pojoMember,
      JavaPojoName pojoName,
      PojoName originPojoName,
      TypeMappings typeMappings) {
    final Optional<JavaName> mappedJavaName =
        typeMappings
            .findPropertyJavaName(originPojoName, pojoMember.getName())
            .map(JavaName::fromString);
    final JavaType javaType =
        mappedJavaName
            .map(
                name ->
                    JavaType.wrap(pojoMember.getType(), typeMappings)
                        .mapEnumsDeep(enumType -> enumType.renameInlineEnumAfter(name)))
            .orElseGet(() -> JavaType.wrap(pojoMember.getType(), typeMappings));
    return javaPojoMember(
        pojoName,
        PropertyName.fromName(pojoMember.getName()),
        mappedJavaName,
        pojoMember.getDescription(),
        javaType,
        pojoMember.getNecessity(),
        MemberType.OBJECT_MEMBER,
        JavaPojoMemberXml.fromPojoMemberXml(pojoMember.getMemberXml()));
  }

  public PropertyInfoName getPropertyInfoName() {
    return PropertyInfoName.fromPojoNameAndPropertyName(pojoName, propertyName);
  }

  /** The name of the property in the specification, see {@link PropertyName}. */
  public PropertyName getPropertyName() {
    return propertyName;
  }

  /**
   * The name every identifier of this member in the generated code derives from. It is the Java
   * name the property is mapped to, if any, else the default Java name of the property.
   */
  public JavaName getName() {
    return javaName;
  }

  /**
   * Renames the property in the specification to {@code propertyName}. The Java name derives from
   * the new property name, i.e. a property name mapping of this member is dropped.
   */
  public JavaPojoMember withPropertyName(PropertyName propertyName) {
    return new JavaPojoMember(
        pojoName,
        propertyName,
        propertyName.asJavaName(),
        description,
        javaType,
        necessity,
        type,
        memberXml);
  }

  /** The name of the dto declaring this member. */
  public JavaPojoName getPojoName() {
    return pojoName;
  }

  public Nullability getNullability() {
    return javaType.getNullability();
  }

  public Necessity getNecessity() {
    return necessity;
  }

  public String getDescription() {
    return description;
  }

  public JavaType getJavaType() {
    return javaType;
  }

  public MemberType getType() {
    return type;
  }

  public JavaPojoMemberXml getMemberXml() {
    return memberXml;
  }

  public boolean isTechnicallyEquals(JavaPojoMember other) {
    return this.getMemberKey().equals(other.getMemberKey());
  }

  public MemberKey getMemberKey() {
    return MemberKey.memberKey(propertyName, javaType);
  }

  public JavaPojoMember asAllOfMember() {
    return withType(MemberType.ALL_OF_MEMBER);
  }

  public JavaPojoMember asOneOfMember() {
    return withType(MemberType.ONE_OF_MEMBER);
  }

  public JavaPojoMember asAnyOfMember() {
    return withType(MemberType.ANY_OF_MEMBER);
  }

  public JavaPojoMember asDiscriminatorMember() {
    return withType(MemberType.DISCRIMINATOR_MEMBER);
  }

  public boolean isOptional() {
    return necessity.isOptional();
  }

  public boolean isRequired() {
    return necessity.isRequired();
  }

  public boolean isNullable() {
    return getNullability().isNullable();
  }

  public boolean isNotNullable() {
    return getNullability().isNotNullable();
  }

  public boolean isRequiredAndNullable() {
    return isRequired() && isNullable();
  }

  public boolean isRequiredAndNotNullable() {
    return isRequired() && isNotNullable();
  }

  public boolean isOptionalAndNullable() {
    return isOptional() && isNullable();
  }

  public boolean isOptionalAndNotNullable() {
    return isOptional() && isNotNullable();
  }

  public JavaName getWitherName() {
    return prefixedMethodName("with");
  }

  public JavaName getIsPresentFlagName() {
    return IsPresentFlagName.fromName(getName()).getName();
  }

  public JavaName getIsNullFlagName() {
    return IsNullFlagName.fromName(getName()).getName();
  }

  public JavaName getIsNotNullFlagName() {
    return IsNotNullFlagName.fromName(getName()).getName();
  }

  public JavaName getFlagGetterName() {
    return isRequiredAndNullable()
        ? getIsPresentFlagName().startUpperCase().prefix("get")
        : getIsNotNullFlagName().startUpperCase().prefix("get");
  }

  public JavaName getGetterName() {
    return prefixedMethodName("get");
  }

  /**
   * The suffix is repeated until the name is free: a property whose name already ends in it -
   * {@code point.} sanitized to {@code point_} - would otherwise yield the name of the api getter.
   */
  public JavaName getValidationGetterName(PojoSettings settings) {
    final String suffix = settings.getValidationMethods().getGetterSuffix();
    if (suffix.isEmpty()) {
      return getGetterName();
    }
    final JavaName apiGetterName = getGetterNameWithSuffix(settings);
    JavaName validationGetterName = getGetterName().append(suffix);
    while (validationGetterName.asString().equals(apiGetterName.asString())) {
      validationGetterName = validationGetterName.append(suffix);
    }
    return validationGetterName;
  }

  public JavaName getGetterNameWithSuffix(PojoSettings settings) {
    return getGetterName().append(determineSuffix(settings));
  }

  private String determineSuffix(PojoSettings settings) {
    final GetterSuffixes getterSuffixes = settings.getGetterSuffixes();
    if (isRequiredAndNotNullable()) {
      return getterSuffixes.getRequiredSuffix();
    } else if (isRequiredAndNullable()) {
      return getterSuffixes.getRequiredNullableSuffix();
    } else if (isOptionalAndNotNullable()) {
      return getterSuffixes.getOptionalSuffix();
    } else {
      return getterSuffixes.getOptionalNullableSuffix();
    }
  }

  public JavaName prefixedMethodName(String prefix) {
    return getName().prefixedMethodName(prefix);
  }

  public PList<TechnicalPojoMember> getTechnicalMembers() {
    final TechnicalPojoMember technicalPojoMember = TechnicalPojoMember.wrapPojoMember(this);
    if (isRequiredAndNullable()) {
      return PList.of(
          technicalPojoMember, TechnicalPojoMember.isPresentFlagMember(getIsPresentFlagName()));
    } else if (isOptionalAndNotNullable()) {
      return PList.of(
          technicalPojoMember, TechnicalPojoMember.isNotNullFlagMember(getIsNotNullFlagName()));
    } else if (isOptionalAndNullable()) {
      return PList.of(
          technicalPojoMember, TechnicalPojoMember.isNullFlagMember(getIsNullFlagName()));
    } else {
      return PList.single(technicalPojoMember);
    }
  }

  public String tristateToProperty() {
    return TRISTATE_TO_PROPERTY;
  }

  public String tristateToIsNullFlag() {
    return TRISTATE_TO_ISNULL_FLAG;
  }

  public Optional<JavaPojoMember> mergeToLeastRestrictive(JavaPojoMember other) {
    if (this.getMemberKey().equals(other.getMemberKey())) {
      final Nullability leastRestrictiveNullability =
          Nullability.leastRestrictive(this.getNullability(), other.getNullability());
      final Necessity leastRestrictiveNecessity =
          Necessity.leastRestrictive(this.getNecessity(), other.getNecessity());
      return Optional.of(
          this.withJavaType(javaType.withNullability(leastRestrictiveNullability))
              .withNecessity(leastRestrictiveNecessity));
    } else {
      return Optional.empty();
    }
  }

  public Optional<JavaPojoMember> mergeToMostRestrictive(JavaPojoMember other) {
    if (this.getMemberKey().equals(other.getMemberKey())) {
      final Nullability mostRestrictiveNullability =
          Nullability.mostRestrictive(this.getNullability(), other.getNullability());
      final Necessity mostRestrictiveNecessity =
          Necessity.mostRestrictive(this.getNecessity(), other.getNecessity());
      return Optional.of(
          this.withJavaType(javaType.withNullability(mostRestrictiveNullability))
              .withNecessity(mostRestrictiveNecessity));
    } else {
      return Optional.empty();
    }
  }

  /**
   * Creates {@link EnumContent}'s for this member in case its type is an {@link EnumType} or nested
   * types are {@link EnumType}'s.
   */
  public Optional<EnumContent> asEnumContent() {
    return asEnumContent(javaType, getDescription());
  }

  private static Optional<EnumContent> asEnumContent(JavaType javaType, String description) {
    return javaType.fold(
        arrayType -> asEnumContent(arrayType.getItemType(), ""),
        ignore -> Optional.empty(),
        enumType -> enumType.getNestedEnumContent(description),
        mapType -> asEnumContent(mapType.getValue(), ""),
        ignore -> Optional.empty(),
        ignore -> Optional.empty(),
        ignore -> Optional.empty(),
        ignore -> Optional.empty(),
        ignore -> Optional.empty());
  }

  /**
   * In case this member is an enum type, it converts the classname of the enum so that it's
   * referenced via outer-class {@code javaPojoName}.
   */
  public JavaPojoMember asInnerEnumOf(JavaName javaPojoName) {
    final JavaType newType =
        javaType.mapEnumsDeep(enumType -> enumType.asInnerClassOf(javaPojoName));
    return new JavaPojoMember(
        pojoName, propertyName, javaName, description, newType, necessity, type, memberXml);
  }

  public enum MemberType {
    OBJECT_MEMBER,
    ALL_OF_MEMBER,
    ONE_OF_MEMBER,
    ANY_OF_MEMBER,
    DISCRIMINATOR_MEMBER,
    ARRAY_VALUE
  }
}
