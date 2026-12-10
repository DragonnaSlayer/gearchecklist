package com.gearchecklist.client;

import com.gearchecklist.config.ChecklistConfig;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Opciones que se cambian desde la pantalla. Cada cambio se escribe en config/gearchecklist-client.toml,
 * así que se mantiene al cerrar el juego. La última búsqueda solo vive mientras el juego está abierto.
 */
public final class ChecklistOptions {

    private static String lastSearch = "";

    private ChecklistOptions() {
    }

    public static boolean nearToasts() {
        return ChecklistConfig.NEAR_COMPLETION_TOASTS.get();
    }

    public static void setNearToasts(boolean value) {
        save(ChecklistConfig.NEAR_COMPLETION_TOASTS, value);
    }

    public static boolean itemToasts() {
        return ChecklistConfig.ITEM_TOASTS.get();
    }

    public static void setItemToasts(boolean value) {
        save(ChecklistConfig.ITEM_TOASTS, value);
    }

    public static boolean keepSearch() {
        return ChecklistConfig.KEEP_SEARCH.get();
    }

    public static void setKeepSearch(boolean value) {
        save(ChecklistConfig.KEEP_SEARCH, value);
    }

    /** Última búsqueda escrita en la pantalla, para restaurarla al reabrirla. */
    public static String lastSearch() {
        return lastSearch;
    }

    public static void rememberSearch(String text) {
        lastSearch = text == null ? "" : text;
    }

    private static void save(ForgeConfigSpec.BooleanValue option, boolean value) {
        option.set(value);
        ChecklistConfig.SPEC.save();
    }
}
