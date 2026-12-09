package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProgressTimeTest {

    @Test
    void obtainingStoresTheCurrentTime() {
        long[] now = {1000L};
        ProgressStore store = new ProgressStore(() -> now[0]);
        store.update("a", ProgressRules::toggleObtained);

        assertEquals(Long.valueOf(1000L), store.get("a").obtainedAt());
    }

    @Test
    void changingOriginKeepsTheOriginalTime() {
        long[] now = {1000L};
        ProgressStore store = new ProgressStore(() -> now[0]);
        store.update("a", p -> new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO));
        now[0] = 2000L;
        store.update("a", ProgressRules::markObtained);

        assertEquals(Long.valueOf(1000L), store.get("a").obtainedAt());
    }

    @Test
    void unobtainingClearsTheTime() {
        long[] now = {1000L};
        ProgressStore store = new ProgressStore(() -> now[0]);
        store.update("a", ProgressRules::toggleObtained);
        store.update("a", ProgressRules::toggleObtained);

        assertNull(store.get("a").obtainedAt());
    }

    @Test
    void obtainingAgainGetsANewTime() {
        long[] now = {1000L};
        ProgressStore store = new ProgressStore(() -> now[0]);
        store.update("a", ProgressRules::toggleObtained);
        store.update("a", ProgressRules::toggleObtained);
        now[0] = 3000L;
        store.update("a", ProgressRules::toggleObtained);

        assertEquals(Long.valueOf(3000L), store.get("a").obtainedAt());
    }

    @Test
    void equalityIgnoresTheTime() {
        ProgressStore store = new ProgressStore(() -> 5000L);
        store.update("a", ProgressRules::toggleObtained);

        assertEquals(new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.MANUAL), store.get("a"));
    }
}
