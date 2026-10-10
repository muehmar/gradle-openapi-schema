package com.github.muehmar.gradle.openapi.issues.issue438;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import com.github.muehmar.openapi.util.Tristate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A composed dto built from a member dto which is itself a oneOf dto, see issue #438: the composed
 * dto reads the properties of its member across classes in their internal representation and must
 * assign them to its own fields without converting them. Covered are an enum, a mapped format, a
 * map with nullable values and a nullable list with nullable items, each of a different necessity
 * and nullability, including the difference between an absent and an explicit {@code null} value.
 */
class Issue438NestedCompositionTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  // The mapper serializes the properties in alphabetical order, followed by the additional ones.
  private static final String FULL_LEAF_JSON =
      "{\"kind\":\"Y\",\"nickname\":\"nick\",\"tags\":[\"t1\",null],\"type\":\"NestedLeaf\","
          + "\"username\":\"user\",\"values\":{\"a\":\"1\",\"b\":null},\"extra\":\"value\"}";

  private static final String MINIMAL_LEAF_JSON =
      "{\"kind\":\"X\",\"nickname\":null,\"type\":\"NestedLeaf\"}";

  private static final String NULL_TAGS_LEAF_JSON =
      "{\"kind\":\"X\",\"nickname\":null,\"tags\":null,\"type\":\"NestedLeaf\"}";

  @Test
  void oneOfBuilder_when_builtFromFullInnerDto_then_allValuesArriveUnchanged() throws Exception {
    final NestedLeafDto leaf = fullLeaf();
    final NestedOneOfOuterDto dto =
        NestedOneOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(leaf, leafOf(dto));
  }

  @Test
  void oneOfBuilder_when_builtFromMinimalInnerDto_then_absentAndNullValuesKept() throws Exception {
    final NestedLeafDto leaf = minimalLeaf(Tristate.ofAbsent());
    final NestedOneOfOuterDto dto =
        NestedOneOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(MINIMAL_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(leaf, leafOf(dto));
  }

  @Test
  void oneOfBuilder_when_builtFromInnerDtoWithNullTags_then_explicitNullKept() throws Exception {
    final NestedLeafDto leaf = minimalLeaf(Tristate.ofNull());
    final NestedOneOfOuterDto dto =
        NestedOneOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(NULL_TAGS_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(leaf, leafOf(dto));
  }

  @Test
  void anyOfBuilder_when_builtFromFullInnerDto_then_allValuesArriveUnchanged() throws Exception {
    final NestedLeafDto leaf = fullLeaf();
    final NestedAnyOfOuterDto dto =
        NestedAnyOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(List.of(leaf), leavesOf(dto));
  }

  @Test
  void anyOfBuilder_when_builtFromInnerDtoWithNullTags_then_explicitNullKept() throws Exception {
    final NestedLeafDto leaf = minimalLeaf(Tristate.ofNull());
    final NestedAnyOfOuterDto dto =
        NestedAnyOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(NULL_TAGS_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(List.of(leaf), leavesOf(dto));
  }

  @Test
  void allOfBuilder_when_builtFromFullInnerDto_then_allValuesArriveUnchanged() throws Exception {
    final NestedLeafDto leaf = fullLeaf();
    final NestedAllOfOuterDto dto =
        NestedAllOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(leaf, leafOf(dto));
  }

  @Test
  void allOfBuilder_when_builtFromMinimalInnerDto_then_absentAndNullValuesKept() throws Exception {
    final NestedLeafDto leaf = minimalLeaf(Tristate.ofAbsent());
    final NestedAllOfOuterDto dto =
        NestedAllOfOuterDto.builder().setNestedOneOfInnerDto(inner(leaf)).build();

    assertEquals(MINIMAL_LEAF_JSON, MAPPER.writeValueAsString(dto));
    assertValid(dto.isValid(), dto);
    assertEquals(leaf, leafOf(dto));
  }

  @Test
  void deserialize_when_fullLeafJson_then_roundTripAndValuesUnchanged() throws Exception {
    final NestedOneOfOuterDto oneOf = MAPPER.readValue(FULL_LEAF_JSON, NestedOneOfOuterDto.class);
    final NestedAnyOfOuterDto anyOf = MAPPER.readValue(FULL_LEAF_JSON, NestedAnyOfOuterDto.class);
    final NestedAllOfOuterDto allOf = MAPPER.readValue(FULL_LEAF_JSON, NestedAllOfOuterDto.class);

    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(oneOf));
    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(anyOf));
    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(allOf));
    assertValid(oneOf.isValid(), oneOf);
    assertValid(anyOf.isValid(), anyOf);
    assertValid(allOf.isValid(), allOf);
    assertEquals(fullLeaf(), leafOf(oneOf));
    assertEquals(List.of(fullLeaf()), leavesOf(anyOf));
    assertEquals(fullLeaf(), leafOf(allOf));
  }

  @Test
  void deserialize_when_nullTagsLeafJson_then_roundTripAndExplicitNullKept() throws Exception {
    final NestedOneOfOuterDto oneOf =
        MAPPER.readValue(NULL_TAGS_LEAF_JSON, NestedOneOfOuterDto.class);
    final NestedAllOfOuterDto allOf =
        MAPPER.readValue(NULL_TAGS_LEAF_JSON, NestedAllOfOuterDto.class);

    assertEquals(NULL_TAGS_LEAF_JSON, MAPPER.writeValueAsString(oneOf));
    assertEquals(NULL_TAGS_LEAF_JSON, MAPPER.writeValueAsString(allOf));
    assertEquals(minimalLeaf(Tristate.ofNull()), leafOf(oneOf));
    assertEquals(minimalLeaf(Tristate.ofNull()), leafOf(allOf));
  }

  @Test
  void deserialize_when_builtFromInnerDtoOfJson_then_sameAsDeserializedOuter() throws Exception {
    final NestedOneOfInnerDto inner = MAPPER.readValue(FULL_LEAF_JSON, NestedOneOfInnerDto.class);

    final NestedOneOfOuterDto dto =
        NestedOneOfOuterDto.builder().setNestedOneOfInnerDto(inner).build();

    assertEquals(MAPPER.readValue(FULL_LEAF_JSON, NestedOneOfOuterDto.class), dto);
    assertEquals(FULL_LEAF_JSON, MAPPER.writeValueAsString(dto));
  }

  private static void assertValid(boolean isValid, Object dto) {
    assertTrue(isValid);
    assertEquals(Set.of(), validate(dto));
  }

  private static NestedLeafDto fullLeaf() {
    final Map<String, Optional<String>> values = new LinkedHashMap<>();
    values.put("a", Optional.of("1"));
    values.put("b", Optional.empty());
    return NestedLeafDto.builder()
        .setType("NestedLeaf")
        .setKind(NestedLeafDto.KindEnum.Y)
        .setNickname("nick")
        .andAllOptionals()
        .setUsername(UserName.fromString("user"))
        .setValues_(values)
        .setTags_(Arrays.asList(Optional.of("t1"), Optional.empty()))
        .addAdditionalProperty("extra", "value")
        .build();
  }

  private static NestedLeafDto minimalLeaf(Tristate<List<String>> tags) {
    return NestedLeafDto.builder()
        .setType("NestedLeaf")
        .setKind(NestedLeafDto.KindEnum.X)
        .setNickname(Optional.empty())
        .andAllOptionals()
        .setUsername(Optional.empty())
        .setValues(Optional.empty())
        .setTags(tags)
        .build();
  }

  private static NestedOneOfInnerDto inner(NestedLeafDto leaf) {
    return NestedOneOfInnerDto.builder().setNestedLeafDto(leaf).build();
  }

  private static NestedLeafDto leafOf(NestedOneOfOuterDto dto) {
    return dto.foldOneOf(Issue438NestedCompositionTest::leafOf, other -> null);
  }

  private static List<NestedLeafDto> leavesOf(NestedAnyOfOuterDto dto) {
    return dto.foldAnyOf(Issue438NestedCompositionTest::leafOf, other -> null);
  }

  private static NestedLeafDto leafOf(NestedAllOfOuterDto dto) {
    return leafOf(dto.getNestedOneOfInnerDto());
  }

  private static NestedLeafDto leafOf(NestedOneOfInnerDto inner) {
    return inner.foldOneOf(leaf -> leaf, otherLeaf -> null);
  }
}
