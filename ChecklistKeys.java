package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tecla rápida para abrir el checklist. Por defecto K; se cambia en Opciones › Controles. */
@Mod.EventBusSubscriber(modid = GearChecklist.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ChecklistKeys {

    public static final String CATEGORY = "key.categories.gearchecklist";

    public static final KeyMapping OPEN = new KeyMapping(
            "key.gearchecklist.open", InputConstants.Type.KEYSYM, InputConstants.KEY_K, CATEGORY);

    private ChecklistKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }
}
