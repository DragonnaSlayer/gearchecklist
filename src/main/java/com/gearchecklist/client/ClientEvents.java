package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import com.gearchecklist.detection.InventoryScanner;
import com.gearchecklist.domain.AutoDetection;
import com.gearchecklist.session.ChecklistSession;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ticks del cliente: sesión, tecla rápida y detección automática. */
@Mod.EventBusSubscriber(modid = GearChecklist.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {

    private static int ticksSinceScan;

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ChecklistSession session = ChecklistSession.get();
        session.tick(mc);
        if (!session.isActive()) {
            return;
        }

        while (ChecklistKeys.OPEN.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new ChecklistScreen());
            }
        }

        if (ChecklistConfig.AUTO_DETECT.get() && ++ticksSinceScan >= ChecklistConfig.SCAN_TICKS.get()) {
            ticksSinceScan = 0;
            AutoDetection.apply(session.store(),
                    ChecklistSession.catalog().ids(),
                    InventoryScanner.presentIds(mc.player));
        }
    }
}
