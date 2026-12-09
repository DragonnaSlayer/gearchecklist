package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressEntry;
import com.gearchecklist.domain.ProgressRules;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.StatusOrigin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChecklistFilterTest {

    private static final CatalogEntry IRON_SWORD = new CatalogEntry(
            "minecraft:iron_sword", "minecraft", "Minecraft",
            new GearSet(GearCategory.WEAPON, "iron"), GearPiece.SWORD, "Espada de hierro");
    private static final CatalogEntry IRON_HELMET = new CatalogEntry(
            "minecraft:iron_helmet", "minecraft", "Minecraft",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "Casco de hierro");
    private static final CatalogEntry NETHERITE_PICKAXE = new CatalogEntry(
            "minecraft:netherite_pickaxe", "minecraft", "Minecraft",
            new GearSet(GearCategory.TOOL, "netherite"), GearPiece.PICKAXE, "Pico de netherita");
    private static final CatalogEntry COPPER_AXE = new CatalogEntry(
            "tinkers:copper_axe", "tinkers", "Tinkers",
            new GearSet(GearCategory.TOOL, "copper"), GearPiece.AXE, "Hacha de cobre");

    private static final Catalog CATALOG = Catalog.of(List.of(IRON_SWORD, IRON_HELMET, NETHERITE_PICKAXE, COPPER_AXE));

    /* Catálogo para probar el orden: dos mods con nombres que no coinciden con sus ids. */
    private static final CatalogEntry ALPHA_XRAY = new CatalogEntry(
            "alpha:xray_sword", "alpha", "Zulu Mod",
            new GearSet(GearCategory.WEAPON, "gold"), GearPiece.SWORD, "Xray");
    private static final CatalogEntry ALPHA_YANKEE = new CatalogEntry(
            "alpha:yankee_boots", "alpha", "Zulu Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "Yankee");
    private static final CatalogEntry ZETA_BRAVO = new CatalogEntry(
            "zeta:bravo_helmet", "zeta", "Alpha Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "Bravo");
    private static final CatalogEntry ZETA_ALFA = new CatalogEntry(
            "zeta:alfa_boots", "zeta", "Alpha Mod",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.BOOTS, "Alfa");
    private static final Catalog SORT_CATALOG = Catalog.of(List.of(ALPHA_XRAY, ALPHA_YANKEE, ZETA_BRAVO, ZETA_ALFA));

    private static final Labels LABELS = new Labels(category -> category.name(), piece -> piece.name());

    private static ProgressStore store() {
        ProgressStore store = new ProgressStore();
        store.update("minecraft:iron_sword", p -> new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO));
        store.update("minecraft:netherite_pickaxe", ProgressRules::toggleExcluded);
        return store;
    }

    private static ProgressStore sortStore(String... obtainedIds) {
        ProgressStore store = new ProgressStore();
        for (String id : obtainedIds) {
            store.update(id, ProgressRules::toggleObtained);
        }
        return store;
    }

    private static ChecklistFilter.Options options(String query, boolean hideObtained, boolean hideExcluded,
                                                   Set<String> collapsed) {
        return new ChecklistFilter.Options(query, hideObtained, hideExcluded, collapsed,
                null, null, StatusView.ALL, SortMode.GAME_ORDER, LABELS);
    }

    private static ChecklistFilter.Options scoped(GearCategory category, GearPiece piece) {
        return new ChecklistFilter.Options("", false, false, Set.of(), category, piece,
                StatusView.ALL, SortMode.GAME_ORDER, LABELS);
    }

    private static ChecklistFilter.Options withStatus(StatusView view) {
        return new ChecklistFilter.Options("", false, false, Set.of(), null, null,
                view, SortMode.GAME_ORDER, LABELS);
    }

    private static ChecklistFilter.Options sorted(SortMode sort) {
        return new ChecklistFilter.Options("", false, false, Set.of(), null, null,
                StatusView.ALL, sort, LABELS);
    }

    private static List<String> itemIds(List<ChecklistRow> rows) {
        List<String> ids = new ArrayList<>();
        for (ChecklistRow row : rows) {
            if (row instanceof ChecklistRow.ItemRow item) {
                ids.add(item.entry().id());
            }
        }
        return ids;
    }

    private static List<String> modIds(List<ChecklistRow> rows) {
        List<String> ids = new ArrayList<>();
        for (ChecklistRow row : rows) {
            if (row instanceof ChecklistRow.ModHeader mod) {
                ids.add(mod.modId());
            }
        }
        return ids;
    }

    @Test
    void headersCountObtainedAgainstTotalWithoutExcluded() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("", false, false, Set.of()));

        ChecklistRow.ModHeader minecraft = (ChecklistRow.ModHeader) rows.get(0);
        assertEquals("minecraft", minecraft.modId());
        assertEquals(1, minecraft.obtained());
        assertEquals(2, minecraft.total());
    }

    @Test
    void searchShowsOnlyMatchingItemsAndTheirHeaders() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("cobre", false, false, Set.of()));

        assertEquals(List.of("tinkers:copper_axe"), itemIds(rows));
        assertEquals(3, rows.size());
        assertTrue(rows.get(0) instanceof ChecklistRow.ModHeader);
    }

    @Test
    void hideObtainedRemovesObtainedItems() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("", true, false, Set.of()));

        assertEquals(List.of("minecraft:iron_helmet", "minecraft:netherite_pickaxe", "tinkers:copper_axe"),
                itemIds(rows));
    }

    @Test
    void hideExcludedRemovesExcludedItemsAndEmptyModsDisappear() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("pico", false, true, Set.of()));

        assertTrue(rows.isEmpty());
    }

    @Test
    void collapsedModKeepsOnlyItsHeader() {
        Set<String> collapsed = Set.of(ChecklistFilter.modKey("minecraft"));
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("", false, false, collapsed));

        ChecklistRow.ModHeader minecraft = (ChecklistRow.ModHeader) rows.get(0);
        assertTrue(minecraft.collapsed());
        assertEquals(List.of("tinkers:copper_axe"), itemIds(rows));
    }

    @Test
    void collapsedModStaysCollapsedWhileSearching() {
        Set<String> collapsed = Set.of(ChecklistFilter.modKey("minecraft"));
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("casco", false, false, collapsed));

        ChecklistRow.ModHeader minecraft = (ChecklistRow.ModHeader) rows.get(0);
        assertTrue(minecraft.collapsed());
        assertTrue(itemIds(rows).isEmpty());
    }

    @Test
    void collapsedSetStaysCollapsedWhileSearching() {
        Set<String> collapsed = Set.of(ChecklistFilter.setKey("minecraft", new GearSet(GearCategory.ARMOR, "iron")));
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("casco", false, false, collapsed));

        ChecklistRow.SetHeader armor = (ChecklistRow.SetHeader) rows.get(1);
        assertTrue(armor.collapsed());
        assertTrue(itemIds(rows).isEmpty());
    }

    @Test
    void collapsedSetHidesOnlyThatSet() {
        Set<String> collapsed = Set.of(ChecklistFilter.setKey("minecraft", new GearSet(GearCategory.WEAPON, "iron")));
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("", false, false, collapsed));

        assertEquals(List.of("minecraft:iron_helmet", "minecraft:netherite_pickaxe", "tinkers:copper_axe"),
                itemIds(rows));
    }

    @Test
    void categoryFilterKeepsOnlyThatCategory() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), scoped(GearCategory.TOOL, null));

        assertEquals(List.of("minecraft:netherite_pickaxe", "tinkers:copper_axe"), itemIds(rows));
    }

    @Test
    void pieceFilterKeepsOnlyThatPiece() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), scoped(GearCategory.WEAPON, GearPiece.SWORD));

        assertEquals(List.of("minecraft:iron_sword"), itemIds(rows));
    }

    @Test
    void setHeaderCarriesVisibleIdsForTheSectionButton() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), scoped(GearCategory.WEAPON, null));

        ChecklistRow.SetHeader set = (ChecklistRow.SetHeader) rows.get(1);
        assertEquals(List.of("minecraft:iron_sword"), set.visibleIds());
    }

    @Test
    void visibleIdsRespectTheActivePieceFilter() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), scoped(GearCategory.ARMOR, GearPiece.BOOTS));

        assertTrue(rows.isEmpty());
    }

    @Test
    void statusObtainedShowsOnlyObtainedItems() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), withStatus(StatusView.OBTAINED));

        assertEquals(List.of("minecraft:iron_sword"), itemIds(rows));
    }

    @Test
    void statusExcludedShowsOnlyExcludedItems() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), withStatus(StatusView.EXCLUDED));

        assertEquals(List.of("minecraft:netherite_pickaxe"), itemIds(rows));
    }

    @Test
    void statusPendingShowsOnlyPendingItems() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), withStatus(StatusView.PENDING));

        assertEquals(List.of("minecraft:iron_helmet", "tinkers:copper_axe"), itemIds(rows));
    }

    @Test
    void modPrefixKeepsOnlyThatMod() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("@tinkers", false, false, Set.of()));

        assertEquals(List.of("tinkers:copper_axe"), itemIds(rows));
    }

    @Test
    void setPrefixKeepsMatchingMaterial() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("#iron", false, false, Set.of()));

        assertEquals(List.of("minecraft:iron_helmet", "minecraft:iron_sword"), itemIds(rows));
    }

    @Test
    void categoryPrefixKeepsThatCategory() {
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("$tool", false, false, Set.of()));

        assertEquals(List.of("minecraft:netherite_pickaxe", "tinkers:copper_axe"), itemIds(rows));
    }

    @Test
    void gameOrderKeepsTheCatalogOrder() {
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, sortStore(), sorted(SortMode.GAME_ORDER));

        assertEquals(List.of("alpha", "zeta"), modIds(rows));
        assertEquals(List.of("alpha:yankee_boots", "alpha:xray_sword", "zeta:bravo_helmet", "zeta:alfa_boots"),
                itemIds(rows));
    }

    @Test
    void alphabeticalSortsModsByName() {
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, sortStore(), sorted(SortMode.ALPHABETICAL));

        assertEquals(List.of("zeta", "alpha"), modIds(rows));
    }

    @Test
    void alphabeticalSortsItemsInsideSetsByName() {
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, sortStore(), sorted(SortMode.ALPHABETICAL));

        assertEquals(List.of("zeta:alfa_boots", "zeta:bravo_helmet", "alpha:yankee_boots", "alpha:xray_sword"),
                itemIds(rows));
    }

    @Test
    void alphabeticalDescReversesModsSetsAndItems() {
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, sortStore(), sorted(SortMode.ALPHABETICAL_DESC));

        assertEquals(List.of("alpha", "zeta"), modIds(rows));
        assertEquals(List.of("alpha:xray_sword", "alpha:yankee_boots", "zeta:bravo_helmet", "zeta:alfa_boots"),
                itemIds(rows));
    }

    @Test
    void percentHighFirstPutsTheMostCompleteModFirst() {
        ProgressStore store = sortStore("zeta:bravo_helmet", "zeta:alfa_boots");
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, store, sorted(SortMode.PERCENT_HIGH));

        assertEquals(List.of("zeta", "alpha"), modIds(rows));
    }

    @Test
    void percentLowFirstPutsTheLeastCompleteModFirst() {
        ProgressStore store = sortStore("zeta:bravo_helmet", "zeta:alfa_boots");
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, store, sorted(SortMode.PERCENT_LOW));

        assertEquals(List.of("alpha", "zeta"), modIds(rows));
    }

    @Test
    void mostPendingFirstPutsTheModWithMostRemainingItemsFirst() {
        ProgressStore store = sortStore("alpha:yankee_boots", "alpha:xray_sword");
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, store, sorted(SortMode.MOST_PENDING));

        assertEquals(List.of("zeta", "alpha"), modIds(rows));
    }

    @Test
    void percentSortsSetsInsideAMod() {
        ProgressStore store = sortStore("alpha:xray_sword");
        List<ChecklistRow> rows = ChecklistFilter.build(SORT_CATALOG, store, sorted(SortMode.PERCENT_HIGH));

        ChecklistRow.SetHeader firstSet = (ChecklistRow.SetHeader) rows.get(1);
        assertEquals(GearCategory.WEAPON, firstSet.set().category());
    }
}
