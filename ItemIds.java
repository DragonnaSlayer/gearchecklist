package com.gearchecklist.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/** Id de registro de un ítem como texto, por ejemplo "minecraft:iron_helmet". */
public final class ItemIds {

    private ItemIds() {
    }

    public static Optional<String> of(Item item) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        return key == null ? Optional.empty() : Optional.of(key.toString());
    }
}
