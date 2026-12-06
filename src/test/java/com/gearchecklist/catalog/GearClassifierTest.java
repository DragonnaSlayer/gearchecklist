package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GearClassifierTest {

    private static GearTraits traits(boolean armor, boolean shield, boolean tool, boolean weapon,
                                     boolean curio, boolean block, boolean food, boolean potion) {
        return new GearTraits(armor, shield, tool, weapon, curio, block, food, potion);
    }

    @Test
    void armorIsArmor() {
        assertEquals(Optional.of(GearCategory.ARMOR),
                GearClassifier.classify(traits(true, false, false, false, false, false, false, false)));
    }

    @Test
    void shieldIsShield() {
        assertEquals(Optional.of(GearCategory.SHIELD),
                GearClassifier.classify(traits(false, true, false, false, false, false, false, false)));
    }

    @Test
    void toolIsTool() {
        assertEquals(Optional.of(GearCategory.TOOL),
                GearClassifier.classify(traits(false, false, true, false, false, false, false, false)));
    }

    @Test
    void weaponIsWeapon() {
        assertEquals(Optional.of(GearCategory.WEAPON),
                GearClassifier.classify(traits(false, false, false, true, false, false, false, false)));
    }

    @Test
    void curioOnlyItemIsCurio() {
        assertEquals(Optional.of(GearCategory.CURIO),
                GearClassifier.classify(traits(false, false, false, false, true, false, false, false)));
    }

    @Test
    void armorBeatsCurio() {
        assertEquals(Optional.of(GearCategory.ARMOR),
                GearClassifier.classify(traits(true, false, false, false, true, false, false, false)));
    }

    @Test
    void shieldBeatsWeapon() {
        assertEquals(Optional.of(GearCategory.SHIELD),
                GearClassifier.classify(traits(false, true, false, true, false, false, false, false)));
    }

    @Test
    void toolBeatsWeapon() {
        assertEquals(Optional.of(GearCategory.TOOL),
                GearClassifier.classify(traits(false, false, true, true, false, false, false, false)));
    }

    @Test
    void blocksAreExcludedEvenIfTheyLookLikeTools() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(traits(false, false, true, false, false, true, false, false)));
    }

    @Test
    void foodIsExcluded() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(traits(false, false, false, true, false, false, true, false)));
    }

    @Test
    void potionsAreExcluded() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(traits(false, false, false, false, false, false, false, true)));
    }

    @Test
    void itemsWithNoGearTraitsAreIgnored() {
        assertEquals(Optional.empty(),
                GearClassifier.classify(traits(false, false, false, false, false, false, false, false)));
    }
}
