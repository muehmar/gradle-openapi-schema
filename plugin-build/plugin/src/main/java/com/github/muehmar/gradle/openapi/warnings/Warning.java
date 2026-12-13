package com.github.muehmar.gradle.openapi.warnings;

import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaPojoName;
import com.github.muehmar.gradle.openapi.generator.java.model.name.PropertyInfoName;
import com.github.muehmar.gradle.openapi.generator.java.model.type.JavaType;
import com.github.muehmar.gradle.openapi.generator.java.model.validation.ConstraintType;
import com.github.muehmar.gradle.openapi.generator.settings.ClassTypeMapping;
import com.github.muehmar.gradle.openapi.generator.settings.DtoMapping;
import com.github.muehmar.gradle.openapi.generator.settings.FormatTypeMapping;
import lombok.Value;

/** Warning which may occur during the generation of the code for the schemas. */
@Value
public class Warning {
  WarningType type;
  String message;

  public static Warning unsupportedValidation(
      PropertyInfoName propertyInfoName, JavaType javaType, ConstraintType constraintType) {
    final String message =
        String.format(
            "The type %s of property %s can not be validated against the constraint '%s', i.e. no annotations or code is generated for validation.",
            javaType.getQualifiedClassName().asString(),
            propertyInfoName,
            constraintType.name().toLowerCase());
    return new Warning(WarningType.UNSUPPORTED_VALIDATION, message);
  }

  public static Warning validationMethodRenamed(
      JavaPojoName pojoName, JavaName originalName, JavaName renamedTo) {
    final String message =
        String.format(
            "The validation method %s() of %s collides with another method of the dto and is renamed to %s(). The validation methods are configured not to be private (validationMethods.modifier), hence the rename changes the api of the dto. Rename the colliding property to keep the original method name.",
            originalName, pojoName, renamedTo);
    return new Warning(WarningType.NAME_COLLISION, message);
  }

  public static Warning missingMappingConversion(ClassTypeMapping classTypeMapping) {
    final String message =
        String.format(
            "ClassTypeMapping for class %s has no conversion defined.",
            classTypeMapping.getFromClass());
    return new Warning(WarningType.MISSING_MAPPING_CONVERSION, message);
  }

  public static Warning missingMappingConversion(FormatTypeMapping formatTypeMapping) {
    final String message =
        String.format(
            "FormatTypeMapping for format %s has no conversion defined.",
            formatTypeMapping.getFormatType());
    return new Warning(WarningType.MISSING_MAPPING_CONVERSION, message);
  }

  /**
   * A property forced a public method of the generated dto to be renamed. Only the methods which
   * are part of the api of the dto warn: renaming one of them changes code the user calls by hand,
   * as opposed to the internal anchors and the private methods, whose rename is either invisible or
   * only moves the property path of a constraint violation.
   */
  public static Warning nameCollision(
      JavaPojoName pojoName, JavaName propertyName, JavaName originalName, JavaName renamedTo) {
    final String message =
        String.format(
            "The property %s of %s collides with the generated method %s(), which is part of the api of the dto. The method is renamed to %s(). Rename the property to keep the original method name.",
            propertyName, pojoName, originalName, renamedTo);
    return new Warning(WarningType.NAME_COLLISION, message);
  }

  public static Warning missingMappingConversion(DtoMapping dtoMapping) {
    final String message =
        String.format("DtoMapping for DTO %s has no conversion defined.", dtoMapping.getDtoName());
    return new Warning(WarningType.MISSING_MAPPING_CONVERSION, message);
  }
}
