package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.domain.ProgressRules;
import com.gearchecklist.domain.ProgressStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverviewTest {

    private static final CatalogEntry ALPHA_XRAY = new CatalogEntry("alpha:xray_sword", "alpha", "Zulu Mod",
            new GearSet(GearCategory.WEAPON, "gold"), GearPiece.SWORD, "Xray");
    private static final CatalogEntry ALPHA_YANKEE = new CatalogEntry("alpha:yankee_boots", "alpha", "Zulu Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "Yankee");
    private static final CatalogEntry ZETA_BRAVO = new CatalogEntry("zeta:bravo_helmet", "zeta", "Alpha Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "Bravo");
    private static final CatalogEntry ZETA_ALFA = new CatalogEntry("zeta:alfa_boots", "zeta", "Alpha Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "Alfa");
    private static final Catalog CATALOG = Catalog.of(List.of(ALPHA_XRAY, ALPHA_YANKEE, ZETA_BRAVO, ZETA_ALFA));
    private static final Labels LABELS = new Labels(c -> c.name(), p -> p.name());

    private static ProgressStore store(String... obtained) {
        ProgressStore store = new ProgressStore();
        for (String id : obtained) {
            store.update(id, ProgressRules::toggleObtained);
        }
        return store;
    }

    private static ChecklistFilter.Options options(SortMode sort, boolean hideCompletedMods) {
        return new ChecklistFilter.Options("", false, false, Set.of(), null, null,
                StatusView.ALL, sort, hideCompletedMods, LABELS);
    }

    private static List<String> setCategoriesInTree(List<ChecklistRow> rows) {
        List<String> out = new ArrayList<>();
        for (ChecklistRow row : rows) {
            if (row instanceof ChecklistRow.SetHeader set) {
                out.add(set.set().category().name());
            }
        }
        return out;
    }

    @Test
    void overviewShowsOneRowPerModWithItsCounts() {
        ProgressStore store = store("zeta:bravo_helmet", "zeta:alfa_boots");
        List<ChecklistRow.ModHeader> mods = ChecklistFilter.overview(CATALOG, store, options(SortMode.GAME_ORDER, false));

        assertEquals(2, mods.size());
        assertEquals("zeta", mods.get(1).modId());
        assertEquals(2, mods.get(1).obtained());
        assertEquals(2, mods.get(1).total());
        assertEquals(0, mods.get(0).obtained());
    }

    @Test
    void hideCompletedModsRemovesCompletedModsFromOverview() {
        ProgressStore store = store("zeta:bravo_helmet", "zeta:alfa_boots");
        List<ChecklistRow.ModHeader> mods = ChecklistFilter.overview(CATALOG, store, options(SortMode.GAME_ORDER, true));

        assertEquals(1, mods.size());
        assertEquals("alpha", mods.get(0).modId());
    }

    @Test
    void hideCompletedModsRemovesCompletedModsFromTree() {
        ProgressStore store = store("zeta:bravo_helmet", "zeta:alfa_boots");
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store, options(SortMode.GAME_ORDER, true));

        assertTrue(rows.stream().noneMatch(r -> r instanceof ChecklistRow.ModHeader m && m.modId().equals("zeta")));
    }

    @Test
    void nearestPutsSetsWithFewestPendingFirstAndCompleteOnesLast() {
        ProgressStore store = store("alpha:yankee_boots");
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store, options(SortMode.NEAREST, false));

        assertEquals(List.of("WEAPON", "ARMOR"), setCategoriesInTree(rows).subList(0, 2));
    }
}
