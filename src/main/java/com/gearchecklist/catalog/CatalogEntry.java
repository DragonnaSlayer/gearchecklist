package com.gearchecklist.catalog;

/** Un ítem del checklist ya clasificado. */
public record CatalogEntry(String id, String modId, String modName, GearSet set, String name) {
}
