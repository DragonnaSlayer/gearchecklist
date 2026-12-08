package com.gearchecklist.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortModeTest {

    @Test
    void nextCyclesThroughAllModesAndWraps() {
        assertEquals(SortMode.ALPHABETICAL, SortMode.GAME_ORDER.next());
        assertEquals(SortMode.NEAREST, SortMode.MOST_PENDING.next());
        assertEquals(SortMode.GAME_ORDER, SortMode.NEAREST.next());
    }

    @Test
    void previousCyclesBackwardsAndWraps() {
        assertEquals(SortMode.NEAREST, SortMode.GAME_ORDER.previous());
        assertEquals(SortMode.GAME_ORDER, SortMode.ALPHABETICAL.previous());
    }
}
