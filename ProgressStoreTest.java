package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressStoreTest {

    @Test
    void updateReportsChangeOnlyWhenTheStateActuallyChanges() {
        ProgressStore store = new ProgressStore();
        assertTrue(store.update("a", ProgressRules::toggleObtained));
        assertFalse(store.update("a", p -> p));
    }

    @Test
    void resultingDefaultRemovesTheEntryFromPersistence() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleObtained);
        store.update("a", p -> ProgressRules.resetToAuto());

        assertEquals(ProgressEntry.DEFAULT, store.get("a"));
        assertTrue(store.persistable().isEmpty());
    }

    @Test
    void dirtyFlagIsSetByChangesAndClearedByMarkClean() {
        ProgressStore store = new ProgressStore();
        assertFalse(store.isDirty());

        store.update("a", ProgressRules::toggleExcluded);
        assertTrue(store.isDirty());

        store.markClean();
        assertFalse(store.isDirty());
    }

    @Test
    void loadDropsDefaultsAndDoesNotMarkDirty() {
        ProgressStore store = new ProgressStore();
        ProgressEntry obtainedAuto = new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO);
        store.load(Map.of("a", ProgressEntry.DEFAULT, "b", obtainedAuto));

        assertFalse(store.isDirty());
        assertEquals(Map.of("b", obtainedAuto), store.persistable());
    }

    @Test
    void revisionGrowsOnEveryChange() {
        ProgressStore store = new ProgressStore();
        long before = store.revision();
        store.update("a", ProgressRules::toggleObtained);
        assertTrue(store.revision() > before);
    }
}
