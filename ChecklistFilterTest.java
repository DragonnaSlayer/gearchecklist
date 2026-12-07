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

    private static final Labels LABELS = new Labels(category -> category.name(), piece -> piece.name());

    private static ProgressStore store() {
        ProgressStore store = new ProgressStore();
        store.update("minecraft:iron_sword", p -> new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO));
        store.update("minecraft:netherite_pickaxe", ProgressRules::toggleExcluded);
        return store;
    }

    private static ChecklistFilter.Options options(String query, boolean hideObtained, boolean hideExcluded,
                                                   Set<String> collapsed) {
        return new ChecklistFilter.Options(query, hideObtained, hideExcluded, collapsed,
                null, null, StatusView.ALL, LABELS);
    }

    private static ChecklistFilter.Options scoped(GearCategory category, GearPiece piece) {
        return new ChecklistFilter.Options("", false, false, Set.of(), category, piece, StatusView.ALL, LABELS);
    }

    private static ChecklistFilter.Options withStatus(StatusView view) {
        return new ChecklistFilter.Options("", false, false, Set.of(), null, null, view, LABELS);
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
    void searchIgnoresCollapsedState() {
        Set<String> collapsed = Set.of(ChecklistFilter.modKey("minecraft"));
        List<ChecklistRow> rows = ChecklistFilter.build(CATALOG, store(), options("casco", false, false, collapsed));

        assertEquals(List.of("minecraft:iron_helmet"), itemIds(rows));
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
}
