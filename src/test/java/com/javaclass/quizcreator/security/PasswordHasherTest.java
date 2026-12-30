package com.javaclass.quizcreator.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void rightPasswordMatchesAndWrongOneDoesNot() {
        String stored = PasswordHasher.hash("correct horse".toCharArray());

        assertTrue(PasswordHasher.matches("correct horse".toCharArray(), stored));
        assertFalse(PasswordHasher.matches("correct hors".toCharArray(), stored));
    }

    @Test
    void theSamePasswordGivesDifferentHashes() {
        char[] password = "same".toCharArray();
        assertNotEquals(PasswordHasher.hash(password), PasswordHasher.hash(password));
    }

    @Test
    void theHashDoesNotContainThePassword() {
        assertFalse(PasswordHasher.hash("hunter2".toCharArray()).contains("hunter2"));
    }

    @Test
    void malformedStoredValuesNeverMatch() {
        char[] password = "x".toCharArray();
        assertFalse(PasswordHasher.matches(password, null));
        assertFalse(PasswordHasher.matches(password, ""));
        assertFalse(PasswordHasher.matches(password, "nonsense"));
        assertFalse(PasswordHasher.matches(password, "abc:def:ghi"));
        assertFalse(PasswordHasher.matches(password, "999999999:AAAA:AAAA"));
    }

    @Test
    void anEmptyPasswordNeverMatchesARealOne() {
        String stored = PasswordHasher.hash("real".toCharArray());
        assertFalse(PasswordHasher.matches(new char[0], stored));
    }
}
