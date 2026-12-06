package com.gearchecklist.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Opciones del cliente. Se editan en config/gearchecklist-client.toml. */
public final class ChecklistConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue AUTO_DETECT;
    public static final ForgeConfigSpec.IntValue SCAN_TICKS;
    public static final ForgeConfigSpec.BooleanValue HIDE_OBTAINED;
    public static final ForgeConfigSpec.BooleanValue HIDE_EXCLUDED;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("general");
        AUTO_DETECT = builder
                .comment("Marcar solo como ✓ los ítems que tienes en inventario o Curios.")
                .define("auto_detect", true);
        SCAN_TICKS = builder
                .comment("Cada cuántos ticks se revisa el inventario. 20 ticks = 1 segundo.")
                .defineInRange("scan_ticks", 10, 1, 200);
        HIDE_OBTAINED = builder
                .comment("Ocultar los ítems ✓ al abrir la pantalla.")
                .define("hide_obtained", false);
        HIDE_EXCLUDED = builder
                .comment("Ocultar los ítems ✗ al abrir la pantalla.")
                .define("hide_excluded", false);
        builder.pop();
        SPEC = builder.build();
    }

    private ChecklistConfig() {
    }
}
