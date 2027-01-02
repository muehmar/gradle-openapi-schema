package com.github.muehmar.gradle.openapi.generator.settings;

import static com.github.muehmar.gradle.openapi.util.Booleans.not;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.task.TaskIdentifier;
import com.github.muehmar.gradle.openapi.warnings.Warning;
import com.github.muehmar.gradle.openapi.warnings.WarningsContext;
import io.github.muehmar.pojobuilder.annotations.FieldBuilder;
import io.github.muehmar.pojobuilder.annotations.PojoBuilder;
import java.io.Serializable;
import java.util.List;
import lombok.Value;
import lombok.With;

@Value
@With
@PojoBuilder
public class PojoSettings implements Serializable {
  private static final String UTIL_SUB_PACKAGE = "util";

  JsonSupport jsonSupport;
  XmlSupport xmlSupport;
  PackageName packageName;
  String suffix;
  StagedBuilderSettings stagedBuilder;
  String builderMethodPrefix;
  boolean enableValidation;
  boolean nonStrictOneOfValidation;
  boolean disableUniqueItemsValidation;
  boolean allowNullableForEnums;

  ValidationApi validationApi;
  List<ClassTypeMapping> classTypeMappings;
  List<FormatTypeMapping> formatTypeMappings;
  List<DtoMapping> dtoMappings;
  List<PropertyNameMapping> propertyNameMappings;
  EnumDescriptionSettings enumDescriptionSettings;
  GetterSuffixes getterSuffixes;
  ValidationMethods validationMethods;
  List<String> excludeSchemas;
  PojoNameMappings pojoNameMappings;

  TaskIdentifier taskIdentifier;

  /** The package into which the helper classes like {@code Tristate} are generated. */
  public PackageName getUtilPackageName() {
    return packageName.subPackage(UTIL_SUB_PACKAGE);
  }

  public boolean isJacksonJson() {
    return jsonSupport.getGroup().equals(JsonSupportGroup.JACKSON) || isJacksonXml();
  }

  public boolean isJacksonXml() {
    return xmlSupport.getGroup().equals(XmlSupportGroup.JACKSON);
  }

  /**
   * True if Jackson 2 is used for json, xml or both. Mixed Jackson generations are rejected by
   * {@link #validate()}.
   */
  public boolean usesJackson2() {
    return jsonSupport.equals(JsonSupport.JACKSON_2) || xmlSupport.equals(XmlSupport.JACKSON_2);
  }

  /**
   * True if Jackson 3 is used for json, xml or both. Mixed Jackson generations are rejected by
   * {@link #validate()}.
   */
  public boolean usesJackson3() {
    return jsonSupport.equals(JsonSupport.JACKSON_3) || xmlSupport.equals(XmlSupport.JACKSON_3);
  }

  public boolean isEnableValidation() {
    return enableValidation;
  }

  public boolean isNonStrictOneOfValidation() {
    return nonStrictOneOfValidation;
  }

  public boolean isDisableUniqueItemsValidation() {
    return disableUniqueItemsValidation;
  }

  public List<ClassTypeMapping> getClassTypeMappingsList() {
    return classTypeMappings;
  }

  public List<FormatTypeMapping> getFormatTypeMappingsList() {
    return formatTypeMappings;
  }

  public List<String> getExcludeSchemasList() {
    return excludeSchemas;
  }

  public PList<ClassTypeMapping> getClassTypeMappings() {
    return PList.fromIter(classTypeMappings);
  }

  public PList<FormatTypeMapping> getFormatTypeMappings() {
    return PList.fromIter(formatTypeMappings);
  }

  public ExcludedSchemas getExcludedSchemas() {
    return ExcludedSchemas.fromExcludedPojoNames(
        PList.fromIter(excludeSchemas).map(Name::ofString));
  }

  public boolean isEnableStagedBuilder() {
    return stagedBuilder.isEnabled();
  }

  public boolean isDisableStagedBuilder() {
    return !isEnableStagedBuilder();
  }

  public StagedBuilderSettings getStagedBuilder() {
    return stagedBuilder;
  }

  @FieldBuilder(fieldName = "classTypeMappings")
  public static List<ClassTypeMapping> classTypeMappings(
      PList<ClassTypeMapping> classTypeMappings) {
    return classTypeMappings.toArrayList();
  }

  @FieldBuilder(fieldName = "formatTypeMappings")
  public static List<FormatTypeMapping> formatTypeMappings(
      PList<FormatTypeMapping> formatTypeMappings) {
    return formatTypeMappings.toArrayList();
  }

  @FieldBuilder(fieldName = "dtoMappings")
  public static List<DtoMapping> dtoMappings(PList<DtoMapping> dtoMappings) {
    return dtoMappings.toArrayList();
  }

  @FieldBuilder(fieldName = "propertyNameMappings")
  public static List<PropertyNameMapping> propertyNameMappings(
      PList<PropertyNameMapping> propertyNameMappings) {
    return propertyNameMappings.toArrayList();
  }

  public TypeMappings getTypeMappings() {
    return new TypeMappings(
        PList.fromIter(classTypeMappings),
        PList.fromIter(formatTypeMappings),
        PList.fromIter(dtoMappings),
        PList.fromIter(propertyNameMappings),
        allowNullableForEnums);
  }

  public PojoNameMapping pojoNameMapping() {
    return PList.fromIter(pojoNameMappings.getConstantNameMappings())
        .map(
            constantNameMapping ->
                PojoNameMapping.replaceConstant(
                    constantNameMapping.getConstant(), constantNameMapping.getReplacement()))
        .foldLeft(PojoNameMapping.noMapping(), PojoNameMapping::andThen);
  }

  public void validate() {
    if ((jsonSupport.equals(JsonSupport.JACKSON_2) && xmlSupport.equals(XmlSupport.JACKSON_3))
        || (jsonSupport.equals(JsonSupport.JACKSON_3) && xmlSupport.equals(XmlSupport.JACKSON_2))) {
      throw new IllegalArgumentException(
          String.format(
              "Mixing Jackson generations is not supported: jsonSupport '%s' and xmlSupport '%s' "
                  + "would require the incompatible Jackson dialects com.fasterxml.* and tools.* "
                  + "in the same generated sources. Use the same Jackson generation for both.",
              jsonSupport.getValue(), xmlSupport.getValue()));
    }

    if (enableValidation && validationMethods.getGetterSuffix().isEmpty()) {
      throw new IllegalArgumentException(
          "The getterSuffix of the validationMethods must not be empty: the validation getter of a "
              + "property needs another name than its public getter.");
    }

    classTypeMappings.forEach(
        classTypeMapping -> {
          if (not(classTypeMapping.getTypeConversion().isPresent())
              && classTypeMapping.isMissingConversionWarningEnabled()) {
            final Warning warning = Warning.missingMappingConversion(classTypeMapping);
            WarningsContext.addWarningForTask(taskIdentifier, warning);
          }
        });

    formatTypeMappings.forEach(
        formatTypeMapping -> {
          if (not(formatTypeMapping.getTypeConversion().isPresent())
              && formatTypeMapping.isMissingConversionWarningEnabled()) {
            final Warning warning = Warning.missingMappingConversion(formatTypeMapping);
            WarningsContext.addWarningForTask(taskIdentifier, warning);
          }
        });

    dtoMappings.forEach(
        dtoMapping -> {
          if (not(dtoMapping.getTypeConversion().isPresent())
              && dtoMapping.isMissingConversionWarningEnabled()) {
            final Warning warning = Warning.missingMappingConversion(dtoMapping);
            WarningsContext.addWarningForTask(taskIdentifier, warning);
          }
        });
  }
}
