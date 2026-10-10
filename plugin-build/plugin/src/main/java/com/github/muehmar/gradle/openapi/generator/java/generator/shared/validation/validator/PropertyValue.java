package com.github.muehmar.gradle.openapi.generator.java.generator.shared.validation.validator;

import static com.github.muehmar.gradle.openapi.generator.java.generator.shared.validation.validator.PropertyValueBuilder.fullPropertyValueBuilder;
import static com.github.muehmar.gradle.openapi.generator.model.Nullability.NOT_NULLABLE;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.getter.RequiredAdditionalPropertiesGetter;
import com.github.muehmar.gradle.openapi.generator.java.model.JavaAdditionalProperties;
import com.github.muehmar.gradle.openapi.generator.java.model.member.JavaPojoMember;
import com.github.muehmar.gradle.openapi.generator.java.model.name.FieldNames;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyInfoName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaObjectPojo;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaRequiredAdditionalProperty;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.PojoNames;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.model.Necessity;
import com.github.muehmar.gradle.openapi.generator.model.Nullability;
import io.github.muehmar.pojobuilder.annotations.PojoBuilder;
import java.util.Optional;
import lombok.Value;

@Value
@PojoBuilder(includeOuterClassName = false)
public class PropertyValue {
  PropertyInfoName propertyInfoName;
  JavaName name;
  String accessor;
  JavaType type;
  Nullability nullability;
  Necessity necessity;
  boolean isNested;
  boolean isAdditionalProperty;

  /**
   * The companion flag field backing this property, resolved in the scope of the class it is
   * declared in: the validator reads the field, whose name avoids the property names of that class.
   * Empty where no such field exists, i.e. for the additional properties and the nested values.
   */
  Optional<JavaName> flagFieldName;

  /**
   * The field holding the additional properties, which the value of a required additional property
   * is read from. Empty for any other property.
   */
  Optional<JavaName> additionalPropertiesFieldName;

  public static PropertyValue fromJavaMember(JavaPojoMember member, FieldNames fieldNames) {
    return fullPropertyValueBuilder()
        .propertyInfoName(member.getPropertyInfoName())
        .name(member.getName())
        .accessor(member.getName().asString())
        .type(member.getJavaType())
        .nullability(member.getNullability())
        .necessity(member.getNecessity())
        .isNested(false)
        .isAdditionalProperty(false)
        .flagFieldName(flagFieldNameOf(member, fieldNames))
        .additionalPropertiesFieldName(Optional.empty())
        .build();
  }

  private static Optional<JavaName> flagFieldNameOf(JavaPojoMember member, FieldNames fieldNames) {
    if (member.isRequiredAndNullable()) {
      return Optional.of(fieldNames.isPresentFlag(member));
    } else if (member.isOptionalAndNotNullable()) {
      return Optional.of(fieldNames.isNotNullFlag(member));
    } else {
      return Optional.empty();
    }
  }

  public static PList<PropertyValue> fromRequiredAdditionalProperties(JavaObjectPojo pojo) {
    return pojo.getRequiredAdditionalProperties()
        .map(
            reqProp ->
                fromRequiredAdditionalProperty(
                    reqProp,
                    pojo.getJavaPojoName(),
                    pojo.getAdditionalProperties().getFieldName()));
  }

  public static PropertyValue fromRequiredAdditionalProperty(
      JavaRequiredAdditionalProperty additionalProperty,
      JavaPojoName pojoName,
      JavaName additionalPropertiesFieldName) {
    final String accessor =
        RequiredAdditionalPropertiesGetter.internalValueGetterCall(additionalProperty);
    return fullPropertyValueBuilder()
        .propertyInfoName(
            PropertyInfoName.fromPojoNameAndMemberName(pojoName, additionalProperty.getName()))
        .name(additionalProperty.getName())
        .accessor(accessor)
        .type(additionalProperty.getJavaType())
        .nullability(additionalProperty.getJavaType().getNullability())
        .necessity(Necessity.REQUIRED)
        .isNested(false)
        .isAdditionalProperty(true)
        .flagFieldName(Optional.empty())
        .additionalPropertiesFieldName(Optional.of(additionalPropertiesFieldName))
        .build();
  }

  /**
   * Named as resolved in {@code names}: the name is the one the validator derives its method from,
   * the accessor is the framework getter of the additional properties.
   */
  public static PropertyValue fromAdditionalProperties(JavaObjectPojo pojo, PojoNames names) {
    return fullPropertyValueBuilder()
        .propertyInfoName(
            PropertyInfoName.fromPojoNameAndMemberName(
                pojo.getJavaPojoName(), JavaAdditionalProperties.additionalPropertiesName()))
        .name(names.getAdditionalPropertiesValidatorName())
        .accessor(String.format("%s()", names.getAdditionalPropertiesGetter()))
        .type(pojo.getAdditionalProperties().getMapContainerType())
        .nullability(NOT_NULLABLE)
        .necessity(Necessity.REQUIRED)
        .isNested(false)
        .isAdditionalProperty(false)
        .flagFieldName(Optional.empty())
        .additionalPropertiesFieldName(Optional.empty())
        .build();
  }

  public Optional<PropertyValue> nestedPropertyValue() {
    return type.fold(
        arrayType -> Optional.of(nestedForType(arrayType.getItemType())),
        booleanType -> Optional.empty(),
        enumType -> Optional.empty(),
        mapType -> Optional.of(nestedForType(mapType.getValue())),
        anyType -> Optional.empty(),
        numericType -> Optional.empty(),
        integerType -> Optional.empty(),
        objectType -> Optional.empty(),
        stringType -> Optional.empty());
  }

  private PropertyValue nestedForType(JavaType type) {
    final JavaName nestedName = NestedValueName.fromName(name).getName();
    return fullPropertyValueBuilder()
        .propertyInfoName(propertyInfoName)
        .name(nestedName)
        .accessor(nestedName.asString())
        .type(type)
        .nullability(type.getNullability())
        .necessity(Necessity.OPTIONAL)
        .isNested(true)
        .isAdditionalProperty(false)
        .flagFieldName(Optional.empty())
        .additionalPropertiesFieldName(Optional.empty())
        .build();
  }

  public boolean isRequiredAndNullable() {
    return necessity.isRequired() && nullability.isNullable();
  }

  public boolean isRequiredAndNotNullable() {
    return necessity.isRequired() && nullability.isNotNullable();
  }

  public boolean isOptionalAndNullable() {
    return necessity.isOptional() && nullability.isNullable();
  }

  public boolean isOptionalAndNotNullable() {
    return necessity.isOptional() && nullability.isNotNullable();
  }
}
