package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;

import java.util.Optional;

/**
 * Decide si un ítem entra al checklist y en qué categoría.
 * Primero excluye lo que no es equipo ni disco: bloques, comida, pociones y lo marcado como excluido.
 * Luego: MUSIC > ARMOR > SHIELD > WEAPON por nombre > TOOL > WEAPON por clase > CURIO.
 */
public final class GearClassifier {

    private GearClassifier() {
    }

    public static Optional<GearCategory> classify(GearTraits traits) {
        if (traits.excluded() || traits.block() || traits.food() || traits.potion()) {
            return Optional.empty();
        }
        if (traits.music()) {
            return Optional.of(GearCategory.MUSIC);
        }
        if (traits.armor()) {
            return Optional.of(GearCategory.ARMOR);
        }
        if (traits.shield()) {
            return Optional.of(GearCategory.SHIELD);
        }
        if (traits.weaponName()) {
            return Optional.of(GearCategory.WEAPON);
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
