package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SetResolverTest {

    @Test
    void materialIsThePrefixBeforeThePieceSuffix() {
        assertEquals(new GearSet(GearCategory.ARMOR, "iron"),
                SetResolver.resolve(GearCategory.ARMOR, "iron_helmet"));
    }

    @Test
    void multiWordMaterialIsKept() {
        assertEquals(new GearSet(GearCategory.TOOL, "fire_iron"),
                SetResolver.resolve(GearCategory.TOOL, "fire_iron_pickaxe"));
    }

    @Test
    void pieceWithoutMaterialHasNoMaterial() {
        assertEquals(new GearSet(GearCategory.WEAPON, null),
                SetResolver.resolve(GearCategory.WEAPON, "bow"));
    }

    @Test
    void compoundPieceNameIsNotCutInTheMiddle() {
        assertEquals(new GearSet(GearCategory.WEAPON, null),
                SetResolver.resolve(GearCategory.WEAPON, "crossbow"));
        assertEquals(new GearSet(GearCategory.WEAPON, "iron"),
                SetResolver.resolve(GearCategory.WEAPON, "iron_crossbow"));
    }

    @Test
    void unknownNamesFallBackToCategoryOnly() {
        assertEquals(new GearSet(GearCategory.WEAPON, null),
                SetResolver.resolve(GearCategory.WEAPON, "lightsaber"));
    }

    @Test
    void emptyPrefixIsNotAMaterial() {
        assertEquals(new GearSet(GearCategory.WEAPON, null),
                SetResolver.resolve(GearCategory.WEAPON, "_sword"));
    }
}
