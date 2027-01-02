package com.github.muehmar.gradle.openapi.issues.issue266;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Issue 266: the string-backed representation of an enum extends into nested containers, i.e. it is
 * converted from and to the enum on every level of the nesting.
 */
class Issue266NestedEnumArrayTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  private static final String REQUIRED_JSON = "{\"cells\":[[\"empty\"]],\"nullableCells\":null}";

  private static BoardDto board(String property, String value) throws Exception {
    return MAPPER.readValue(
        "{\"cells\":[[\"empty\"]],\"nullableCells\":null,\"" + property + "\":" + value + "}",
        BoardDto.class);
  }

  @Test
  void requiredCells_when_deserializedAndSerialized_then_enumsReturnedAndRoundTrips()
      throws Exception {
    final BoardDto dto = MAPPER.readValue(REQUIRED_JSON, BoardDto.class);

    final List<List<BoardDto.CellsEnum>> cells = dto.getCells();

    assertEquals(singletonList(singletonList(BoardDto.CellsEnum.EMPTY)), cells);
    assertEquals(Optional.empty(), dto.getNullableCellsOpt());
    assertTrue(dto.isValid());
    assertEquals(0, validate(dto).size());
    assertEquals(REQUIRED_JSON, MAPPER.writeValueAsString(dto));
  }

  @Test
  void builder_when_allPropertiesSet_then_sameValuesReturnedAndValid() {
    final List<List<BoardDto.NullableCellsEnum>> nullableCells =
        singletonList(asList(BoardDto.NullableCellsEnum.TAKEN, BoardDto.NullableCellsEnum.EMPTY));
    final List<List<BoardDto.OptionalCellsEnum>> optionalCells =
        singletonList(singletonList(BoardDto.OptionalCellsEnum.TAKEN));
    final List<List<BoardDto.OptionalNullableCellsEnum>> optionalNullableCells =
        singletonList(singletonList(BoardDto.OptionalNullableCellsEnum.TAKEN));
    final List<List<List<BoardDto.CubeEnum>>> cube =
        singletonList(
            asList(
                singletonList(BoardDto.CubeEnum.TAKEN),
                Collections.<BoardDto.CubeEnum>emptyList()));
    final Set<List<BoardDto.UniqueCellsEnum>> uniqueCells =
        Collections.singleton(singletonList(BoardDto.UniqueCellsEnum.TAKEN));

    final BoardDto dto =
        BoardDto.fullBoardDtoBuilder()
            .setCells(singletonList(singletonList(BoardDto.CellsEnum.TAKEN)))
            .setNullableCells(nullableCells)
            .setOptionalCells(optionalCells)
            .setOptionalNullableCells(optionalNullableCells)
            .setCube(cube)
            .setUniqueCells(uniqueCells)
            .setNullableRows(Optional.empty())
            .build();

    assertEquals(singletonList(singletonList(BoardDto.CellsEnum.TAKEN)), dto.getCells());
    assertEquals(Optional.of(nullableCells), dto.getNullableCellsOpt());
    assertEquals(Optional.of(optionalCells), dto.getOptionalCellsOpt());
    assertEquals(
        optionalNullableCells,
        dto.getOptionalNullableCellsTristate()
            .onValue(v -> v)
            .onNull(() -> null)
            .onAbsent(() -> null));
    assertEquals(Optional.of(cube), dto.getCubeOpt());
    assertEquals(Optional.of(uniqueCells), dto.getUniqueCellsOpt());
    assertTrue(dto.isValid());
    assertEquals(0, validate(dto).size());
  }

  @Test
  void wither_when_newCells_then_cellsChanged() throws Exception {
    final BoardDto dto = MAPPER.readValue(REQUIRED_JSON, BoardDto.class);

    final BoardDto changed =
        dto.withCells(singletonList(singletonList(BoardDto.CellsEnum.TAKEN)))
            .withOptionalCells(singletonList(singletonList(BoardDto.OptionalCellsEnum.EMPTY)));

    assertEquals(
        "{\"cells\":[[\"taken\"]],\"nullableCells\":null,\"optionalCells\":[[\"empty\"]]}",
        MAPPER.writeValueAsString(changed));
  }

  @Test
  void nullableRows_when_nullRow_then_nullRowRoundTrips() throws Exception {
    final BoardDto dto = board("nullableRows", "[null,[\"taken\"]]");

    assertEquals(
        "{\"cells\":[[\"empty\"]],\"nullableCells\":null,\"nullableRows\":[null,[\"taken\"]]}",
        MAPPER.writeValueAsString(dto));
    assertEquals(
        Optional.of(
            asList(Optional.empty(), Optional.of(singletonList(BoardDto.NullableRowsEnum.TAKEN)))),
        dto.getNullableRowsOpt());
  }

  @Test
  void cells_when_outOfRangeValue_then_violationAndRoundTripsAndGetterThrows() throws Exception {
    final String json = "{\"cells\":[[\"empty\",\"lost\"]],\"nullableCells\":null}";
    final BoardDto dto = MAPPER.readValue(json, BoardDto.class);

    assertEquals(
        singletonList("cells_[0].<list element>[1].<list element> -> must match \"empty|taken\""),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
    assertEquals(json, MAPPER.writeValueAsString(dto));
    assertThrows(IllegalArgumentException.class, dto::getCells);
  }

  @Test
  void arrayDto_when_nestedEnums_then_roundTripsAndValidated() throws Exception {
    final BoardArrayDto dto = MAPPER.readValue("[[\"empty\"],[\"taken\"]]", BoardArrayDto.class);

    assertEquals(BoardArrayDto.fromItems(dto.getItems()), dto);
    assertTrue(dto.isValid());
    assertEquals("[[\"empty\"],[\"taken\"]]", MAPPER.writeValueAsString(dto));
    assertFalse(MAPPER.readValue("[[\"lost\"]]", BoardArrayDto.class).isValid());
  }
}
