package com.gearchecklist.view;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressEntry;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.ProgressSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Convierte catálogo y progreso en filas visibles.
 * Las cabeceras muestran el avance total del mod o del set, sin importar los filtros.
 * Los filtros solo quitan ítems. Pura: se prueba sin abrir el juego.
 */
public final class ChecklistFilter {

    private ChecklistFilter() {
    }

    /**
     * @param query         texto del buscador, con prefijos @ # $ (ver SearchQuery)
     * @param hideObtained  ocultar ítems con ✓
     * @param hideExcluded  ocultar ítems con ✗
     * @param collapsedKeys cabeceras plegadas (claves de modKey y setKey); se ignoran mientras hay búsqueda
     * @param category      categoría activa; nulo significa todas
     * @param piece         pieza activa; nulo significa todas las piezas de la categoría
     * @param status        qué estados mostrar: todos, solo conseguidos, solo descartados o solo pendientes
     * @param labels        nombres localizados, para que la búsqueda con $ entienda categorías y piezas
     */
    public record Options(String query, boolean hideObtained, boolean hideExcluded,
                          Set<String> collapsedKeys, GearCategory category, GearPiece piece,
                          StatusView status, Labels labels) {

        public Options {
            query = query == null ? "" : query;
            collapsedKeys = collapsedKeys == null ? Set.of() : Set.copyOf(collapsedKeys);
            status = status == null ? StatusView.ALL : status;
            Objects.requireNonNull(labels, "labels");
        }
    }

    public static String modKey(String modId) {
        return "mod|" + modId;
    }

    public static String setKey(String modId, GearSet set) {
        String material = set.material() == null ? "" : set.material();
        return "set|" + modId + "|" + set.category().name() + "|" + material;
    }

    public static List<ChecklistRow> build(Catalog catalog, ProgressStore store, Options options) {
        SearchQuery search = SearchQuery.parse(options.query());
        boolean searching = !search.isEmpty();
        List<ChecklistRow> rows = new ArrayList<>();

        for (Map.Entry<String, Map<GearSet, List<CatalogEntry>>> mod : catalog.byMod().entrySet()) {
            String modId = mod.getKey();
            List<ChecklistRow> body = new ArrayList<>();
            List<ItemStatus> modStatuses = new ArrayList<>();
            String modName = null;

            for (Map.Entry<GearSet, List<CatalogEntry>> set : mod.getValue().entrySet()) {
                List<CatalogEntry> visible = new ArrayList<>();
                List<String> visibleIds = new ArrayList<>();
                List<ItemStatus> setStatuses = new ArrayList<>();
                for (CatalogEntry entry : set.getValue()) {
                    ProgressEntry progress = store.get(entry.id());
                    setStatuses.add(progress.status());
                    modName = entry.modName();
                    if (isVisible(entry, progress, options, search)) {
                        visible.add(entry);
                        visibleIds.add(entry.id());
                    }
                }
                modStatuses.addAll(setStatuses);
                if (visible.isEmpty()) {
                    continue;
                }

                ProgressSummary setSummary = ProgressSummary.of(setStatuses);
                boolean setCollapsed = !searching && options.collapsedKeys().contains(setKey(modId, set.getKey()));
                body.add(new ChecklistRow.SetHeader(modId, set.getKey(),
                        setSummary.obtained(), setSummary.total(), setCollapsed, List.copyOf(visibleIds)));
                if (!setCollapsed) {
                    for (CatalogEntry entry : visible) {
                        body.add(new ChecklistRow.ItemRow(entry, store.get(entry.id())));
                    }
                }
            }

            if (body.isEmpty()) {
                continue;
            }
            ProgressSummary modSummary = ProgressSummary.of(modStatuses);
            boolean modCollapsed = !searching && options.collapsedKeys().contains(modKey(modId));
            rows.add(new ChecklistRow.ModHeader(modId, modName,
                    modSummary.obtained(), modSummary.total(), modCollapsed));
            if (!modCollapsed) {
                rows.addAll(body);
            }
        }
        return rows;
    }

    private static boolean isVisible(CatalogEntry entry, ProgressEntry progress, Options options,
                                     SearchQuery search) {
        if (options.category() != null && entry.set().category() != options.category()) {
            return false;
        }
        if (options.piece() != null && entry.piece() != options.piece()) {
            return false;
        }
        if (!options.status().accepts(progress.status())) {
            return false;
        }
        if (options.hideObtained() && progress.status() == ItemStatus.OBTAINED) {
            return false;
        }
        if (options.hideExcluded() && progress.status() == ItemStatus.EXCLUDED) {
            return false;
        }
        return search.matches(entry, options.labels());
    }
}
