package com.gearchecklist.catalog;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExclusionsTest {

    @Test
    void excludedItemIsExcluded() {
        assertTrue(Exclusions.isExcluded("darkermagic:whisper_staff", "darkermagic",
                Set.of("darkermagic:whisper_staff"), Set.of()));
    }

    @Test
    void excludedModExcludesEveryItemOfThatMod() {
        assertTrue(Exclusions.isExcluded("jei:anything", "jei", Set.of(), Set.of("jei")));
    }

    @Test
    void otherItemsAreKept() {
        assertFalse(Exclusions.isExcluded("minecraft:iron_sword", "minecraft", Set.of("x:y"), Set.of("jei")));
    }
}
