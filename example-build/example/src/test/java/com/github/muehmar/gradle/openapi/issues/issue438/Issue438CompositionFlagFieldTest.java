package com.github.muehmar.gradle.openapi.issues.issue438;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * A composed dto whose companion flag field is renamed because the colliding sibling comes from
 * another branch of the composition, see issue #438. The conversion method {@code as<Member>Dto()}
 * runs in the parent and must therefore read the parent's field names: resolved in the scope of the
 * member dto - which renames nothing - it passes the sibling property where the flag is expected.
 */
class Issue438CompositionFlagFieldTest {

  @Test
  void asMemberDto_when_allOfParentRenamedTheFlagField_then_flagOfThePresentPropertyConverted() {
    final FlagFieldCollisionAcrossBranchesAllOfDto dto =
        FlagFieldCollisionAcrossBranchesAllOfDto.fullBuilder()
            .setName("aName")
            .setIsNameNotNull("aValue")
            .build();

    assertEquals(Optional.of("aName"), dto.getBranchWithNameDto().getNameOpt());
    assertEquals("aValue", dto.getBranchWithNotNullFlagDto().getIsNameNotNull());
    assertEquals("aValue", dto.getIsNameNotNull());
  }

  @Test
  void asMemberDto_when_allOfPropertyAbsent_then_flagOfTheAbsentPropertyConverted() {
    final FlagFieldCollisionAcrossBranchesAllOfDto dto =
        FlagFieldCollisionAcrossBranchesAllOfDto.fullBuilder()
            .setName(Optional.empty())
            .setIsNameNotNull("aValue")
            .build();

    assertEquals(Optional.empty(), dto.getBranchWithNameDto().getNameOpt());
    assertEquals("aValue", dto.getBranchWithNotNullFlagDto().getIsNameNotNull());
  }
}
