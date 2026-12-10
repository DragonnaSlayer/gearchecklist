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

class ObtainedTrackerTest {

    private static final CatalogEntry A = new CatalogEntry("m:a", "m", "Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "A");
    private static final CatalogEntry B = new CatalogEntry("m:b", "m", "Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "B");
    private static final Catalog CATALOG = Catalog.of(List.of(A, B));

    @Test
    void primeAnnouncesNothing() {
        ProgressStore store = new ProgressStore();
        store.update("m:a", ProgressRules::toggleObtained);
        ObtainedTracker tracker = new ObtainedTracker();

        tracker.prime(CATALOG, store);

        assertTrue(tracker.poll(CATALOG, store).isEmpty());
    }

    @Test
    void newlyObtainedItemIsReportedOnlyOnce() {
        ProgressStore store = new ProgressStore();
        ObtainedTracker tracker = new ObtainedTracker();
        tracker.prime(CATALOG, store);

        store.update("m:a", ProgressRules::toggleObtained);
        List<ObtainedTracker.Obtained> fresh = tracker.poll(CATALOG, store);

        assertEquals(1, fresh.size());
        assertEquals("m:a", fresh.get(0).itemId());
        assertTrue(tracker.poll(CATALOG, store).isEmpty());
    }

    @Test
    void itemObtainedAgainAfterBeingUndoneIsReportedAgain() {
        ProgressStore store = new ProgressStore();
        ObtainedTracker tracker = new ObtainedTracker();
        tracker.prime(CATALOG, store);
        store.update("m:a", ProgressRules::toggleObtained);
        tracker.poll(CATALOG, store);

        store.update("m:a", ProgressRules::toggleObtained);
        assertTrue(tracker.poll(CATALOG, store).isEmpty());

        store.update("m:a", ProgressRules::toggleObtained);
        assertEquals(1, tracker.poll(CATALOG, store).size());
    }

    @Test
    void excludedItemThatBecomesObtainedIsReported() {
        ProgressStore store = new ProgressStore();
        ObtainedTracker tracker = new ObtainedTracker();
        store.update("m:b", ProgressRules::toggleExcluded);
        tracker.prime(CATALOG, store);

        store.update("m:b", ProgressRules::toggleObtained);
        List<ObtainedTracker.Obtained> fresh = tracker.poll(CATALOG, store);

        assertEquals(1, fresh.size());
        assertEquals("m:b", fresh.get(0).itemId());
    }
}
