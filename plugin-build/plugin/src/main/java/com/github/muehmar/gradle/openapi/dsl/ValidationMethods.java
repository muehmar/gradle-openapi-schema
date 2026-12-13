package com.github.muehmar.gradle.openapi.dsl;

import static com.github.muehmar.gradle.openapi.util.Optionals.or;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.settings.JavaModifier;
import io.github.muehmar.pojobuilder.annotations.Nullable;
import io.github.muehmar.pojobuilder.annotations.PojoBuilder;
import java.io.Serializable;
import java.util.Optional;
import javax.inject.Inject;
import lombok.Data;
import org.gradle.api.InvalidUserDataException;

@Data
@PojoBuilder
public class ValidationMethods implements Serializable {
  private static final String DEFAULT_MODIFIER = JavaModifier.PRIVATE.getValue();
  private static final String DEFAULT_SUFFIX = "_";
  private static final String JSON_GETTER_SUFFIX = "Json";
  private static final boolean DEFAULT_DEPRECATED_ANNOTATION = false;

  @Nullable String modifier;
  @Nullable String getterSuffix;
  @Nullable Boolean deprecatedAnnotation;

  @Inject
  public ValidationMethods() {
    this(null, null, null);
  }

  public ValidationMethods(String modifier, String getterSuffix, Boolean deprecatedAnnotation) {
    this.modifier = modifier;
    this.getterSuffix = getterSuffix;
    this.deprecatedAnnotation = deprecatedAnnotation;
  }

  public static ValidationMethods allUndefined() {
    return new ValidationMethods();
  }

  public ValidationMethods withCommonRawGetter(ValidationMethods commonValidationMethods) {
    return ValidationMethodsBuilder.create()
        .andAllOptionals()
        .modifier(or(getModifier(), commonValidationMethods.getModifier()))
        .getterSuffix(or(getGetterSuffix(), commonValidationMethods.getGetterSuffix()))
        .deprecatedAnnotation(
            or(getDeprecatedAnnotation(), commonValidationMethods.getDeprecatedAnnotation()))
        .build();
  }

  public Optional<String> getModifier() {
    return Optional.ofNullable(modifier);
  }

  public JavaModifier getModifierOrDefault() {
    final String modifierString = getModifier().orElse(DEFAULT_MODIFIER);

    return JavaModifier.fromString(modifierString)
        .orElseThrow(
            () ->
                new InvalidUserDataException(
                    "Unsupported value for modifier: '"
                        + modifierString
                        + "'. Supported values are ["
                        + PList.of(JavaModifier.values())
                            .map(JavaModifier::getValue)
                            .mkString(", ")));
  }

  public Optional<String> getGetterSuffix() {
    return Optional.ofNullable(getterSuffix);
  }

  /**
   * The suffix of the validation getters. The suffix {@value #JSON_GETTER_SUFFIX} is rejected: the
   * json getter of every property is named {@code get<Name>Json()}, so the validation getter of
   * every property would have to be renamed, which moves the property path of each violation.
   */
  public String getGetterSuffixOrDefault() {
    final String suffix = getGetterSuffix().orElse(DEFAULT_SUFFIX);
    if (suffix.equals(JSON_GETTER_SUFFIX)) {
      throw new InvalidUserDataException(
          "Unsupported value for validationMethods.getterSuffix: '"
              + JSON_GETTER_SUFFIX
              + "'. The json getter of every property is named get<Name>"
              + JSON_GETTER_SUFFIX
              + "(), hence the validation getter of every property would collide with it. "
              + "Use a different suffix.");
    }
    return suffix;
  }

  public Optional<Boolean> getDeprecatedAnnotation() {
    return Optional.ofNullable(deprecatedAnnotation);
  }

  public boolean getDeprecatedAnnotationOrDefault() {
    return getDeprecatedAnnotation().orElse(DEFAULT_DEPRECATED_ANNOTATION);
  }
}
