package com.gearchecklist.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

/** Usa JEI. Solo se llama cuando JeiState.isAvailable(), así que JEI siempre está presente aquí. */
public final class JeiRecipes {

    private JeiRecipes() {
    }

    /** @return true si JEI abrió la vista de recetas del ítem */
    public static boolean showRecipesFor(ItemStack stack) {
        if (!JeiState.isAvailable() || stack.isEmpty()) {
            return false;
        }
        IJeiRuntime runtime = (IJeiRuntime) JeiState.runtime();
        try {
            IFocus<?> focus = runtime.getJeiHelpers().getFocusFactory()
                    .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
            runtime.getRecipesGui().show(focus);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
