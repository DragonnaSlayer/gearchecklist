package com.gearchecklist.client;

import com.gearchecklist.config.ChecklistConfig;

/** Opciones que se cambian desde la pantalla. Empiezan con el valor de la configuración y no se guardan entre sesiones. */
public final class ChecklistOptions {

    private static Boolean nearToastsOverride;

    private ChecklistOptions() {
    }

    public static boolean nearToasts() {
        return nearToastsOverride != null ? nearToastsOverride : ChecklistConfig.NEAR_COMPLETION_TOASTS.get();
    }

    public static void setNearToasts(boolean value) {
        nearToastsOverride = value;
    }
}
