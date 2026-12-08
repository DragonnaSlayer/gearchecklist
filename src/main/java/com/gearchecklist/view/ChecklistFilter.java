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

/**
 * Convierte catálogo y progreso en filas visibles.
 * Las cabeceras muestran el avance total del mod o del set, sin importar los filtros.
 * Los filtros solo quitan ítems; el orden solo reordena. Pura: se prueba sin abrir el juego.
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
     * @param status        qué estados mostrar
     * @param sort          orden de mods, sets e ítems; nulo significa orden del juego
     * @param labels        nombres localizados, para la búsqueda con $ y para ordenar alfabéticamente
     */
    public record Options(String query, boolean hideObtained, boolean hideExcluded,
                          Set<String> collapsedKeys, GearCategory category, GearPiece piece,
                          StatusView status, SortMode sort, Labels labels) {

        public Options {
            query = query == null ? "" : query;
            collapsedKeys = collapsedKeys == null ? Set.of() : Set.copyOf(collapsedKeys);
            status = status == null ? StatusView.ALL : status;
            sort = sort == null ? SortMode.GAME_ORDER : sort;
            Objects.requireNonNull(labels, "labels");
        }
    }

    /** Un set ya armado: su clave para ordenar, su avance y sus filas. */
    private record SetBlock(String sortKey, ProgressSummary summary, List<ChecklistRow> rows) {
    }

    /** Un mod ya armado: sus sets y su avance total. */
    private record ModBlock(String modId, String modName, String sortKey, ProgressSummary summary,
                            boolean collapsed, List<SetBlock> sets) {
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
            Comparator<SetBlock> setOrder = setOrder(options.sort());
            if (setOrder != null) {
                sets.sort(setOrder);
            }
            ProgressSummary modSummary = ProgressSummary.of(modStatuses);
            boolean modCollapsed = !searching && options.collapsedKeys().contains(modKey(modId));
            String name = modName == null ? modId : modName;
            mods.add(new ModBlock(modId, name, TextNormalizer.normalize(name) + " " + modId,
                    modSummary, modCollapsed, sets));
        }

        Comparator<ModBlock> modOrder = modOrder(options.sort());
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

    /** Orden de los sets dentro de un mod. Nulo significa conservar el orden del juego. */
    private static Comparator<SetBlock> setOrder(SortMode sort) {
        return switch (sort) {
            case GAME_ORDER -> null;
            case ALPHABETICAL -> Comparator.comparing(SetBlock::sortKey);
            case ALPHABETICAL_DESC -> Comparator.comparing(SetBlock::sortKey).reversed();
            case PERCENT_LOW -> Comparator.comparingDouble((SetBlock s) -> s.summary().percent())
                    .thenComparing(SetBlock::sortKey);
            case PERCENT_HIGH -> Comparator.comparingDouble((SetBlock s) -> -s.summary().percent())
                    .thenComparing(SetBlock::sortKey);
            case MOST_PENDING -> Comparator.comparingInt((SetBlock s) -> -pending(s.summary()))
                    .thenComparing(SetBlock::sortKey);
        };
    }

    /** Orden de los mods. Nulo significa conservar el orden del juego. */
    private static Comparator<ModBlock> modOrder(SortMode sort) {
        return switch (sort) {
            case GAME_ORDER -> null;
            case ALPHABETICAL -> Comparator.comparing(ModBlock::sortKey);
            case ALPHABETICAL_DESC -> Comparator.comparing(ModBlock::sortKey).reversed();
            case PERCENT_LOW -> Comparator.comparingDouble((ModBlock m) -> m.summary().percent())
                    .thenComparing(ModBlock::sortKey);
            case PERCENT_HIGH -> Comparator.comparingDouble((ModBlock m) -> -m.summary().percent())
                    .thenComparing(ModBlock::sortKey);
            case MOST_PENDING -> Comparator.comparingInt((ModBlock m) -> -pending(m.summary()))
                    .thenComparing(ModBlock::sortKey);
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
        if (options.hideObtained() && progress.status() == ItemStatus.OBTAINED) {
            return false;
        }
        if (options.hideExcluded() && progress.status() == ItemStatus.EXCLUDED) {
            return false;
        }
        return search.matches(entry, options.labels());
    }
}
