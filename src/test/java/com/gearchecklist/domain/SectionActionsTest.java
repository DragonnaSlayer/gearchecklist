package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SectionActionsTest {

    @Test
    void completeMarksNonExcludedItemsAsManualObtained() {
        ProgressStore store = new ProgressStore();
        store.update("a", p -> new ProgressEntry(ItemStatus.PENDING, StatusOrigin.NONE));
        store.update("b", ProgressRules::toggleExcluded);
        store.update("c", p -> new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO));

        int changed = SectionActions.complete(store, List.of("a", "b", "c"));

        assertEquals(2, changed);
        assertEquals(new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.MANUAL), store.get("a"));
        assertEquals(ItemStatus.EXCLUDED, store.get("b").status());
        assertEquals(new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.MANUAL), store.get("c"));
    }

    @Test
    void allObtainedIgnoresExcludedItems() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleObtained);
        store.update("b", ProgressRules::toggleExcluded);

        assertTrue(SectionActions.allObtained(store, List.of("a", "b")));
    }

    @Test
    void allObtainedIsFalseIfSomethingIsPending() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleObtained);

        assertFalse(SectionActions.allObtained(store, List.of("a", "b")));
    }

    @Test
    void allObtainedIsFalseWhenNothingIsCountable() {
        ProgressStore store = new ProgressStore();
        store.update("b", ProgressRules::toggleExcluded);

        assertFalse(SectionActions.allObtained(store, List.of("b")));
        assertFalse(SectionActions.allObtained(store, List.of()));
    }

    @Test
    void toggleCompletesThenUndoesAndKeepsExcludedAsIs() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleObtained);
        store.update("b", ProgressRules::toggleExcluded);
        List<String> ids = List.of("a", "b", "c");
        store.update("c", ProgressRules::toggleObtained);
        store.update("c", ProgressRules::toggleObtained);

        assertTrue(SectionActions.toggle(store, ids));
        assertEquals(ItemStatus.OBTAINED, store.get("c").status());
        assertEquals(ItemStatus.EXCLUDED, store.get("b").status());

        assertFalse(SectionActions.toggle(store, ids));
        assertEquals(new ProgressEntry(ItemStatus.PENDING, StatusOrigin.MANUAL), store.get("a"));
        assertEquals(new ProgressEntry(ItemStatus.PENDING, StatusOrigin.MANUAL), store.get("c"));
        assertEquals(ItemStatus.EXCLUDED, store.get("b").status());
    }

    @Test
    void undoOnlyTouchesObtainedItems() {
        ProgressStore store = new ProgressStore();
        store.update("a", ProgressRules::toggleExcluded);
        store.update("b", ProgressRules::toggleObtained);

        int changed = SectionActions.undo(store, List.of("a", "b"));

        assertEquals(1, changed);
        assertEquals(ItemStatus.EXCLUDED, store.get("a").status());
        assertEquals(ItemStatus.PENDING, store.get("b").status());
    }
}
