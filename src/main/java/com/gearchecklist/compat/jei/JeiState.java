package com.gearchecklist.compat.jei;

import net.minecraftforge.fml.ModList;

/**
 * Estado de JEI. Esta clase no usa tipos de JEI, así que se puede cargar aunque JEI no esté instalado.
 * El entorno de ejecución lo guarda GearJeiPlugin, que solo carga JEI.
 */
public final class JeiState {

    public static final String MOD_ID = "jei";

    private static volatile Object runtime;

    private JeiState() {
    }

    /** True si JEI está instalado y ya entregó su entorno de ejecución. */
    public static boolean isAvailable() {
        return runtime != null && ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }

    static void setRuntime(Object value) {
        runtime = value;
    }

    /** Solo lo usa JeiRecipes, que sí conoce el tipo IJeiRuntime. */
    static Object runtime() {
        return runtime;
    }
}
