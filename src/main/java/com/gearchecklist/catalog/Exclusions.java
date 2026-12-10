package com.gearchecklist.catalog;

import java.util.Set;

/** Exclusiones que configura el jugador: por id de ítem o por id de mod. Pura. */
public final class Exclusions {

    private Exclusions() {
    }

    public static boolean isExcluded(String itemId, String modId, Set<String> excludedItems, Set<String> excludedMods) {
        return excludedItems.contains(itemId) || excludedMods.contains(modId);
    }
}
