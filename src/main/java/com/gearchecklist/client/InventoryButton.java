package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Agrega un botón "Checklist" a la pantalla de inventario. Se puede apagar en la configuración. */
@Mod.EventBusSubscriber(modid = GearChecklist.MOD_ID, value = Dist.CLIENT)
public final class InventoryButton {

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;

    private InventoryButton() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!ChecklistConfig.INVENTORY_BUTTON.get() || !(event.getScreen() instanceof InventoryScreen)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int left = (screenWidth - PANEL_WIDTH) / 2;
        int top = (screenHeight - PANEL_HEIGHT) / 2;
        event.addListener(Button.builder(Component.translatable("gui.gearchecklist.button.inventory"),
                        button -> mc.setScreen(new ChecklistScreen()))
                .bounds(left + PANEL_WIDTH - 62, top - 20, 62, 16)
                .build());
    }
}
