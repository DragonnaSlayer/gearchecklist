package com.gearchecklist.catalog;

import net.minecraftforge.fml.ModList;

import java.util.HashMap;
import java.util.Map;

/** Nombre visible de un mod a partir de su id. Se cachea porque se pide por cada ítem. */
public final class ModNames {

    private static final Map<String, String> CACHE = new HashMap<>();

    private ModNames() {
    }

    public static String displayName(String modId) {
        return CACHE.computeIfAbsent(modId, id -> {
            if ("minecraft".equals(id)) {
                return "Minecraft";
            }
            return ModList.get().getModContainerById(id)
                    .map(container -> container.getModInfo().getDisplayName())
                    .orElse(id);
        });
    }
}
