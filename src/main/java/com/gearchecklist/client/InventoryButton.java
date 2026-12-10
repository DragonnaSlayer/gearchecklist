package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Botón del checklist en el inventario, a la derecha del botón del libro de recetas.
 * Cuadro gris con el icono del checklist (textures/gui/checklist_icon.png).
 * Sigue la posición del botón de recetas cuando el libro se abre o se cierra.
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
    private static final ResourceLocation ICON =
            new ResourceLocation(GearChecklist.MOD_ID, "textures/gui/checklist_icon.png");

    private static Icon current;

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
        current = new Icon(left + RECIPE_X + SIZE_W + GAP, top + RECIPE_Y, () -> mc.setScreen(new ChecklistScreen()));
        event.addListener(current);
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

    /** Cuadro gris con el icono; se resalta al pasar el mouse. */
    private static final class Icon extends AbstractWidget {

        private final Runnable action;

        Icon(int x, int y, Runnable action) {
            super(x, y, SIZE_W, SIZE_H, Component.translatable("gui.gearchecklist.title"));
            this.action = action;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            boolean hover = isHoveredOrFocused();
            g.fill(x, y, x + width, y + height, 0xFF000000);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, hover ? 0xFFA8A8A8 : 0xFF8B8B8B);
            g.fill(x + 1, y + 1, x + width - 1, y + 2, 0xFFFFFFFF);
            g.blit(ICON, x + 2, y + 1, 0, 0, 16, 16, 16, 16);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            // Sin texto extra para el lector de pantalla.
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            action.run();
        }
    }
}
