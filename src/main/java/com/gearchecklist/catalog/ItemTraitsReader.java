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

import java.util.HashSet;
import java.util.Set;

/**
 * Lee las propiedades de un ítem, sea de vainilla o de otro mod.
 * Prioridad: etiquetas del juego (las que usan los mods bien hechos), después clases conocidas,
 * después atributos y nombre. Cada lectura está protegida: si algo falla, se toma como "no".
 */
public final class ItemTraitsReader {

    private static final Set<String> ARMOR_TAGS = Set.of(
            "minecraft:head_armor", "minecraft:chest_armor", "minecraft:leg_armor", "minecraft:foot_armor");
    private static final Set<String> TOOL_TAGS = Set.of(
            "minecraft:pickaxes", "minecraft:axes", "minecraft:shovels", "minecraft:hoes");
    private static final Set<String> WEAPON_TAGS = Set.of("minecraft:swords");
    private static final String SPAWN_EGG_TAG = "minecraft:spawn_eggs";
    private static final String MUSIC_TAG = "minecraft:music_discs";

    private ItemTraitsReader() {
    }

    public static GearTraits read(Item item, String path) {
        Set<String> tags = tagsOf(item);

        boolean toolClass = item instanceof DiggerItem || item instanceof HoeItem || item instanceof ShearsItem;
        boolean tool = toolClass || matches(tags, TOOL_TAGS, "forge:tools/");

        boolean weaponClass = item instanceof SwordItem || item instanceof TridentItem
                || item instanceof ProjectileWeaponItem;
        boolean weaponTag = matches(tags, WEAPON_TAGS, "forge:weapons/");
        boolean damageOnly = !tool && hasMainHandDamage(item);

        boolean armor = item instanceof ArmorItem || item instanceof ElytraItem || hasArmorAttribute(item)
                || matches(tags, ARMOR_TAGS, "forge:armors/");
        boolean shield = item instanceof ShieldItem || SetResolver.tokens(path).contains("shield");
        boolean music = item instanceof RecordItem || tags.contains(MUSIC_TAG);
        boolean excluded = item instanceof SpawnEggItem || tags.contains(SPAWN_EGG_TAG)
                || SetResolver.isExcludedName(path);

        return new GearTraits(
                armor,
                shield,
                tool,
                weaponClass || weaponTag || damageOnly,
                SetResolver.looksLikeWeapon(path),
                CuriosBridge.isCurio(item),
                item instanceof BlockItem,
                isEdible(item),
                item instanceof PotionItem,
                music,
                excluded);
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

    /** Etiquetas del ítem como "namespace:path". Vacío si no se pueden leer. */
    private static Set<String> tagsOf(Item item) {
        Set<String> tags = new HashSet<>();
        try {
            item.builtInRegistryHolder().tags().forEach(tag -> tags.add(tag.location().toString()));
        } catch (RuntimeException e) {
            // Sin etiquetas: se usan las clases y el nombre.
        }
        return tags;
    }

    /** True si alguna etiqueta está en la lista exacta o empieza por el prefijo indicado. */
    private static boolean matches(Set<String> tags, Set<String> exact, String prefix) {
        for (String tag : tags) {
            if (exact.contains(tag) || tag.startsWith(prefix)) {
                return true;
            }
        }
        return false;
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

    private static boolean isEdible(Item item) {
        try {
            return item.isEdible();
        } catch (RuntimeException e) {
            return false;
        }
    }
}
