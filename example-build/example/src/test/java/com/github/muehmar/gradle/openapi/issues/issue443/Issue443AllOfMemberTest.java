package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import com.github.muehmar.openapi.util.Tristate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The property 'memberDto' yields getMemberDto(), which is also the getter of the allOf member
 * 'Member', see issue #443. The property is mapped to the Java name 'memberValue', the getter of
 * the member keeps its name.
 */
class Issue443AllOfMemberTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void readValue_when_propertyAndMember_then_bothAccessible() throws Exception {
    final MemberCollisionDto dto =
        MAPPER.readValue("{\"id\":\"id-1\",\"memberDto\":\"value\"}", MemberCollisionDto.class);

    assertEquals("value", dto.getMemberValue());
    assertEquals("id-1", dto.getId());
    final MemberDto memberDto = dto.getMemberDto();
    assertEquals("id-1", memberDto.getId());
    // The mapped property is passed to the member dto as additional property with its JSON name
    assertEquals(Tristate.ofValue("value"), memberDto.getAdditionalProperty("memberDto"));
    assertEquals(Tristate.ofAbsent(), memberDto.getAdditionalProperty("memberValue"));
  }

  @Test
  void writeValueAsString_when_builtWithMappedSetter_then_specificationNameAsKey()
      throws Exception {
    final MemberCollisionDto dto =
        MemberCollisionDto.builder().setId("id-1").setMemberValue("value").build();

    assertEquals("{\"id\":\"id-1\",\"memberDto\":\"value\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void writeValueAsString_when_builtFromMemberDto_then_specificationNameAsKey() throws Exception {
    final MemberCollisionDto dto =
        MemberCollisionDto.builder()
            .setMemberDto(MemberDto.builder().setId("id-1").build())
            .setMemberValue("value")
            .build();

    assertEquals("{\"id\":\"id-1\",\"memberDto\":\"value\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void withMemberValue_when_called_then_mappedPropertyChanged() throws Exception {
    final MemberCollisionDto dto =
        MemberCollisionDto.builder()
            .setId("id-1")
            .setMemberValue("value")
            .build()
            .withMemberValue("other");

    assertEquals("other", dto.getMemberValue());
    assertEquals("{\"id\":\"id-1\",\"memberDto\":\"other\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void validate_when_mappedRequiredPropertyMissing_then_violationOnTheMappedName()
      throws Exception {
    final MemberCollisionDto dto = MAPPER.readValue("{\"id\":\"id-1\"}", MemberCollisionDto.class);

    assertEquals(List.of("memberValue_ -> must not be null"), formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
