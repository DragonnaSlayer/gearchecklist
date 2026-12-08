package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GearClassifierTest {

    private static GearTraits t(boolean armor, boolean shield, boolean tool, boolean weapon, boolean weaponName,
                                boolean curio, boolean block, boolean food, boolean potion,
                                boolean music, boolean excluded) {
        return new GearTraits(armor, shield, tool, weapon, weaponName, curio, block, food, potion, music, excluded);
    }

    private static GearTraits none() {
        return t(false, false, false, false, false, false, false, false, false, false, false);
    }

    @Test
    void armorIsArmor() {
        assertEquals(Optional.of(GearCategory.ARMOR), GearClassifier.classify(t(true, false, false, false, false, false, false, false, false, false, false)));
    }

    @Test
    void shieldIsShield() {
        assertEquals(Optional.of(GearCategory.SHIELD), GearClassifier.classify(t(false, true, false, false, false, false, false, false, false, false, false)));
    }

    @Test
    void toolIsTool() {
        assertEquals(Optional.of(GearCategory.TOOL), GearClassifier.classify(t(false, false, true, false, false, false, false, false, false, false, false)));
    }

    @Test
    void weaponIsWeapon() {
        assertEquals(Optional.of(GearCategory.WEAPON), GearClassifier.classify(t(false, false, false, true, false, false, false, false, false, false, false)));
    }

    @Test
    void curioOnlyItemIsCurio() {
        assertEquals(Optional.of(GearCategory.CURIO), GearClassifier.classify(t(false, false, false, false, false, true, false, false, false, false, false)));
    }

    @Test
    void musicDiscIsMusic() {
        assertEquals(Optional.of(GearCategory.MUSIC), GearClassifier.classify(t(false, false, false, false, false, false, false, false, false, true, false)));
    }

    @Test
    void excludedItemsAreIgnoredEvenIfTheyLookLikeWeapons() {
        // Ataque de jefe: huevo de spawn con nombre de arma.
        assertEquals(Optional.empty(), GearClassifier.classify(t(false, false, false, true, true, false, false, false, false, false, true)));
    }

    @Test
    void weaponNameBeatsToolClass() {
        assertEquals(Optional.of(GearCategory.WEAPON), GearClassifier.classify(t(false, false, true, false, true, false, false, false, false, false, false)));
    }

    @Test
    void toolClassWithoutWeaponNameIsTool() {
        assertEquals(Optional.of(GearCategory.TOOL), GearClassifier.classify(t(false, false, true, true, false, false, false, false, false, false, false)));
    }

    @Test
    void armorBeatsCurio() {
        assertEquals(Optional.of(GearCategory.ARMOR), GearClassifier.classify(t(true, false, false, false, false, true, false, false, false, false, false)));
    }

    @Test
    void shieldBeatsWeapon() {
        assertEquals(Optional.of(GearCategory.SHIELD), GearClassifier.classify(t(false, true, false, true, false, false, false, false, false, false, false)));
    }

    @Test
    void blocksAreExcluded() {
        assertEquals(Optional.empty(), GearClassifier.classify(t(false, false, true, false, false, false, true, false, false, false, false)));
    }

    @Test
    void foodAndPotionsAreExcluded() {
        assertEquals(Optional.empty(), GearClassifier.classify(t(false, false, false, true, false, false, true, false, false, false, false)));
        assertEquals(Optional.empty(), GearClassifier.classify(t(false, false, false, false, false, false, false, false, true, false, false)));
    }

    @Test
    void itemsWithNoGearTraitsAreIgnored() {
        assertEquals(Optional.empty(), GearClassifier.classify(none()));
    }
}
