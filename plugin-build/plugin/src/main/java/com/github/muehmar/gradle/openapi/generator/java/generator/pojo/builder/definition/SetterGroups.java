package com.github.muehmar.gradle.openapi.generator.java.generator.pojo.builder.definition;

import ch.bluecare.commons.data.PList;
import com.github.muehmar.gradle.openapi.generator.java.generator.pojo.MemberAndNames;
import com.github.muehmar.gradle.openapi.generator.settings.PojoSettings;
import io.github.muehmar.codegenerator.Generator;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class SetterGroups {
  private final PList<SetterGroup> groups;

  public Generator<MemberAndNames, PojoSettings> generator() {
    return groups
        .map(SetterGroup::generator)
        .foldLeft(Generator.emptyGen(), (gen1, gen2) -> gen1.append(gen2).appendSingleBlankLine());
  }
}
