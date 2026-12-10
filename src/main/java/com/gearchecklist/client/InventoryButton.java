package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Botón del checklist en el inventario, a la derecha del botón del libro de recetas.
 * Usa la misma textura que ese botón y sigue su posición cuando el libro se abre o se cierra.
 */
@Mod.EventBusSubscriber(modid = GearChecklist.MOD_ID, value = Dist.CLIENT)
public final class InventoryButton {

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;
    private static final int RECIPE_X = 104;
    private static final int RECIPE_Y = 61;
    private static final int SIZE_W = 20;
    private static final int SIZE_H = 18;
    private static final int GAP = 2;
    private static final ResourceLocation RECIPE_TEXTURE = new ResourceLocation("textures/gui/recipe_button.png");

    private static ImageButton current;

    private InventoryButton() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        current = null;
        if (!ChecklistConfig.INVENTORY_BUTTON.get() || !(event.getScreen() instanceof InventoryScreen)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int left = (mc.getWindow().getGuiScaledWidth() - PANEL_WIDTH) / 2;
        int top = (mc.getWindow().getGuiScaledHeight() - PANEL_HEIGHT) / 2;
        ImageButton button = new ImageButton(left + RECIPE_X + SIZE_W + GAP, top + RECIPE_Y,
                SIZE_W, SIZE_H, 152, 41, 18, RECIPE_TEXTURE,
                b -> mc.setScreen(new ChecklistScreen()));
        current = button;
        event.addListener(button);
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Pre event) {
        if (current == null || !(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof StateSwitchingButton recipe) {
                current.setX(recipe.getX() + SIZE_W + GAP);
                current.setY(recipe.getY());
                return;
            }
        }
    }
}
