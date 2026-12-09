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
import com.gearchecklist.util.TextNormalizer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Convierte catálogo y progreso en filas visibles.
 * Las cabeceras muestran el avance total del mod o del set, sin importar los filtros.
 * Los filtros solo quitan; el orden solo reordena. Pura: se prueba sin abrir el juego.
 */
public final class ChecklistFilter {

    private ChecklistFilter() {
    }

    /**
     * @param query             texto del buscador, con prefijos @ # $ (ver SearchQuery)
     * @param hideObtained      ocultar ítems con ✓
     * @param hideExcluded      ocultar ítems con ✗
     * @param collapsedKeys     cabeceras plegadas; se ignoran mientras hay búsqueda
     * @param category          categoría activa; nulo significa todas
     * @param piece             pieza activa; nulo significa todas
     * @param status            qué estados mostrar
     * @param sort              orden; nulo significa orden del juego
     * @param hideCompletedMods ocultar mods con todo conseguido
     * @param craftable         ids que se pueden fabricar ahora; nulo significa sin filtro.
     *                          Con filtro, solo se muestran ítems pendientes que están en este conjunto.
     * @param labels            nombres localizados
     */
    public record Options(String query, boolean hideObtained, boolean hideExcluded,
                          Set<String> collapsedKeys, GearCategory category, GearPiece piece,
                          StatusView status, SortMode sort, boolean hideCompletedMods,
                          Set<String> craftable, Labels labels) {

        public Options {
            query = query == null ? "" : query;
            collapsedKeys = collapsedKeys == null ? Set.of() : Set.copyOf(collapsedKeys);
            status = status == null ? StatusView.ALL : status;
            sort = sort == null ? SortMode.GAME_ORDER : sort;
            craftable = craftable == null ? null : Set.copyOf(craftable);
            Objects.requireNonNull(labels, "labels");
        }

        /** Sin filtro de fabricables. */
        public Options(String query, boolean hideObtained, boolean hideExcluded,
                       Set<String> collapsedKeys, GearCategory category, GearPiece piece,
                       StatusView status, SortMode sort, boolean hideCompletedMods, Labels labels) {
            this(query, hideObtained, hideExcluded, collapsedKeys, category, piece, status, sort,
                    hideCompletedMods, null, labels);
        }

        /** Sin ocultar mods completos ni filtro de fabricables. */
        public Options(String query, boolean hideObtained, boolean hideExcluded,
                       Set<String> collapsedKeys, GearCategory category, GearPiece piece,
                       StatusView status, SortMode sort, Labels labels) {
            this(query, hideObtained, hideExcluded, collapsedKeys, category, piece, status, sort,
                    false, null, labels);
        }
    }

    private record SetBlock(String sortKey, ProgressSummary summary, List<ChecklistRow> rows) {
    }

    private record ModBlock(String modId, String modName, String sortKey, ProgressSummary summary,
                            boolean collapsed, List<SetBlock> sets) {
    }

    private record ModRow(ChecklistRow.ModHeader header, String sortKey, ProgressSummary summary) {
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
        List<ModBlock> mods = new ArrayList<>();

        for (Map.Entry<String, Map<GearSet, List<CatalogEntry>>> mod : catalog.byMod().entrySet()) {
            String modId = mod.getKey();
            String modName = null;
            List<ItemStatus> modStatuses = new ArrayList<>();
            List<SetBlock> sets = new ArrayList<>();

            for (Map.Entry<GearSet, List<CatalogEntry>> set : mod.getValue().entrySet()) {
                List<CatalogEntry> visible = new ArrayList<>();
                List<ItemStatus> setStatuses = new ArrayList<>();
                for (CatalogEntry entry : set.getValue()) {
                    ProgressEntry progress = store.get(entry.id());
                    setStatuses.add(progress.status());
                    modName = entry.modName();
                    if (isVisible(entry, progress, options, search)) {
                        visible.add(entry);
                    }
                }
                modStatuses.addAll(setStatuses);
                if (visible.isEmpty()) {
                    continue;
                }

                List<CatalogEntry> items = sortItems(visible, options.sort());
                List<String> visibleIds = new ArrayList<>();
                for (CatalogEntry entry : items) {
                    visibleIds.add(entry.id());
                }
                ProgressSummary setSummary = ProgressSummary.of(setStatuses);
                boolean setCollapsed = !searching && options.collapsedKeys().contains(setKey(modId, set.getKey()));

                List<ChecklistRow> rows = new ArrayList<>();
                rows.add(new ChecklistRow.SetHeader(modId, set.getKey(),
                        setSummary.obtained(), setSummary.total(), setCollapsed, List.copyOf(visibleIds)));
                if (!setCollapsed) {
                    for (CatalogEntry entry : items) {
                        rows.add(new ChecklistRow.ItemRow(entry, store.get(entry.id())));
                    }
                }
                sets.add(new SetBlock(sortKey(set.getKey(), options), setSummary, rows));
            }

            if (sets.isEmpty()) {
                continue;
            }
            ProgressSummary modSummary = ProgressSummary.of(modStatuses);
            if (options.hideCompletedMods() && isComplete(modSummary)) {
                continue;
            }
            Comparator<SetBlock> setOrder = order(options.sort(), SetBlock::summary, SetBlock::sortKey);
            if (setOrder != null) {
                sets.sort(setOrder);
            }
            boolean modCollapsed = !searching && options.collapsedKeys().contains(modKey(modId));
            String name = modName == null ? modId : modName;
            mods.add(new ModBlock(modId, name, TextNormalizer.normalize(name) + " " + modId,
                    modSummary, modCollapsed, sets));
        }

        Comparator<ModBlock> modOrder = order(options.sort(), ModBlock::summary, ModBlock::sortKey);
        if (modOrder != null) {
            mods.sort(modOrder);
        }

        List<ChecklistRow> rows = new ArrayList<>();
        for (ModBlock mod : mods) {
            rows.add(new ChecklistRow.ModHeader(mod.modId(), mod.modName(),
                    mod.summary().obtained(), mod.summary().total(), mod.collapsed()));
            if (!mod.collapsed()) {
                for (SetBlock set : mod.sets()) {
                    rows.addAll(set.rows());
                }
            }
        }
        return rows;
    }

    /**
     * Vista de mods: una fila por mod con su avance, en el orden elegido.
     * Filtrada por el texto del buscador (sin prefijos) y por ocultar mods completos.
     */
    public static List<ChecklistRow.ModHeader> overview(Catalog catalog, ProgressStore store, Options options) {
        List<ModRow> mods = new ArrayList<>();
        String text = options.query().replace("@", "").trim();
        for (Map.Entry<String, Map<GearSet, List<CatalogEntry>>> mod : catalog.byMod().entrySet()) {
            String modId = mod.getKey();
            String name = modId;
            List<ItemStatus> statuses = new ArrayList<>();
            for (List<CatalogEntry> set : mod.getValue().values()) {
                for (CatalogEntry entry : set) {
                    statuses.add(store.get(entry.id()).status());
                    name = entry.modName();
                }
            }
            ProgressSummary summary = ProgressSummary.of(statuses);
            if (options.hideCompletedMods() && isComplete(summary)) {
                continue;
            }
            if (!TextNormalizer.matches(text, name, modId)) {
                continue;
            }
            mods.add(new ModRow(new ChecklistRow.ModHeader(modId, name, summary.obtained(), summary.total(), false),
                    TextNormalizer.normalize(name) + " " + modId, summary));
        }
        Comparator<ModRow> modOrder = order(options.sort(), ModRow::summary, ModRow::sortKey);
        if (modOrder != null) {
            mods.sort(modOrder);
        }
        List<ChecklistRow.ModHeader> result = new ArrayList<>();
        for (ModRow row : mods) {
            result.add(row.header());
        }
        return result;
    }

    /** Un mod está completo si tiene ítems contables y todos están conseguidos. */
    public static boolean isComplete(ProgressSummary summary) {
        return summary.total() > 0 && summary.obtained() == summary.total();
    }

    /** Orden de mods o sets. Nulo significa conservar el orden del juego. */
    private static <T> Comparator<T> order(SortMode sort, Function<T, ProgressSummary> summary,
                                           Function<T, String> key) {
        return switch (sort) {
            case GAME_ORDER -> null;
            case ALPHABETICAL -> Comparator.comparing(key);
            case ALPHABETICAL_DESC -> Comparator.comparing(key).reversed();
            case PERCENT_LOW -> Comparator.<T>comparingDouble(t -> summary.apply(t).percent()).thenComparing(key);
            case PERCENT_HIGH -> Comparator.<T>comparingDouble(t -> -summary.apply(t).percent()).thenComparing(key);
            case MOST_PENDING -> Comparator.<T>comparingInt(t -> -pending(summary.apply(t))).thenComparing(key);
            case NEAREST -> Comparator.<T>comparingInt(t -> pending(summary.apply(t)) == 0 ? 1 : 0)
                    .thenComparingInt(t -> pending(summary.apply(t)))
                    .thenComparing(key);
        };
    }

    /** Ítems dentro de un set. Solo los modos alfabéticos los reordenan. */
    private static List<CatalogEntry> sortItems(List<CatalogEntry> items, SortMode sort) {
        Comparator<CatalogEntry> order = switch (sort) {
            case ALPHABETICAL -> Comparator.comparing((CatalogEntry e) -> TextNormalizer.normalize(e.name()));
            case ALPHABETICAL_DESC -> Comparator.comparing(
                    (CatalogEntry e) -> TextNormalizer.normalize(e.name())).reversed();
            default -> null;
        };
        if (order == null) {
            return items;
        }
        List<CatalogEntry> sorted = new ArrayList<>(items);
        sorted.sort(order);
        return sorted;
    }

    private static String sortKey(GearSet set, Options options) {
        String material = set.material() == null ? "" : set.material();
        return TextNormalizer.normalize(options.labels().category().apply(set.category()) + " " + material);
    }

    private static int pending(ProgressSummary summary) {
        return summary.total() - summary.obtained();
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
        if (options.craftable() != null
                && (progress.status() != ItemStatus.PENDING || !options.craftable().contains(entry.id()))) {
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
