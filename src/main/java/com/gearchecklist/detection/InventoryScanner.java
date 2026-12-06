package com.gearchecklist.detection;

import com.gearchecklist.util.ItemIds;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/** Reúne los ids de todo lo que el jugador tiene encima: inventario, armadura, mano secundaria y Curios. */
public final class InventoryScanner {

    private InventoryScanner() {
    }

    public static Set<String> presentIds(Player player) {
        Set<String> ids = new HashSet<>();
        Inventory inventory = player.getInventory();
        collect(ids, inventory.items);
        collect(ids, inventory.armor);
        collect(ids, inventory.offhand);
        ids.addAll(CuriosBridge.equippedIds(player));
        return ids;
    }

    private static void collect(Set<String> ids, Iterable<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                ItemIds.of(stack.getItem()).ifPresent(ids::add);
            }
        }
    }
}
