package com.gearchecklist.domain;

import java.util.Set;

/** Cruza lo que el jugador tiene con el catálogo y marca lo que corresponda. Pura. */
public final class AutoDetection {

    private AutoDetection() {
    }

    /**
     * @param store      progreso a modificar
     * @param catalogIds ids de ítems que cuentan en el checklist
     * @param presentIds ids de ítems que el jugador tiene en inventario o Curios
     * @return cuántos ítems pasaron a OBTAINED
     */
    public static int apply(ProgressStore store, Set<String> catalogIds, Set<String> presentIds) {
        int changed = 0;
        for (String id : presentIds) {
            if (catalogIds.contains(id) && store.update(id, ProgressRules::autoObtain)) {
                changed++;
            }
        }
        return changed;
    }
}
