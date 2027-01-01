package com.github.muehmar.gradle.openapi.generator.settings;

import java.io.File;
import java.io.Serializable;
import java.nio.file.Path;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode
public class PackageName implements Serializable {
  private final String name;

  private PackageName(String name) {
    this.name = name;
  }

  public static PackageName fromString(String packageName) {
    return new PackageName(packageName);
  }

  /** Returns the package with the given name nested in this package. */
  public PackageName subPackage(String subPackageName) {
    return name.isEmpty()
        ? new PackageName(subPackageName)
        : new PackageName(name + "." + subPackageName);
  }

  public String qualifiedClassName(String className) {
    return name.isEmpty() ? className : name + "." + className;
  }

  public String getName() {
    return name;
  }

  public Path asPath() {
    return Path.of(name.replace(".", File.separator).replaceFirst("^" + File.separator, ""));
  }

  @Override
  public String toString() {
    return name;
  }
}
