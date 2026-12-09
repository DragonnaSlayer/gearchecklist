package com.gearchecklist.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Opciones del cliente. Se editan en config/gearchecklist-client.toml. */
public final class ChecklistConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue AUTO_DETECT;
    public static final ForgeConfigSpec.IntValue SCAN_TICKS;
    public static final ForgeConfigSpec.BooleanValue HIDE_OBTAINED;
    public static final ForgeConfigSpec.BooleanValue HIDE_EXCLUDED;
    public static final ForgeConfigSpec.BooleanValue ONLY_CREATIVE_TABS;
    public static final ForgeConfigSpec.BooleanValue INVENTORY_BUTTON;
    public static final ForgeConfigSpec.BooleanValue NEAR_COMPLETION_TOASTS;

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
        ONLY_CREATIVE_TABS = builder
                .comment("Listar solo ítems que aparecen en las pestañas creativas. Quita ataques de jefe y ocultos. Requiere reiniciar el juego.")
                .define("only_creative_tabs", false);
        INVENTORY_BUTTON = builder
                .comment("Mostrar un botón para abrir el checklist en la pantalla de inventario.")
                .define("inventory_button", true);
        NEAR_COMPLETION_TOASTS = builder
                .comment("Mostrar una placa cuando un set queda con un solo ítem por conseguir.")
                .define("near_completion_toasts", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ChecklistConfig() {
    }
}
