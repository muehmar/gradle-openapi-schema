package com.github.muehmar.gradle.openapi.generator.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PackageNameTest {

  @Test
  void subPackage_when_called_then_nestedInPackage() {
    final PackageName packageName = PackageName.fromString("com.example");

    assertEquals("com.example.util", packageName.subPackage("util").getName());
  }

  @Test
  void subPackage_when_defaultPackage_then_onlySubPackage() {
    final PackageName packageName = PackageName.fromString("");

    assertEquals("util", packageName.subPackage("util").getName());
  }

  @Test
  void qualifiedClassName_when_called_then_classInPackage() {
    final PackageName packageName = PackageName.fromString("com.example.util");

    assertEquals("com.example.util.Tristate", packageName.qualifiedClassName("Tristate"));
  }

  @Test
  void qualifiedClassName_when_defaultPackage_then_onlyClassName() {
    final PackageName packageName = PackageName.fromString("");

    assertEquals("Tristate", packageName.qualifiedClassName("Tristate"));
  }
}
