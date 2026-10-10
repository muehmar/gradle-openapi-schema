package com.github.muehmar.gradle.openapi.generator.java.model.member;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.generator.enumpojo.EnumGenerator.EnumContent;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsNotNullFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsNullFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.IsPresentFlagName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.MethodSignature;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyInfoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.QualifiedClassName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.QualifiedClassNames;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.java.ref.OpenApiUtilRefs;
import com.github.muehmar.gradle.openapi.generator.model.Necessity;
import com.github.muehmar.gradle.openapi.generator.model.Nullability;
import com.github.muehmar.gradle.openapi.generator.model.PojoMember;
import com.github.muehmar.gradle.openapi.generator.model.type.EnumType;
import com.github.muehmar.gradle.openapi.generator.settings.GetterSuffixes;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import com.github.muehmar.gradle.openapi.generator.settings.TypeMappings;
import io.github.muehmar.pojobuilder.annotations.PojoBuilder;
import java.util.Optional;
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
@PojoBuilder
@With
public class JavaPojoMember {
  private final JavaPojoName pojoName;
  private final JavaName name;
  private final String description;
  private final JavaType javaType;
  private final Necessity necessity;
  private final MemberType type;
  private final JavaPojoMemberXml memberXml;

  private static final QualifiedClassName TRISTATE =
      QualifiedClassName.ofQualifiedClassName(OpenApiUtilRefs.TRISTATE);

  private static final String TRISTATE_TO_PROPERTY =
      "onValue(val -> val).onNull(() -> null).onAbsent(() -> null)";
  private static final String TRISTATE_TO_ISNULL_FLAG =
      "onValue(ignore -> false).onNull(() -> true).onAbsent(() -> false)";

  JavaPojoMember(
      JavaPojoName pojoName,
      JavaName name,
      String description,
      JavaType javaType,
      Necessity necessity,
      MemberType type,
      JavaPojoMemberXml memberXml) {
    this.pojoName = pojoName;
    this.javaType = javaType;
    this.name = name;
    this.description = description;
    this.necessity = necessity;
    this.type = type;
    this.memberXml = memberXml;
  }

  public static JavaPojoMember wrap(
      PojoMember pojoMember, JavaPojoName pojoName, TypeMappings typeMappings) {
    final JavaType javaType = JavaType.wrap(pojoMember.getType(), typeMappings);
    return new JavaPojoMember(
        pojoName,
        JavaName.fromName(pojoMember.getName()),
        pojoMember.getDescription(),
        javaType,
        pojoMember.getNecessity(),
        MemberType.OBJECT_MEMBER,
        JavaPojoMemberXml.fromPojoMemberXml(pojoMember.getMemberXml()));
  }

  public PropertyInfoName getPropertyInfoName() {
    return PropertyInfoName.fromPojoNameAndMemberName(pojoName, name);
  }

  public JavaName getName() {
    return name;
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
    return MemberKey.memberKey(name, javaType);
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

  /**
   * The plain name of the companion flag, which is the name of its {@code @AssertTrue} method. The
   * field may be renamed, see {@link FieldNames}.
   */
  public JavaName getIsPresentFlagName() {
    return IsPresentFlagName.fromName(name).getName();
  }

  public JavaName getIsNullFlagName() {
    return IsNullFlagName.fromName(name).getName();
  }

  public JavaName getIsNotNullFlagName() {
    return IsNotNullFlagName.fromName(name).getName();
  }

  public JavaName getGetterName() {
    return prefixedMethodName("get");
  }

  /**
   * The plain name of the getter anchoring the serialization, which may be renamed to avoid the
   * names of the siblings, see {@code PojoNames}.
   */
  public JavaName getJsonGetterName() {
    return getGetterName().append("Json");
  }

  /**
   * The plain name of the setter anchoring the deserialization, which may be renamed to avoid the
   * names of the siblings, see {@code PojoNames}.
   */
  public JavaName getJsonSetterName(PojoSettings settings) {
    return prefixedMethodName(settings.getBuilderMethodPrefix()).append("Json");
  }

  /**
   * The plain name of the getter carrying the constraints, which may be renamed to avoid the names
   * of the siblings, see {@code PojoNames}. An empty suffix requests the getter named like the
   * unsuffixed api getter to be validated, hence that name is never renamed.
   */
  public JavaName getValidationGetterName(PojoSettings settings) {
    return getGetterName().append(settings.getValidationMethods().getGetterSuffix());
  }

  /** Whether the validation getter is named like the unsuffixed api getter, see above. */
  public boolean hasFixedValidationGetterName(PojoSettings settings) {
    return settings.getValidationMethods().getGetterSuffix().isEmpty();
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
    return name.prefixedMethodName(prefix);
  }

  /**
   * The getters of this property which are part of the api of the generated dto: they are
   * referenced from outside the declaration and must therefore never be renamed, as opposed to the
   * anchors, see {@code PojoNames}. A property wrapped in an {@code Optional} carries the {@code
   * get<Name>Or(default)} getter too, unless its getters are package-private as in a oneOf or anyOf
   * dto; it takes an argument, hence it does not clash with an equally named getter without one.
   */
  public PList<MethodSignature> getContractGetters(PojoSettings settings) {
    final MethodSignature getter = MethodSignature.noArguments(getGetterNameWithSuffix(settings));
    return isWrappedInOptional() && not(hasPackagePrivateGetters())
        ? PList.of(
            getter,
            MethodSignature.singleArgument(getGetterName().append("Or"), javaType.getApiErasure()))
        : PList.single(getter);
  }

  /**
   * The builder setters which are part of the api of the generated builder. The {@code _} variant
   * is the setter of a container with a nullable value type, taking the values wrapped in an {@code
   * Optional}. Each setter is overloaded with one taking the value wrapped in an {@code Optional}
   * or a {@code Tristate}, unless the property is required and not nullable.
   */
  public PList<MethodSignature> getContractSetters(PojoSettings settings) {
    final JavaName setterName = prefixedMethodName(settings.getBuilderMethodPrefix());
    final boolean isContainer = javaType.isArrayType() || javaType.isMapType();
    final PList<JavaName> names =
        isContainer && javaType.isNullableContainerValueType()
            ? PList.of(setterName, setterName.append("_"))
            : PList.single(setterName);
    return names.flatMap(this::overloadedForNecessityAndNullability);
  }

  /**
   * The withers of this property, overloaded like the builder setters. Only a list with nullable
   * items carries the {@code _} variant, a map with nullable values does not.
   */
  public PList<MethodSignature> getContractWithers() {
    final JavaName witherName = getWitherName();
    final PList<JavaName> names =
        javaType.isNullableItemsArrayType()
            ? PList.of(witherName, witherName.append("_"))
            : PList.single(witherName);
    return names.flatMap(this::overloadedForNecessityAndNullability);
  }

  private PList<MethodSignature> overloadedForNecessityAndNullability(JavaName methodName) {
    final MethodSignature plain =
        MethodSignature.singleArgument(methodName, javaType.getApiErasure());
    if (isOptionalAndNullable()) {
      return PList.of(plain, MethodSignature.singleArgument(methodName, TRISTATE));
    } else if (isWrappedInOptional()) {
      return PList.of(
          plain, MethodSignature.singleArgument(methodName, QualifiedClassNames.OPTIONAL));
    } else {
      return PList.single(plain);
    }
  }

  /** A required and nullable or an optional and not nullable property is read as an Optional. */
  private boolean isWrappedInOptional() {
    return isRequiredAndNullable() || isOptionalAndNotNullable();
  }

  /** The getters of a member of a oneOf or anyOf composition are package-private. */
  private boolean hasPackagePrivateGetters() {
    return type == MemberType.ONE_OF_MEMBER || type == MemberType.ANY_OF_MEMBER;
  }

  /** The fields of this member, with the flag fields named as resolved in {@code fieldNames}. */
  public PList<TechnicalPojoMember> getTechnicalMembers(FieldNames fieldNames) {
    final TechnicalPojoMember technicalPojoMember = TechnicalPojoMember.wrapPojoMember(this);
    if (isRequiredAndNullable()) {
      return PList.of(
          technicalPojoMember,
          TechnicalPojoMember.isPresentFlagMember(fieldNames.isPresentFlag(this)));
    } else if (isOptionalAndNotNullable()) {
      return PList.of(
          technicalPojoMember,
          TechnicalPojoMember.isNotNullFlagMember(fieldNames.isNotNullFlag(this)));
    } else if (isOptionalAndNullable()) {
      return PList.of(
          technicalPojoMember, TechnicalPojoMember.isNullFlagMember(fieldNames.isNullFlag(this)));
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
    return new JavaPojoMember(pojoName, name, description, newType, necessity, type, memberXml);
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
