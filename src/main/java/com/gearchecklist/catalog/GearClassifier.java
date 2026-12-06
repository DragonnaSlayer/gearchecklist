package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;

import java.util.Optional;

/**
 * Decide si un ítem es equipo y de qué categoría.
 * Primero excluye bloques, comida y pociones. Luego gana la primera categoría que coincida:
 * ARMOR > SHIELD > TOOL > WEAPON > CURIO.
 */
public final class GearClassifier {

    private GearClassifier() {
    }

    public static Optional<GearCategory> classify(GearTraits traits) {
        if (traits.block() || traits.food() || traits.potion()) {
            return Optional.empty();
        }
        if (traits.armor()) {
            return Optional.of(GearCategory.ARMOR);
        }
        if (traits.shield()) {
            return Optional.of(GearCategory.SHIELD);
        }
        if (traits.tool()) {
            return Optional.of(GearCategory.TOOL);
        }
        if (traits.weapon()) {
            return Optional.of(GearCategory.WEAPON);
        }
        if (traits.curio()) {
            return Optional.of(GearCategory.CURIO);
        }
        return Optional.empty();
    }
}
