package com.github.muehmar.gradle.openapi.issues.issue443;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The inline enums of the properties 'status' and 'Status' are both named StatusEnum after the
 * property, see issue #443. 'Status' is mapped to 'statusList', hence its enum is named after the
 * mapped name, i.e. StatusListEnum.
 */
class Issue443InlineEnumTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void readValue_when_bothProperties_then_mappedGetterReturnsTheRenamedEnum() throws Exception {
    final StatusDto dto =
        MAPPER.readValue(
            "{\"status\":\"active\",\"Status\":[\"inactive\",\"pending\"]}", StatusDto.class);

    assertEquals(Optional.of(StatusDto.StatusEnum.ACTIVE), dto.getStatusOpt());
    final List<StatusDto.StatusListEnum> statusList = dto.getStatusList();
    assertEquals(
        List.of(StatusDto.StatusListEnum.INACTIVE, StatusDto.StatusListEnum.PENDING), statusList);
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetter_then_specificationNamesAndValues()
      throws Exception {
    final StatusDto dto =
        StatusDto.builder()
            .setStatusList(List.of(StatusDto.StatusListEnum.PENDING))
            .andAllOptionals()
            .setStatus(StatusDto.StatusEnum.INACTIVE)
            .build();

    assertEquals(
        "{\"Status\":[\"pending\"],\"status\":\"inactive\"}", MAPPER.writeValueAsString(dto));
  }
}
