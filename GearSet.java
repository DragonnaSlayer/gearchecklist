package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;

import java.util.Objects;

/**
 * Set de equipo: su categoría y, si se reconoce, su material o prefijo (por ejemplo "iron").
 * Sin material, el set es solo la categoría.
 */
public record GearSet(GearCategory category, String material) {

    public GearSet {
        Objects.requireNonNull(category, "category");
    }

    public boolean hasMaterial() {
        return material != null;
    }
}
