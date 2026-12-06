package com.gearchecklist.catalog;

import com.gearchecklist.detection.CuriosBridge;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/** Lee las propiedades de un ítem de Minecraft. Aquí se decide qué clase cuenta como qué. */
public final class ItemTraitsReader {

    private ItemTraitsReader() {
    }

    public static GearTraits read(Item item) {
        return new GearTraits(
                item instanceof ArmorItem || item instanceof ElytraItem,
                item instanceof ShieldItem,
                item instanceof DiggerItem || item instanceof HoeItem || item instanceof ShearsItem,
                item instanceof SwordItem || item instanceof TridentItem || item instanceof ProjectileWeaponItem,
                CuriosBridge.isCurio(item),
                item instanceof BlockItem,
                item.isEdible(),
                item instanceof PotionItem);
    }
}
