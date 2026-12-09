package com.gearchecklist.view;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftabilityTest {

    @Test
    void craftableWhenEverySlotHasAMatchingItem() {
        List<Set<String>> slots = List.of(Set.of("planks"), Set.of("planks"), Set.of("stick"));
        assertTrue(Craftability.canCraft(slots, Map.of("planks", 2, "stick", 1)));
    }

    @Test
    void notCraftableWhenOneIngredientIsMissing() {
        List<Set<String>> slots = List.of(Set.of("planks"), Set.of("planks"), Set.of("stick"));
        assertFalse(Craftability.canCraft(slots, Map.of("planks", 1, "stick", 1)));
    }

    @Test
    void matchingDoesNotDependOnTheOrderOfIngredients() {
        // Un ingrediente admite "a" o "b"; el otro solo "a". Hay que dar "a" al segundo y "b" al primero.
        List<Set<String>> slots = List.of(Set.of("a", "b"), Set.of("a"));
        assertTrue(Craftability.canCraft(slots, Map.of("a", 1, "b", 1)));
    }

    @Test
    void itemsAreSpentByCount() {
        List<Set<String>> slots = List.of(Set.of("a"), Set.of("a"));
        assertFalse(Craftability.canCraft(slots, Map.of("a", 1)));
    }

    @Test
    void emptyRecipeIsNotCraftable() {
        assertFalse(Craftability.canCraft(List.of(), Map.of("a", 1)));
    }
}
