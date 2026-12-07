package com.gearchecklist.domain;

import java.util.Collection;

/**
 * Acciones del botón de sección. Operan sobre los ids visibles de una sección.
 * Los ítems ✗ nunca se tocan: descartado sigue descartado.
 */
public final class SectionActions {

    private SectionActions() {
    }

    /** True si hay al menos un ítem no descartado y todos los no descartados están conseguidos. */
    public static boolean allObtained(ProgressStore store, Collection<String> ids) {
        boolean anyCountable = false;
        for (String id : ids) {
            ItemStatus status = store.get(id).status();
            if (status == ItemStatus.EXCLUDED) {
                continue;
            }
            anyCountable = true;
            if (status != ItemStatus.OBTAINED) {
                return false;
            }
        }
        return anyCountable;
    }

    /** Marca como conseguidos los ítems no descartados. Devuelve cuántos cambiaron. */
    public static int complete(ProgressStore store, Collection<String> ids) {
        int changed = 0;
        for (String id : ids) {
            if (store.get(id).status() == ItemStatus.EXCLUDED) {
                continue;
            }
            if (store.update(id, ProgressRules::markObtained)) {
                changed++;
            }
        }
        return changed;
    }

    /** Devuelve a pendiente los conseguidos de la lista. Devuelve cuántos cambiaron. */
    public static int undo(ProgressStore store, Collection<String> ids) {
        int changed = 0;
        for (String id : ids) {
            if (store.get(id).status() != ItemStatus.OBTAINED) {
                continue;
            }
            if (store.update(id, ProgressRules::markPending)) {
                changed++;
            }
        }
        return changed;
    }

    /**
     * Acción del botón de la sección: si ya está todo conseguido, deshace; si no, completa.
     * Devuelve true si la acción fue completar.
     */
    public static boolean toggle(ProgressStore store, Collection<String> ids) {
        if (allObtained(store, ids)) {
            undo(store, ids);
            return false;
        }
        complete(store, ids);
        return true;
    }
}
