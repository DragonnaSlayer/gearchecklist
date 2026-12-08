package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.SectionActions;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Detecta sets y mods que acaban de completarse, para avisar con una placa.
 * Un set está completo si todos sus ítems no descartados están conseguidos.
 * Un mod está completo si lo están todos sus ítems no descartados.
 * Avisa solo cuando pasa de incompleto a completo; si se vuelve a romper, puede volver a avisar. Pura.
 */
public final class CompletionTracker {

    public enum Kind { SET, MOD }

    /**
     * @param modName  nombre visible del mod
     * @param category y material solo vienen en SET
     * @param material material del set; nulo si el set no tiene material
     * @param iconId   un ítem representativo, para el icono de la placa
     */
    public record Completion(Kind kind, String modName, GearCategory category, String material, String iconId) {
    }

    private Set<String> doneKeys = Set.of();

    /** Toma la foto actual sin avisar nada. Se usa al entrar a un mundo, para no avisar por lo ya completado. */
    public void prime(Catalog catalog, ProgressStore store) {
        doneKeys = Set.copyOf(snapshot(catalog, store).keySet());
    }

    /** Devuelve lo que se completó desde la última vez: primero los sets, luego los mods. */
    public List<Completion> poll(Catalog catalog, ProgressStore store) {
        Map<String, Completion> now = snapshot(catalog, store);
        List<Completion> fresh = new ArrayList<>();
        for (Map.Entry<String, Completion> entry : now.entrySet()) {
            if (!doneKeys.contains(entry.getKey())) {
                fresh.add(entry.getValue());
            }
        }
        doneKeys = Set.copyOf(now.keySet());
        return fresh;
    }

    private static Map<String, Completion> snapshot(Catalog catalog, ProgressStore store) {
        Map<String, Completion> sets = new LinkedHashMap<>();
        Map<String, Completion> mods = new LinkedHashMap<>();
        for (Map.Entry<String, Map<GearSet, List<CatalogEntry>>> mod : catalog.byMod().entrySet()) {
            String modId = mod.getKey();
            String modName = null;
            String modIcon = null;
            List<String> modIds = new ArrayList<>();
            for (Map.Entry<GearSet, List<CatalogEntry>> set : mod.getValue().entrySet()) {
                List<String> ids = new ArrayList<>();
                for (CatalogEntry entry : set.getValue()) {
                    ids.add(entry.id());
                }
                modIds.addAll(ids);
                CatalogEntry first = set.getValue().get(0);
                if (modName == null) {
                    modName = first.modName();
                    modIcon = first.id();
                }
                if (SectionActions.allObtained(store, ids)) {
                    sets.put(ChecklistFilter.setKey(modId, set.getKey()),
                            new Completion(Kind.SET, first.modName(), set.getKey().category(),
                                    set.getKey().material(), first.id()));
                }
            }
            if (SectionActions.allObtained(store, modIds)) {
                mods.put(ChecklistFilter.modKey(modId),
                        new Completion(Kind.MOD, modName, null, null, modIcon));
            }
        }
        Map<String, Completion> all = new LinkedHashMap<>(sets);
        all.putAll(mods);
        return all;
    }
}
