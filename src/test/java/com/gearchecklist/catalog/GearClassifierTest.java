package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GearClassifierTest {

    private static GearTraits t(boolean armor, boolean shield, boolean tool, boolean weapon, boolean weaponName,
                                boolean curio, boolean block, boolean food, boolean potion) {
        return new GearTraits(armor, shield, tool, weapon, weaponName, curio, block, food, potion);
    }

    @Test
    void armorIsArmor() {
        assertEquals(Optional.of(GearCategory.ARMOR),
                GearClassifier.classify(t(true, false, false, false, false, false, false, false, false)));
    }

    @Test
    void shieldIsShield() {
        assertEquals(Optional.of(GearCategory.SHIELD),
                GearClassifier.classify(t(false, true, false, false, false, false, false, false, false)));
    }

    @Test
    void toolIsTool() {
        assertEquals(Optional.of(GearCategory.TOOL),
                GearClassifier.classify(t(false, false, true, false, false, false, false, false, false)));
    }

    @Test
    void weaponIsWeapon() {
        assertEquals(Optional.of(GearCategory.WEAPON),
                GearClassifier.classify(t(false, false, false, true, false, false, false, false, false)));
    }

    @Test
    void curioOnlyItemIsCurio() {
        assertEquals(Optional.of(GearCategory.CURIO),
                GearClassifier.classify(t(false, false, false, false, false, true, false, false, false)));
    }

    @Test
    void weaponNameBeatsToolClass() {
        // Una guadaña de otro mod suele ser HoeItem (clase de herramienta), pero su nombre es de arma.
        assertEquals(Optional.of(GearCategory.WEAPON),
                GearClassifier.classify(t(false, false, true, false, true, false, false, false, false)));
    }

    @Test
    void toolClassWithoutWeaponNameIsTool() {
        assertEquals(Optional.of(GearCategory.TOOL),
                GearClassifier.classify(t(false, false, true, true, false, false, false, false, false)));
    }

    @Test
    void armorBeatsCurio() {
        assertEquals(Optional.of(GearCategory.ARMOR),
                GearClassifier.classify(t(true, false, false, false, false, true, false, false, false)));
    }

    @Test
    void shieldBeatsWeapon() {
        assertEquals(Optional.of(GearCategory.SHIELD),
                GearClassifier.classify(t(false, true, false, true, false, false, false, false, false)));
    }

    @Test
    void blocksAreExcludedEvenIfTheyLookLikeTools() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(t(false, false, true, false, false, false, true, false, false)));
    }

    @Test
    void foodIsExcluded() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(t(false, false, false, true, false, false, false, true, false)));
    }

    @Test
    void potionsAreExcluded() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(t(false, false, false, false, false, false, false, false, true)));
    }

    @Test
    void itemsWithNoGearTraitsAreIgnored() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(t(false, false, false, false, false, false, false, false, false)));
    }
}
