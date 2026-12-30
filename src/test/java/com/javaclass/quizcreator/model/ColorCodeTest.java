package com.javaclass.quizcreator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ColorCodeTest {

    @Test
    void acceptsSixDigitHexColors() {
        assertTrue(ColorCode.isValid("#1e88e5"));
        assertTrue(ColorCode.isValid("#FFFFFF"));
    }

    @Test
    void rejectsEverythingElse() {
        assertFalse(ColorCode.isValid(null));
        assertFalse(ColorCode.isValid(""));
        assertFalse(ColorCode.isValid("red"));
        assertFalse(ColorCode.isValid("#FFF"));
        assertFalse(ColorCode.isValid("#GGGGGG"));
        assertFalse(ColorCode.isValid("#112233; -fx-evil: 1"));
    }

    @Test
    void normalizeUpperCasesOrFallsBack() {
        assertEquals("#1E88E5", ColorCode.normalize("#1e88e5", null));
        assertNull(ColorCode.normalize("nope", null));
        assertEquals("#222222", ColorCode.normalize("nope", "#222222"));
    }

    @Test
    void chipColorDefaultsToNullAndIgnoresBadValues() {
        Chip chip = new Chip("c", "text", "");
        assertNull(chip.getColor());

        chip.setColor("#c62828");
        assertEquals("#C62828", chip.getColor());

        chip.setColor("javascript:alert(1)");
        assertNull(chip.getColor(), "a bad value means the default color");

        chip.setColor("#c62828");
        chip.setColor(null);
        assertNull(chip.getColor());
    }
}
