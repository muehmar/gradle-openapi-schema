package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A property named like the presence flag accessor of a sibling on a composed dto, see issue #438:
 * the optional 'name' of the anyOf dto FlagAccessorCollisionBranch had the package-private flag
 * accessor getIsNameNotNull(), which is also the getter of the sibling 'isNameNotNull'. The root
 * reads both properties of the branch across classes when it is built from it, so the values and
 * the absence of 'name' must survive that read.
 */
class Issue438FlagAccessorTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void build_when_rootBuiltFromBranchWithBothProperties_then_bothPropertiesRead() throws Exception {
    final FlagAccessorCollisionRootDto dto =
        FlagAccessorCollisionRootDto.builder()
            .setFlagAccessorCollisionBranchDto(branch(Optional.of("aName")))
            .build();

    assertEquals(
        "{\"isNameNotNull\":\"aValue\",\"name\":\"aName\"}", MAPPER.writeValueAsString(dto));
    assertTrue(dto.isValid());
    assertEquals(List.of(Optional.of("aName")), leafNames(dto));
  }

  @Test
  void build_when_rootBuiltFromBranchWithAbsentName_then_nameStaysAbsent() throws Exception {
    final FlagAccessorCollisionRootDto dto =
        FlagAccessorCollisionRootDto.builder()
            .setFlagAccessorCollisionBranchDto(branch(Optional.empty()))
            .build();

    assertEquals("{\"isNameNotNull\":\"aValue\"}", MAPPER.writeValueAsString(dto));
    assertTrue(dto.isValid());
    assertEquals(Set.of(), validate(dto));
    assertEquals(List.of(Optional.empty()), leafNames(dto));
  }

  @Test
  void deserialize_when_siblingNamedAfterTheFlagAccessor_then_bothPropertiesMapped()
      throws Exception {
    final FlagAccessorCollisionRootDto dto =
        MAPPER.readValue(
            "{\"name\":\"aName\",\"isNameNotNull\":\"aValue\"}",
            FlagAccessorCollisionRootDto.class);

    assertTrue(dto.isValid());
    assertEquals(List.of(Optional.of("aName")), leafNames(dto));
    assertEquals(
        List.of("aValue"),
        dto.foldOneOf(branch -> branch.foldAnyOf(FlagAccessorCollisionLeafDto::getIsNameNotNull)));
  }

  private static FlagAccessorCollisionBranchDto branch(Optional<String> name) {
    final FlagAccessorCollisionLeafDto leaf =
        FlagAccessorCollisionLeafDto.builder()
            .setIsNameNotNull("aValue")
            .andAllOptionals()
            .setName(name)
            .build();
    return FlagAccessorCollisionBranchDto.builder().setFlagAccessorCollisionLeafDto(leaf).build();
  }

  private static List<Optional<String>> leafNames(FlagAccessorCollisionRootDto dto) {
    return dto.foldOneOf(branch -> branch.foldAnyOf(FlagAccessorCollisionLeafDto::getNameOpt));
  }
}
