package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;

import java.util.List;
import java.util.Locale;

/**
 * Obtiene el set de un ítem a partir de su nombre interno.
 * "iron_helmet" → ARMOR / iron.  "bow" → WEAPON / sin material.  "lightsaber" → WEAPON / sin material.
 */
public final class SetResolver {

    /** Sufijos de tipo de pieza. Los compuestos van antes para no cortarse a mitad. */
    private static final List<String> PIECE_SUFFIXES = List.of(
            "_chestplate", "_leggings", "_helmet", "_boots", "_elytra",
            "_crossbow", "_trident", "_pickaxe", "_shovel", "_shears",
            "_sword", "_shield", "_hoe", "_axe", "_bow", "_spear", "_mace");

    private SetResolver() {
    }

    public static GearSet resolve(GearCategory category, String path) {
        String p = path.toLowerCase(Locale.ROOT);
        for (String suffix : PIECE_SUFFIXES) {
            if (p.endsWith(suffix)) {
                return new GearSet(category, cleanMaterial(p.substring(0, p.length() - suffix.length())));
            }
            // Pieza sin material, por ejemplo "bow" o "shield".
            if (p.equals(suffix.substring(1))) {
                return new GearSet(category, null);
            }
        }
        return new GearSet(category, null);
    }

    private static String cleanMaterial(String raw) {
        String trimmed = raw.replaceAll("^_+|_+$", "");
        return trimmed.isEmpty() ? null : trimmed;
    }
}
