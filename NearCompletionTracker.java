package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressStore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Detecta sets que pasaron a tener un solo ítem por conseguir.
 * Solo cuentan sets con al menos dos ítems no descartados, y solo avisa al entrar en ese estado,
 * no mientras se mantiene. Pura.
 */
public final class NearCompletionTracker {

    /** Un set con un solo pendiente. pendingId es ese ítem, para el icono. */
    public record Near(String modName, GearCategory category, String material, String pendingId, String pendingName) {
    }

    private Map<String, Integer> lastPending = Map.of();

    /** Toma la foto actual sin avisar. Se usa al entrar a un mundo. */
    public void prime(Catalog catalog, ProgressStore store) {
        lastPending = snapshot(catalog, store, new LinkedHashMap<>());
    }

    /** Devuelve los sets que acaban de quedar con un solo pendiente. */
    public List<Near> poll(Catalog catalog, ProgressStore store) {
        Map<String, Near> nears = new LinkedHashMap<>();
        Map<String, Integer> now = snapshot(catalog, store, nears);
        List<Near> fresh = new ArrayList<>();
        for (Map.Entry<String, Near> entry : nears.entrySet()) {
            if (lastPending.getOrDefault(entry.getKey(), -1) != 1) {
                fresh.add(entry.getValue());
            }
        }
        lastPending = now;
        return fresh;
    }

    /** Pendientes por set (solo sets con dos o más ítems contables) y rellena los que tienen uno. */
    private static Map<String, Integer> snapshot(Catalog catalog, ProgressStore store, Map<String, Near> nears) {
        Map<String, Integer> pending = new HashMap<>();
        for (Map.Entry<String, Map<GearSet, List<CatalogEntry>>> mod : catalog.byMod().entrySet()) {
            for (Map.Entry<GearSet, List<CatalogEntry>> set : mod.getValue().entrySet()) {
                int countable = 0;
                int obtained = 0;
                CatalogEntry firstPending = null;
                for (CatalogEntry entry : set.getValue()) {
                    ItemStatus status = store.get(entry.id()).status();
                    if (status == ItemStatus.EXCLUDED) {
                        continue;
                    }
                    countable++;
                    if (status == ItemStatus.OBTAINED) {
                        obtained++;
                    } else if (firstPending == null) {
                        firstPending = entry;
                    }
                }
                if (countable < 2) {
                    continue;
                }
                String key = ChecklistFilter.setKey(mod.getKey(), set.getKey());
                int left = countable - obtained;
                pending.put(key, left);
                if (left == 1 && firstPending != null) {
                    nears.put(key, new Near(firstPending.modName(), set.getKey().category(),
                            set.getKey().material(), firstPending.id(), firstPending.name()));
                }
            }
        }
        return pending;
    }
}
