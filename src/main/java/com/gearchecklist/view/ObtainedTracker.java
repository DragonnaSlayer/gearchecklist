package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressStore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detecta ítems que acaban de pasar a conseguidos, sea por detección automática o a mano.
 * Con prime se toma la foto inicial sin avisar, para no avisar por lo que ya tenías al entrar. Pura.
 */
public final class ObtainedTracker {

    /** Un ítem que acaba de conseguirse. */
    public record Obtained(String itemId, String name, GearCategory category, String material, String modName) {
    }

    private Set<String> known = Set.of();

    /** Toma la foto actual sin avisar. */
    public void prime(Catalog catalog, ProgressStore store) {
        known = obtainedIds(catalog, store);
    }

    /** Devuelve los ítems que pasaron a conseguidos desde la última vez. */
    public List<Obtained> poll(Catalog catalog, ProgressStore store) {
        Set<String> now = obtainedIds(catalog, store);
        List<Obtained> fresh = new ArrayList<>();
        for (CatalogEntry entry : catalog.entries()) {
            if (now.contains(entry.id()) && !known.contains(entry.id())) {
                fresh.add(new Obtained(entry.id(), entry.name(), entry.set().category(),
                        entry.set().material(), entry.modName()));
            }
        }
        known = now;
        return fresh;
    }

    private static Set<String> obtainedIds(Catalog catalog, ProgressStore store) {
        Set<String> ids = new HashSet<>();
        for (CatalogEntry entry : catalog.entries()) {
            if (store.get(entry.id()).status() == ItemStatus.OBTAINED) {
                ids.add(entry.id());
            }
        }
        return ids;
    }
}
