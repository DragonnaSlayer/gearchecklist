package com.gearchecklist.domain;

import java.util.Arrays;
import java.util.List;

/**
 * Tipo de pieza dentro de una categoría. Alimenta los sub-filtros:
 * Cascos, Pecheras, Pantalones, Botas, Espadas, Arcos…
 */
public enum GearPiece {
    HELMET(GearCategory.ARMOR),
    CHESTPLATE(GearCategory.ARMOR),
    LEGGINGS(GearCategory.ARMOR),
    BOOTS(GearCategory.ARMOR),
    ARMOR_OTHER(GearCategory.ARMOR),
    PICKAXE(GearCategory.TOOL),
    AXE(GearCategory.TOOL),
    SHOVEL(GearCategory.TOOL),
    HOE(GearCategory.TOOL),
    SHEARS(GearCategory.TOOL),
    TOOL_OTHER(GearCategory.TOOL),
    SWORD(GearCategory.WEAPON),
    RANGED(GearCategory.WEAPON),
    STAFF(GearCategory.WEAPON),
    POLEARM(GearCategory.WEAPON),
    WEAPON_OTHER(GearCategory.WEAPON);

    private final GearCategory category;

    GearPiece(GearCategory category) {
        this.category = category;
    }

    public GearCategory category() {
        return category;
    }

    /** Piezas que se ofrecen como sub-filtros de una categoría, en orden de presentación. */
    public static List<GearPiece> forCategory(GearCategory category) {
        return Arrays.stream(values()).filter(piece -> piece.category == category).toList();
    }

    /** Pieza comodín para ítems de una categoría cuyo tipo no se reconoce. Nulo si la categoría no tiene piezas. */
    public static GearPiece otherFor(GearCategory category) {
        return switch (category) {
            case ARMOR -> ARMOR_OTHER;
            case TOOL -> TOOL_OTHER;
            case WEAPON -> WEAPON_OTHER;
            default -> null;
        };
    }
}
