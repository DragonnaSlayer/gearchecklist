package com.gearchecklist.client;

import com.gearchecklist.util.ItemIds;
import com.gearchecklist.view.Craftability;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recetas de fabricación (cuadrícula) indexadas por el ítem que producen.
 * Se reconstruyen cuando cambia el nivel del cliente, porque cada servidor puede tener recetas distintas.
 */
public final class RecipeIndex {

    /**
     * Una receta lista para mostrar.
     * @param result los ítems que salen
     * @param width  ancho de la cuadrícula; la lista de slots va en orden de filas
     * @param slots  una lista por ingrediente; vacía si el ingrediente es espacio libre
     */
    public record Recipe(ItemStack result, int width, List<List<ItemStack>> slots) {

        /** Ids que sirven en cada ingrediente no vacío: lo que hace falta para fabricarla. */
        public List<Set<String>> requirements() {
            List<Set<String>> out = new ArrayList<>();
            for (List<ItemStack> slot : slots) {
                if (slot.isEmpty()) {
                    continue;
                }
                Set<String> ids = new HashSet<>();
                for (ItemStack stack : slot) {
                    ItemIds.of(stack.getItem()).ifPresent(ids::add);
                }
                out.add(ids);
            }
            return out;
        }
    }

    private static Level cachedLevel;
    private static Map<String, List<Recipe>> byResult = Map.of();

    private RecipeIndex() {
    }

    public static Map<String, List<Recipe>> get() {
        Level level = Minecraft.getInstance().level;
        if (level != cachedLevel) {
            cachedLevel = level;
            byResult = level == null ? Map.of() : build(level);
        }
        return byResult;
    }

    /** Cantidad de cada id en el inventario principal y en la mano secundaria. */
    public static Map<String, Integer> inventoryCounts(Player player) {
        Map<String, Integer> counts = new HashMap<>();
        for (ItemStack stack : player.getInventory().items) {
            addCount(counts, stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            addCount(counts, stack);
        }
        return counts;
    }

    /** Ids de los ítems que se pueden fabricar con ese inventario. */
    public static Set<String> craftableNow(Map<String, Integer> inventory) {
        Set<String> craftable = new HashSet<>();
        for (Map.Entry<String, List<Recipe>> entry : get().entrySet()) {
            for (Recipe recipe : entry.getValue()) {
                if (Craftability.canCraft(recipe.requirements(), inventory)) {
                    craftable.add(entry.getKey());
                    break;
                }
            }
        }
        return craftable;
    }

    private static void addCount(Map<String, Integer> counts, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemIds.of(stack.getItem()).ifPresent(id -> counts.merge(id, stack.getCount(), Integer::sum));
    }

    private static Map<String, List<Recipe>> build(Level level) {
        Map<String, List<Recipe>> map = new HashMap<>();
        RegistryAccess access = level.registryAccess();
        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                ItemStack result = recipe.getResultItem(access);
                if (result.isEmpty()) {
                    continue;
                }
                List<List<ItemStack>> slots = new ArrayList<>();
                for (Ingredient ingredient : recipe.getIngredients()) {
                    slots.add(Arrays.asList(ingredient.getItems()));
                }
                int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
                Recipe built = new Recipe(result, width, slots);
                ItemIds.of(result.getItem()).ifPresent(id ->
                        map.computeIfAbsent(id, key -> new ArrayList<>()).add(built));
            } catch (RuntimeException e) {
                // Receta rara de otro mod: se omite sin afectar a las demás.
            }
        }
        return map;
    }
}
