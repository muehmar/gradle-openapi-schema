package com.github.muehmar.gradle.openapi.generator.settings;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import java.util.Optional;
import lombok.Value;

@Value
public class TypeMappings {
  PList<ClassTypeMapping> classTypeMappings;
  PList<FormatTypeMapping> formatTypeMappings;
  PList<DtoMapping> dtoMappings;
  PList<PropertyNameMapping> propertyNameMappings;
  boolean allowNullableForEnums;

  public static TypeMappings empty() {
    return new TypeMappings(PList.empty(), PList.empty(), PList.empty(), PList.empty(), false);
  }

  public static TypeMappings ofPropertyNameMappings(PropertyNameMapping... propertyNameMappings) {
    return new TypeMappings(
        PList.empty(), PList.empty(), PList.empty(), PList.fromArray(propertyNameMappings), false);
  }

  public static TypeMappings ofSingleClassTypeMapping(ClassTypeMapping classTypeMapping) {
    return new TypeMappings(
        PList.single(classTypeMapping), PList.empty(), PList.empty(), PList.empty(), false);
  }

  public static TypeMappings ofClassTypeMappings(ClassTypeMapping... classTypeMapping) {
    return new TypeMappings(
        PList.fromArray(classTypeMapping), PList.empty(), PList.empty(), PList.empty(), false);
  }

  public static TypeMappings ofSingleFormatTypeMapping(FormatTypeMapping formatTypeMapping) {
    return new TypeMappings(
        PList.empty(), PList.single(formatTypeMapping), PList.empty(), PList.empty(), false);
  }

  public static TypeMappings ofSingleDtoMapping(DtoMapping dtoMapping) {
    return new TypeMappings(
        PList.empty(), PList.empty(), PList.single(dtoMapping), PList.empty(), false);
  }

  /**
   * The Java name the property {@code propertyName} is mapped to in the dtos derived from the dto
   * {@code originDtoName}, i.e. the dto a dto is derived from or its own name if it is not derived,
   * see {@link PropertyNameMapping}.
   */
  public Optional<String> findPropertyJavaName(PojoName originDtoName, Name propertyName) {
    return propertyNameMappings
        .find(mapping -> mapping.matches(originDtoName, propertyName))
        .map(PropertyNameMapping::getJavaName);
  }
}
