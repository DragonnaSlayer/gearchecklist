package com.gearchecklist;

import com.gearchecklist.config.ChecklistConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(GearChecklist.MOD_ID)
public final class GearChecklist {

    public static final String MOD_ID = "gearchecklist";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public GearChecklist() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ChecklistConfig.SPEC);
    }
}
