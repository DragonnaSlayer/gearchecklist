package com.gearchecklist.catalog;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Catálogo inmutable de ítems de equipo, ordenado y agrupado por mod, set y pieza.
 * Pura: no depende de Minecraft.
 */
public final class Catalog {

    private static final Comparator<CatalogEntry> ORDER = Comparator
            .comparing(CatalogEntry::modId)
            .thenComparing(entry -> entry.set().category())
            .thenComparing(entry -> entry.set().material(), Comparator.nullsFirst(Comparator.<String>naturalOrder()))
            .thenComparing(entry -> entry.piece() == null ? -1 : entry.piece().ordinal())
            .thenComparing(CatalogEntry::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(CatalogEntry::id);

    private final List<CatalogEntry> entries;
    private final Set<String> ids;
    private final Map<String, Map<GearSet, List<CatalogEntry>>> byMod;

    private Catalog(List<CatalogEntry> sorted) {
        this.entries = List.copyOf(sorted);
        Set<String> idSet = new HashSet<>();
        Map<String, Map<GearSet, List<CatalogEntry>>> grouped = new LinkedHashMap<>();
        for (CatalogEntry entry : this.entries) {
            idSet.add(entry.id());
            grouped.computeIfAbsent(entry.modId(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(entry.set(), k -> new ArrayList<>())
                    .add(entry);
        }
        this.ids = Set.copyOf(idSet);
        this.byMod = grouped;
    }

    /** Construye el catálogo quitando ids repetidos y ordenándolo. */
    public static Catalog of(Collection<CatalogEntry> raw) {
        Map<String, CatalogEntry> unique = new LinkedHashMap<>();
        for (CatalogEntry entry : raw) {
            unique.putIfAbsent(entry.id(), entry);
        }
        List<CatalogEntry> sorted = new ArrayList<>(unique.values());
        sorted.sort(ORDER);
        return new Catalog(sorted);
    }

    public List<CatalogEntry> entries() {
        return entries;
    }

    public Set<String> ids() {
        return ids;
    }

    public int size() {
        return entries.size();
    }

    /** Mod → set → ítems, en el orden de presentación. */
    public Map<String, Map<GearSet, List<CatalogEntry>>> byMod() {
        return byMod;
    }
}
