package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.domain.ProgressRules;
import com.gearchecklist.domain.ProgressStore;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompletionTrackerTest {

    private static final CatalogEntry ALPHA_HELMET = new CatalogEntry(
            "alpha:iron_helmet", "alpha", "Alpha", new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "Casco");
    private static final CatalogEntry ALPHA_BOOTS = new CatalogEntry(
            "alpha:iron_boots", "alpha", "Alpha", new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "Botas");
    private static final CatalogEntry ALPHA_AXE = new CatalogEntry(
            "alpha:copper_axe", "alpha", "Alpha", new GearSet(GearCategory.TOOL, "copper"), GearPiece.AXE, "Hacha");

    private static final Catalog TWO_SETS = Catalog.of(List.of(ALPHA_HELMET, ALPHA_BOOTS, ALPHA_AXE));
    private static final Catalog ONE_SET = Catalog.of(List.of(ALPHA_HELMET, ALPHA_BOOTS));

    @Test
    void primeAnnouncesNothingForWhatWasAlreadyComplete() {
        ProgressStore store = new ProgressStore();
        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        store.update("alpha:iron_boots", ProgressRules::toggleObtained);
        CompletionTracker tracker = new CompletionTracker();

        tracker.prime(ONE_SET, store);

        assertTrue(tracker.poll(ONE_SET, store).isEmpty());
    }

    @Test
    void completingASetAnnouncesTheSetThenTheModWhenItIsTheWholeMod() {
        ProgressStore store = new ProgressStore();
        CompletionTracker tracker = new CompletionTracker();
        tracker.prime(ONE_SET, store);

        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        store.update("alpha:iron_boots", ProgressRules::toggleObtained);
        List<CompletionTracker.Completion> done = tracker.poll(ONE_SET, store);

        assertEquals(2, done.size());
        assertEquals(CompletionTracker.Kind.SET, done.get(0).kind());
        assertEquals("iron", done.get(0).material());
        assertEquals(CompletionTracker.Kind.MOD, done.get(1).kind());
        assertEquals("Alpha", done.get(1).modName());
    }

    @Test
    void modCompletesOnlyWhenEverySetDoes() {
        ProgressStore store = new ProgressStore();
        CompletionTracker tracker = new CompletionTracker();
        tracker.prime(TWO_SETS, store);

        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        store.update("alpha:iron_boots", ProgressRules::toggleObtained);
        List<CompletionTracker.Completion> afterIron = tracker.poll(TWO_SETS, store);
        assertEquals(1, afterIron.size());
        assertEquals(CompletionTracker.Kind.SET, afterIron.get(0).kind());

        store.update("alpha:copper_axe", ProgressRules::toggleObtained);
        List<CompletionTracker.Completion> afterCopper = tracker.poll(TWO_SETS, store);
        assertEquals(2, afterCopper.size());
        assertEquals(CompletionTracker.Kind.SET, afterCopper.get(0).kind());
        assertEquals(CompletionTracker.Kind.MOD, afterCopper.get(1).kind());
    }

    @Test
    void excludedItemsDoNotBlockCompletion() {
        ProgressStore store = new ProgressStore();
        CompletionTracker tracker = new CompletionTracker();
        tracker.prime(ONE_SET, store);

        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        store.update("alpha:iron_boots", ProgressRules::toggleExcluded);
        List<CompletionTracker.Completion> done = tracker.poll(ONE_SET, store);

        assertEquals(2, done.size());
    }

    @Test
    void eachCompletionIsAnnouncedOnceUntilItBreaksAndCompletesAgain() {
        ProgressStore store = new ProgressStore();
        CompletionTracker tracker = new CompletionTracker();
        tracker.prime(ONE_SET, store);
        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        store.update("alpha:iron_boots", ProgressRules::toggleObtained);
        assertEquals(2, tracker.poll(ONE_SET, store).size());

        assertTrue(tracker.poll(ONE_SET, store).isEmpty());

        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        assertTrue(tracker.poll(ONE_SET, store).isEmpty());

        store.update("alpha:iron_helmet", ProgressRules::toggleObtained);
        assertEquals(2, tracker.poll(ONE_SET, store).size());
    }
}
