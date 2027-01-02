package com.github.muehmar.gradle.openapi.generator.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.generator.model.name.Name;
import com.github.muehmar.gradle.openapi.generator.model.name.PojoName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PropertyNameMappingTest {

  @ParameterizedTest
  @CsvSource({
    "My_UserDto,name,true",
    "My.UserDto,name,true",
    "MyUserDto,name,false",
    "My_User,name,false",
    "My_UserDto,Name,false"
  })
  void matches_when_schemaNameWithSpecialCharacter_then_classNameAndUnescapedNameMatch(
      String dtoName, String propertyName, boolean expected) {
    final PropertyNameMapping mapping = new PropertyNameMapping(dtoName, propertyName, "javaName");

    assertEquals(
        expected,
        mapping.matches(PojoName.ofNameAndSuffix("My.User", "Dto"), Name.ofString("name")));
  }
}
