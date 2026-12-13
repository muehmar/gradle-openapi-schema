package com.github.muehmar.gradle.openapi.issues.issue443;

import static com.github.muehmar.gradle.openapi.util.ValidationUtil.validate;
import static com.github.muehmar.gradle.openapi.util.ViolationFormatter.formatViolations;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.muehmar.gradle.openapi.util.JsonMapper;
import com.github.muehmar.gradle.openapi.util.MapperFactory;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The oneOf 'Pet' with the discriminator 'type', which is mapped to the Java name 'kind' in every
 * member dto, see issue #443. The discriminator is still read from and written to the JSON key
 * 'type'.
 */
class Issue443DiscriminatorTest {
  private static final JsonMapper MAPPER = MapperFactory.jsonMapper();

  @Test
  void foldOneOf_when_catJson_then_catDtoWithTheDiscriminatorAsKind() throws Exception {
    final PetDto dto = MAPPER.readValue("{\"type\":\"Cat\",\"name\":\"Tom\"}", PetDto.class);

    final String result =
        dto.foldOneOf(
            cat -> cat.getKind() + ":" + cat.getName(),
            dog -> dog.getKind() + ":" + dog.getBarks());

    assertEquals("Cat:Tom", result);
  }

  @Test
  void foldOneOf_when_dogJson_then_dogDtoWithTheDiscriminatorAsKind() throws Exception {
    final PetDto dto = MAPPER.readValue("{\"type\":\"Dog\",\"barks\":true}", PetDto.class);

    final String result =
        dto.foldOneOf(
            cat -> cat.getKind() + ":" + cat.getName(),
            dog -> dog.getKind() + ":" + dog.getBarks());

    assertEquals("Dog:true", result);
  }

  @Test
  void foldOneOf_when_discriminatorSaysDogButMatchesCat_then_onInvalid() throws Exception {
    final PetDto dto = MAPPER.readValue("{\"type\":\"Dog\",\"name\":\"Tom\"}", PetDto.class);

    final String result = dto.foldOneOf(cat -> "cat", dog -> "dog", () -> "invalid");

    assertEquals("invalid", result);
  }

  @Test
  void writeValueAsString_when_setCatDto_then_discriminatorOverwrittenBySchemaName()
      throws Exception {
    final CatDto catDto = CatDto.builder().setKind("ignored").setName("Tom").build();

    final PetDto dto = PetDto.builder().setCatDto(catDto).build();

    assertEquals("{\"name\":\"Tom\",\"type\":\"Cat\"}", MAPPER.writeValueAsString(dto));
  }

  @Test
  void writeValueAsString_when_catDtoWithKind_then_kindWrittenAsType() throws Exception {
    final CatDto catDto = CatDto.builder().setKind("Cat").setName("Tom").build().withKind("Kitty");

    assertEquals("{\"name\":\"Tom\",\"type\":\"Kitty\"}", MAPPER.writeValueAsString(catDto));
  }

  @Test
  void validate_when_validCat_then_noViolations() throws Exception {
    final PetDto dto = MAPPER.readValue("{\"type\":\"Cat\",\"name\":\"Tom\"}", PetDto.class);

    assertEquals(Collections.emptyList(), formatViolations(validate(dto)));
    assertTrue(dto.isValid());
  }

  @Test
  void validate_when_discriminatorMissing_then_violationOnTheMappedName() throws Exception {
    final PetDto dto = MAPPER.readValue("{\"name\":\"Tom\",\"barks\":true}", PetDto.class);

    assertEquals(
        List.of(
            "invalidOneOf[Cat].kind_ -> must not be null",
            "invalidOneOf[Dog].kind_ -> must not be null",
            "validAgainstNoOneOfSchema -> Is not valid against one of the schemas [Cat, Dog]",
            "validAgainstTheCorrectOneOfSchema -> Not valid against the schema described by the oneOf-discriminator"),
        formatViolations(validate(dto)));
    assertFalse(dto.isValid());
  }
}
