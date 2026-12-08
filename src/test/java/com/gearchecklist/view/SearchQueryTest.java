package com.gearchecklist.view;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchQueryTest {

    private static final CatalogEntry HELMET = new CatalogEntry(
            "minecraft:iron_helmet", "minecraft", "Minecraft",
            new GearSet(GearCategory.ARMOR, "iron"), GearPiece.HELMET, "Casco de hierro");

    private static final Labels LABELS = new Labels(
            category -> category == GearCategory.ARMOR ? "Armaduras" : category.name(),
            piece -> piece == GearPiece.HELMET ? "Cascos" : piece.name());

    @Test
    void plainTextMatchesOnlyTheItemName() {
        assertTrue(SearchQuery.parse("casco").matches(HELMET, LABELS));
        assertFalse(SearchQuery.parse("helmet").matches(HELMET, LABELS));
    }

    @Test
    void modPrefixMatchesNameOrId() {
        assertTrue(SearchQuery.parse("@minecraft").matches(HELMET, LABELS));
        assertFalse(SearchQuery.parse("@tinkers").matches(HELMET, LABELS));
    }

    @Test
    void setPrefixMatchesMaterial() {
        assertTrue(SearchQuery.parse("#iron").matches(HELMET, LABELS));
        assertFalse(SearchQuery.parse("#gold").matches(HELMET, LABELS));
    }

    @Test
    void categoryPrefixMatchesCategoryOrPieceLabels() {
        assertTrue(SearchQuery.parse("$armaduras").matches(HELMET, LABELS));
        assertTrue(SearchQuery.parse("$cascos").matches(HELMET, LABELS));
        assertFalse(SearchQuery.parse("$espadas").matches(HELMET, LABELS));
    }

    @Test
    void termsAreCombinedWithAnd() {
        assertTrue(SearchQuery.parse("@minecraft #iron $cascos").matches(HELMET, LABELS));
        assertFalse(SearchQuery.parse("@minecraft #gold").matches(HELMET, LABELS));
    }

    @Test
    void emptyPrefixesAndBlankQueriesAreIgnored() {
        assertTrue(SearchQuery.parse("@").isEmpty());
        assertTrue(SearchQuery.parse("#").isEmpty());
        assertTrue(SearchQuery.parse("   ").isEmpty());
        assertTrue(SearchQuery.parse(null).isEmpty());
    }

    @Test
    void accentsAreIgnored() {
        assertTrue(SearchQuery.parse("CÁSCO").matches(HELMET, LABELS));
    }
}
