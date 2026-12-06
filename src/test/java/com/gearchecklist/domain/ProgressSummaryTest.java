package com.gearchecklist.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProgressSummaryTest {

    private static final double DELTA = 0.0001;

    @Test
    void excludedItemsAreRemovedFromTheTotal() {
        ProgressSummary s = ProgressSummary.of(
                List.of(ItemStatus.OBTAINED, ItemStatus.PENDING, ItemStatus.EXCLUDED, ItemStatus.EXCLUDED));

        assertEquals(1, s.obtained());
        assertEquals(2, s.total());
        assertEquals(2, s.excluded());
        assertEquals(50.0, s.percent(), DELTA);
    }

    @Test
    void emptyCatalogGivesZeroPercent() {
        assertEquals(0.0, ProgressSummary.of(List.of()).percent(), DELTA);
    }

    @Test
    void onlyExcludedGivesZeroTotalAndZeroPercentNotNaN() {
        ProgressSummary s = ProgressSummary.of(List.of(ItemStatus.EXCLUDED, ItemStatus.EXCLUDED));

        assertEquals(0, s.total());
        assertEquals(0.0, s.percent(), DELTA);
    }

    @Test
    void completeListGives100Percent() {
        ProgressSummary s = ProgressSummary.of(List.of(ItemStatus.OBTAINED, ItemStatus.OBTAINED));

        assertEquals(100.0, s.percent(), DELTA);
    }
}
