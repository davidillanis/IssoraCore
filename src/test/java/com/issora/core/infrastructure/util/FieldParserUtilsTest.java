package com.issora.core.infrastructure.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FieldParserUtilsTest {
    @Test
    void simpleParserTrimsAndDropsInteriorAndTrailingEmptyFields() {
        assertEquals(List.of("name", "email"),
                FieldParserUtils.parse(" name, ,email,, "));
        assertEquals(List.of("name", "name"), FieldParserUtils.parse("name,name"));
        assertEquals(List.of("name"), FieldParserUtils.parse(",name,"));
    }

    @Test
    void parserWithExclusionsKeepsTheSameNormalization() {
        assertEquals(List.of("name"),
                FieldParserUtils.parse("name,, email, ", " email "));
        assertThrows(IllegalArgumentException.class,
                () -> FieldParserUtils.parse("name, , ", "name"));
    }

    @Test
    void parserRejectsMissingOrEffectivelyEmptyFields() {
        assertThrows(IllegalArgumentException.class, () -> FieldParserUtils.parse(null));
        assertThrows(IllegalArgumentException.class, () -> FieldParserUtils.parse(""));
        assertThrows(IllegalArgumentException.class, () -> FieldParserUtils.parse(" , , "));
        assertThrows(IllegalArgumentException.class, () -> FieldParserUtils.parse(",,,"));
    }
}
