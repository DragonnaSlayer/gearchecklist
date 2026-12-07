package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CatalogTest {

    private static CatalogEntry entry(String id, String mod, GearCategory category, String material,
                                      GearPiece piece, String name) {
        return new CatalogEntry(id, mod, mod, new GearSet(category, material), piece, name);
    }

    @Test
    void duplicateIdsAreKeptOnce() {
        Catalog catalog = Catalog.of(List.of(
                entry("x:a", "x", GearCategory.ARMOR, "iron", GearPiece.HELMET, "A"),
                entry("x:a", "x", GearCategory.ARMOR, "iron", GearPiece.HELMET, "A")));

        assertEquals(1, catalog.size());
    }

    @Test
    void entriesAreSortedByModThenCategoryThenMaterialThenPiece() {
        Catalog catalog = Catalog.of(List.of(
                entry("minecraft:iron_sword", "minecraft", GearCategory.WEAPON, "iron", GearPiece.SWORD, "Espada de hierro"),
                entry("minecraft:iron_helmet", "minecraft", GearCategory.ARMOR, "iron", GearPiece.HELMET, "Casco de hierro"),
                entry("alpha:copper_axe", "alpha", GearCategory.TOOL, "copper", GearPiece.AXE, "Hacha de cobre")));

        assertEquals(List.of("alpha:copper_axe", "minecraft:iron_helmet", "minecraft:iron_sword"),
                catalog.entries().stream().map(CatalogEntry::id).toList());
    }

    @Test
    void groupsByModAndSetInPresentationOrder() {
        Catalog catalog = Catalog.of(List.of(
                entry("minecraft:iron_sword", "minecraft", GearCategory.WEAPON, "iron", GearPiece.SWORD, "Espada de hierro"),
                entry("minecraft:iron_helmet", "minecraft", GearCategory.ARMOR, "iron", GearPiece.HELMET, "Casco de hierro"),
                entry("alpha:copper_axe", "alpha", GearCategory.TOOL, "copper", GearPiece.AXE, "Hacha de cobre")));

        assertEquals(List.of("alpha", "minecraft"), List.copyOf(catalog.byMod().keySet()));
        assertEquals(1, catalog.byMod().get("minecraft").get(new GearSet(GearCategory.ARMOR, "iron")).size());
    }

    @Test
    void sameMaterialAcrossPiecesStaysInOneSet() {
        Catalog catalog = Catalog.of(List.of(
                entry("minecraft:iron_helmet", "minecraft", GearCategory.ARMOR, "iron", GearPiece.HELMET, "Casco"),
                entry("minecraft:iron_boots", "minecraft", GearCategory.ARMOR, "iron", GearPiece.BOOTS, "Botas")));

        assertEquals(1, catalog.byMod().get("minecraft").size());
        assertEquals(2, catalog.byMod().get("minecraft").get(new GearSet(GearCategory.ARMOR, "iron")).size());
    }
}
