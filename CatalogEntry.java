package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearPiece;

/** Un ítem del checklist ya clasificado. piece es nulo en Escudos y Curios. */
public record CatalogEntry(String id, String modId, String modName, GearSet set, GearPiece piece, String name) {
}
