package com.gearchecklist.catalog;

import com.gearchecklist.detection.CuriosBridge;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/**
 * Lee las propiedades de un ítem, sea de vainilla o de otro mod.
 * Usa clases conocidas y también los atributos del ítem, así un arma o armadura de un mod
 * que no extiende las clases estándar sigue entrando al catálogo.
 * Cada lectura está protegida: si un atributo falla, se toma como "no".
 */
public final class ItemTraitsReader {

    private ItemTraitsReader() {
    }

    public static GearTraits read(Item item, String path) {
        boolean toolClass = item instanceof DiggerItem || item instanceof HoeItem || item instanceof ShearsItem;
        boolean weaponClass = item instanceof SwordItem || item instanceof TridentItem
                || item instanceof ProjectileWeaponItem;
        boolean armorClass = item instanceof ArmorItem || item instanceof ElytraItem || hasArmorAttribute(item);
        boolean shieldClass = item instanceof ShieldItem || SetResolver.tokens(path).contains("shield");
        boolean damageOnly = !toolClass && hasMainHandDamage(item);

        return new GearTraits(
                armorClass,
                shieldClass,
                toolClass,
                weaponClass || damageOnly,
                SetResolver.looksLikeWeapon(path),
                CuriosBridge.isCurio(item),
                item instanceof BlockItem,
                isEdible(item),
                item instanceof PotionItem,
                item instanceof RecordItem || hasMusicTag(item),
                item instanceof SpawnEggItem || SetResolver.isExcludedName(path));
    }

    /** Material real de la armadura según el mod, si lo expone. Nulo si no aplica. */
    public static String armorMaterialName(Item item) {
        if (item instanceof ArmorItem armor) {
            try {
                return armor.getMaterial().getName();
            } catch (RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static boolean hasArmorAttribute(Item item) {
        try {
            return item.getDefaultAttributeModifiers(EquipmentSlot.HEAD).containsKey(Attributes.ARMOR)
                    || item.getDefaultAttributeModifiers(EquipmentSlot.CHEST).containsKey(Attributes.ARMOR)
                    || item.getDefaultAttributeModifiers(EquipmentSlot.LEGS).containsKey(Attributes.ARMOR)
                    || item.getDefaultAttributeModifiers(EquipmentSlot.FEET).containsKey(Attributes.ARMOR);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean hasMainHandDamage(Item item) {
        try {
            return item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                    .get(Attributes.ATTACK_DAMAGE)
                    .stream()
                    .anyMatch(modifier -> modifier.getAmount() > 0);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Los discos de vainilla comparten la etiqueta minecraft:music_discs. */
    private static boolean hasMusicTag(Item item) {
        try {
            return item.builtInRegistryHolder().tags()
                    .anyMatch(tag -> "minecraft".equals(tag.location().getNamespace())
                            && "music_discs".equals(tag.location().getPath()));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean isEdible(Item item) {
        try {
            return item.isEdible();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
