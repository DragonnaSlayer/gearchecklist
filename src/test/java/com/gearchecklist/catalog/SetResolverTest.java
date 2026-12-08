package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SetResolverTest {

    @Test
    void preferredArmorMaterialWinsOverTheName() {
        assertEquals(new GearSet(GearCategory.ARMOR, "hazmat"),
                SetResolver.resolve(GearCategory.ARMOR, "iron_helmet", "hazmat"));
    }

    @Test
    void materialIsThePrefixBeforeThePiece() {
        assertEquals(new GearSet(GearCategory.TOOL, "fire_iron"),
                SetResolver.resolve(GearCategory.TOOL, "fire_iron_pickaxe", null));
    }

    @Test
    void materialCanComeAfterThePiece() {
        assertEquals(new GearSet(GearCategory.ARMOR, "darkness"),
                SetResolver.resolve(GearCategory.ARMOR, "helmet_of_darkness", null));
    }

    @Test
    void genericWordsDoNotSplitTheSet() {
        assertEquals(new GearSet(GearCategory.ARMOR, "hazmat"),
                SetResolver.resolve(GearCategory.ARMOR, "hazmat_suit_helmet", null));
    }

    @Test
    void shieldWordIsNotPartOfTheMaterial() {
        assertEquals(new GearSet(GearCategory.SHIELD, "wooden"),
                SetResolver.resolve(GearCategory.SHIELD, "wooden_shield", null));
    }

    @Test
    void pieceWithoutMaterialHasNullMaterial() {
        assertEquals(new GearSet(GearCategory.WEAPON, null),
                SetResolver.resolve(GearCategory.WEAPON, "bow", null));
    }

    @Test
    void musicDiscsShareOneSetWithoutMaterial() {
        assertEquals(new GearSet(GearCategory.MUSIC, null),
                SetResolver.resolve(GearCategory.MUSIC, "music_disc_13", "anything"));
        assertNull(SetResolver.pieceOf(GearCategory.MUSIC, "music_disc_13"));
    }

    @Test
    void armorPiecesAreRecognized() {
        assertEquals(GearPiece.HELMET, SetResolver.pieceOf(GearCategory.ARMOR, "iron_helmet"));
        assertEquals(GearPiece.CHESTPLATE, SetResolver.pieceOf(GearCategory.ARMOR, "iron_chestplate"));
        assertEquals(GearPiece.LEGGINGS, SetResolver.pieceOf(GearCategory.ARMOR, "iron_leggings"));
        assertEquals(GearPiece.BOOTS, SetResolver.pieceOf(GearCategory.ARMOR, "iron_boots"));
        assertEquals(GearPiece.ARMOR_OTHER, SetResolver.pieceOf(GearCategory.ARMOR, "mystery_thing"));
    }

    @Test
    void staffFromDeeperAndDarkerIsAStaffWeapon() {
        assertEquals(GearPiece.STAFF, SetResolver.pieceOf(GearCategory.WEAPON, "whisper_staff"));
        assertTrue(SetResolver.looksLikeWeapon("whisper_staff"));
    }

    @Test
    void weaponPiecesAreRecognized() {
        assertEquals(GearPiece.SWORD, SetResolver.pieceOf(GearCategory.WEAPON, "iron_sword"));
        assertEquals(GearPiece.RANGED, SetResolver.pieceOf(GearCategory.WEAPON, "crossbow"));
        assertEquals(GearPiece.POLEARM, SetResolver.pieceOf(GearCategory.WEAPON, "iron_scythe"));
        assertEquals(GearPiece.WEAPON_OTHER, SetResolver.pieceOf(GearCategory.WEAPON, "lightsaber"));
    }

    @Test
    void toolPiecesAreRecognized() {
        assertEquals(GearPiece.PICKAXE, SetResolver.pieceOf(GearCategory.TOOL, "iron_pickaxe"));
        assertEquals(GearPiece.AXE, SetResolver.pieceOf(GearCategory.TOOL, "iron_axe"));
        assertEquals(GearPiece.TOOL_OTHER, SetResolver.pieceOf(GearCategory.TOOL, "mystery_tool"));
    }

    @Test
    void shieldAndCurioHaveNoPiece() {
        assertNull(SetResolver.pieceOf(GearCategory.SHIELD, "wooden_shield"));
        assertNull(SetResolver.pieceOf(GearCategory.CURIO, "ring"));
    }

    @Test
    void weaponNameDetectionIgnoresSubstringMatches() {
        assertFalse(SetResolver.looksLikeWeapon("elbow_pad"));
        assertFalse(SetResolver.looksLikeWeapon("iron_pickaxe"));
        assertTrue(SetResolver.looksLikeWeapon("battle_axe"));
    }

    @Test
    void inventoryVariantsAreExcluded() {
        assertTrue(SetResolver.isExcludedName("extinction_spear_inventory"));
        assertFalse(SetResolver.isExcludedName("extinction_spear"));
    }

    @Test
    void spawnEggsAreExcludedEvenWhenNamedAfterWeapons() {
        assertTrue(SetResolver.isExcludedName("roaring_blade_spawn_egg"));
        assertTrue(SetResolver.isExcludedName("roaring_east_spawn_egg"));
        assertFalse(SetResolver.isExcludedName("whisper_staff"));
    }
}
