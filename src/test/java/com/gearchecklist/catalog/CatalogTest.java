package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CatalogTest {

    private static CatalogEntry entry(String id, String mod, GearCategory category, String material, String name) {
        return new CatalogEntry(id, mod, mod, new GearSet(category, material), name);
    }

    @Test
    void duplicateIdsAreKeptOnce() {
        Catalog catalog = Catalog.of(List.of(
                entry("x:a", "x", GearCategory.ARMOR, "iron", "A"),
                entry("x:a", "x", GearCategory.ARMOR, "iron", "A")));

        assertEquals(1, catalog.size());
    }

    @Test
    void entriesAreSortedByModThenCategoryThenMaterialThenName() {
        Catalog catalog = Catalog.of(List.of(
                entry("minecraft:iron_sword", "minecraft", GearCategory.WEAPON, "iron", "Espada de hierro"),
                entry("minecraft:iron_helmet", "minecraft", GearCategory.ARMOR, "iron", "Casco de hierro"),
                entry("alpha:copper_axe", "alpha", GearCategory.TOOL, "copper", "Hacha de cobre")));

        assertEquals(List.of("alpha:copper_axe", "minecraft:iron_helmet", "minecraft:iron_sword"),
                catalog.entries().stream().map(CatalogEntry::id).toList());
    }

    @Test
    void groupsByModAndSetInPresentationOrder() {
        Catalog catalog = Catalog.of(List.of(
                entry("minecraft:iron_sword", "minecraft", GearCategory.WEAPON, "iron", "Espada de hierro"),
                entry("minecraft:iron_helmet", "minecraft", GearCategory.ARMOR, "iron", "Casco de hierro"),
                entry("alpha:copper_axe", "alpha", GearCategory.TOOL, "copper", "Hacha de cobre")));

        assertEquals(List.of("alpha", "minecraft"), List.copyOf(catalog.byMod().keySet()));
        assertEquals(1, catalog.byMod().get("minecraft").get(new GearSet(GearCategory.ARMOR, "iron")).size());
    }
}
