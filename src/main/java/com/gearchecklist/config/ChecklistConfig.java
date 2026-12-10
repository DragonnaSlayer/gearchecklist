package com.gearchecklist.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** Opciones del cliente. Se editan en config/gearchecklist-client.toml. Los cambios de listas requieren reiniciar. */
public final class ChecklistConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue AUTO_DETECT;
    public static final ForgeConfigSpec.IntValue SCAN_TICKS;
    public static final ForgeConfigSpec.BooleanValue HIDE_OBTAINED;
    public static final ForgeConfigSpec.BooleanValue HIDE_EXCLUDED;
    public static final ForgeConfigSpec.BooleanValue ONLY_CREATIVE_TABS;
    public static final ForgeConfigSpec.BooleanValue INVENTORY_BUTTON;
    public static final ForgeConfigSpec.BooleanValue NEAR_COMPLETION_TOASTS;
    public static final ForgeConfigSpec.BooleanValue ITEM_TOASTS;
    public static final ForgeConfigSpec.BooleanValue KEEP_SEARCH;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_ITEMS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXCLUDED_MODS;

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
        ITEM_TOASTS = builder
                .comment("Mostrar una placa cada vez que se consigue un ítem nuevo.")
                .define("obtained_item_toasts", true);
        KEEP_SEARCH = builder
                .comment("Al abrir el checklist, dejar la última búsqueda escrita en la barra de búsqueda.")
                .define("keep_last_search", false);
        EXCLUDED_ITEMS = builder
                .comment("Ids de ítems que nunca se listan, por ejemplo \"darkermagic:whisper_staff\". Requiere reiniciar el juego.")
                .<String>defineList("excluded_items", List.of(), o -> o instanceof String);
        EXCLUDED_MODS = builder
                .comment("Ids de mods que nunca se listan, por ejemplo \"jei\". Requiere reiniciar el juego.")
                .<String>defineList("excluded_mods", List.of(), o -> o instanceof String);
        builder.pop();
        SPEC = builder.build();
    }

    private ChecklistConfig() {
    }
}
