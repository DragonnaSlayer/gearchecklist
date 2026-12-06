package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AutoDetectionTest {

    @Test
    void marksPresentCatalogItemsOnlyAndCountsThem() {
        ProgressStore store = new ProgressStore();
        int changed = AutoDetection.apply(store, Set.of("a", "b"), Set.of("a", "x"));

        assertEquals(1, changed);
        assertEquals(new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO), store.get("a"));
        assertEquals(ProgressEntry.DEFAULT, store.get("b"));
        assertEquals(ProgressEntry.DEFAULT, store.get("x"));
    }

    @Test
    void manualChoicesAreNeverOverwritten() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleObtained); // ✓ manual
        store.update("a", ProgressRules::toggleObtained); // …y lo desmarco: PENDING manual
        store.update("b", ProgressRules::toggleExcluded); // ✗ manual

        int changed = AutoDetection.apply(store, Set.of("a", "b"), Set.of("a", "b"));

        assertEquals(0, changed);
        assertEquals(ItemStatus.PENDING, store.get("a").status());
        assertEquals(ItemStatus.EXCLUDED, store.get("b").status());
    }

    @Test
    void obtainedItemsStayObtainedWhenTheyLeaveTheInventory() {
        ProgressStore store = new ProgressStore();
        AutoDetection.apply(store, Set.of("a"), Set.of("a"));
        AutoDetection.apply(store, Set.of("a"), Set.of());

        assertEquals(ItemStatus.OBTAINED, store.get("a").status());
    }

    @Test
    void resetToAutoIsReevaluatedOnTheNextScan() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleExcluded);
        store.update("a", p -> ProgressRules.resetToAuto());

        AutoDetection.apply(store, Set.of("a"), Set.of("a"));

        assertEquals(new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO), store.get("a"));
    }
}
