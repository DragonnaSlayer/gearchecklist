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

class NearCompletionTrackerTest {

    private static final CatalogEntry A = new CatalogEntry("m:a", "m", "Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "A");
    private static final CatalogEntry B = new CatalogEntry("m:b", "m", "Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "B");
    private static final CatalogEntry C = new CatalogEntry("m:c", "m", "Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.LEGGINGS, "C");
    private static final CatalogEntry LONE = new CatalogEntry("m:lone", "m", "Mod",
            new GearSet(GearCategory.TOOL, "wood"), GearPiece.AXE, "Lone");
    private static final Catalog SET_OF_THREE = Catalog.of(List.of(A, B, C));
    private static final Catalog WITH_LONE = Catalog.of(List.of(A, B, C, LONE));

    @Test
    void primeAnnouncesNothing() {
        ProgressStore store = new ProgressStore();
        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleObtained);
        NearCompletionTracker tracker = new NearCompletionTracker();

        tracker.prime(SET_OF_THREE, store);

        assertTrue(tracker.poll(SET_OF_THREE, store).isEmpty());
    }

    @Test
    void announcesWhenSetDropsToOnePending() {
        ProgressStore store = new ProgressStore();
        NearCompletionTracker tracker = new NearCompletionTracker();
        tracker.prime(SET_OF_THREE, store);

        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleObtained);
        List<NearCompletionTracker.Near> near = tracker.poll(SET_OF_THREE, store);

        assertEquals(1, near.size());
        assertEquals("m:c", near.get(0).pendingId());
        assertEquals("C", near.get(0).pendingName());
    }

    @Test
    void doesNotRepeatWhileItStaysAtOnePending() {
        ProgressStore store = new ProgressStore();
        NearCompletionTracker tracker = new NearCompletionTracker();
        tracker.prime(SET_OF_THREE, store);
        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleObtained);
        assertEquals(1, tracker.poll(SET_OF_THREE, store).size());

        store.update("m:c", p -> p);
        assertTrue(tracker.poll(SET_OF_THREE, store).isEmpty());
    }

    @Test
    void announcesAgainAfterItGoesBackUpAndDropsAgain() {
        ProgressStore store = new ProgressStore();
        NearCompletionTracker tracker = new NearCompletionTracker();
        tracker.prime(SET_OF_THREE, store);
        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleObtained);
        assertEquals(1, tracker.poll(SET_OF_THREE, store).size());

        store.update("m:a", ProgressRules::toggleObtained);
        assertTrue(tracker.poll(SET_OF_THREE, store).isEmpty());

        store.update("m:a", ProgressRules::toggleObtained);
        assertEquals(1, tracker.poll(SET_OF_THREE, store).size());
    }

    @Test
    void singleItemSetsAreIgnored() {
        ProgressStore store = new ProgressStore();
        NearCompletionTracker tracker = new NearCompletionTracker();
        tracker.prime(WITH_LONE, store);

        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleObtained);
        List<NearCompletionTracker.Near> near = tracker.poll(WITH_LONE, store);

        assertEquals(1, near.size());
        assertEquals("m:c", near.get(0).pendingId());
    }

    @Test
    void excludedItemsAreNotCounted() {
        ProgressStore store = new ProgressStore();
        NearCompletionTracker tracker = new NearCompletionTracker();
        tracker.prime(SET_OF_THREE, store);

        store.update("m:a", ProgressRules::toggleObtained);
        store.update("m:b", ProgressRules::toggleExcluded);
        List<NearCompletionTracker.Near> near = tracker.poll(SET_OF_THREE, store);

        assertEquals(1, near.size());
        assertEquals("m:c", near.get(0).pendingId());
    }
}
