package com.gearchecklist.client;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import com.gearchecklist.detection.InventoryScanner;
import com.gearchecklist.domain.AutoDetection;
import com.gearchecklist.session.ChecklistSession;
import com.gearchecklist.view.CompletionTracker;
import com.gearchecklist.view.NearCompletionTracker;
import com.gearchecklist.view.ObtainedTracker;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Ticks del cliente: sesión, tecla rápida, detección automática y placas. */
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
        boolean started = session.tick(mc);
        if (!session.isActive()) {
            return;
        }

        while (ChecklistKeys.OPEN.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new ChecklistScreen());
            }
        }

        if (ChecklistConfig.AUTO_DETECT.get() && (started || ++ticksSinceScan >= ChecklistConfig.SCAN_TICKS.get())) {
            ticksSinceScan = 0;
            AutoDetection.apply(session.store(),
                    ChecklistSession.catalog().ids(),
                    InventoryScanner.presentIds(mc.player));
        }

        List<CompletionTracker.Completion> done = session.checkCompletions(started);
        AchievementToasts.show(done);
        List<NearCompletionTracker.Near> near = session.checkNear(started);
        if (ChecklistOptions.nearToasts()) {
            AchievementToasts.showNear(near);
        }
        List<ObtainedTracker.Obtained> obtained = session.checkObtained(started);
        if (ChecklistOptions.itemToasts()) {
            AchievementToasts.showObtained(obtained);
        }
    }
}
