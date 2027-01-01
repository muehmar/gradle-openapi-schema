package com.github.muehmar.gradle.openapi.generator.java.model;

import com.github.muehmar.gradle.openapi.generator.java.model.name.JavaName;
import com.github.muehmar.gradle.openapi.generator.java.model.pojo.JavaPojo;
import com.github.muehmar.gradle.openapi.generator.settings.PackageName;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import java.io.File;
import java.nio.file.Path;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@EqualsAndHashCode
@ToString
public class JavaFileName {
  private final Path path;

  private JavaFileName(Path path) {
    this.path = path;
  }

  public static JavaFileName fromPackageAndClassname(PackageName packageName, String className) {
    return new JavaFileName(packageName.asPath().resolve(className + ".java"));
  }

  public static JavaFileName fromSettingsAndPojo(PojoSettings settings, JavaPojo pojo) {
    return fromSettingsAndClassname(settings, pojo.getClassName());
  }

  public static JavaFileName fromSettingsAndClassname(PojoSettings settings, JavaName className) {
    final Path packagePath = settings.getPackageName().asPath();
    final String fileNameString =
        String.format("%s%s%s.java", packagePath.toFile(), File.separator, className);
    return new JavaFileName(Path.of(fileNameString));
  }

  public Path asPath() {
    return path;
  }
}
