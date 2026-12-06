package com.gearchecklist.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextNormalizerTest {

    @Test
    void normalizeLowercasesAndStripsAccents() {
        assertEquals("nandu", TextNormalizer.normalize("Ñandú"));
        assertEquals("casco", TextNormalizer.normalize("CÁSCO"));
    }

    @Test
    void emptyQueryMatchesEverything() {
        assertTrue(TextNormalizer.matches("", "cualquier cosa"));
        assertTrue(TextNormalizer.matches("   ", "cualquier cosa"));
    }

    @Test
    void everyWordOfTheQueryMustAppear() {
        assertTrue(TextNormalizer.matches("iron helmet", "Iron Helmet"));
        assertFalse(TextNormalizer.matches("iron netherite", "Iron Helmet"));
    }

    @Test
    void matchingIgnoresAccents() {
        assertTrue(TextNormalizer.matches("casco", "Cásco de hierro"));
    }

    @Test
    void nullFieldsAreSafe() {
        assertFalse(TextNormalizer.matches("x", (String) null));
    }
}
