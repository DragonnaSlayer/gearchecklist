package com.gearchecklist.view;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.ProgressEntry;

import java.util.List;

/** Una fila de la lista: cabecera de mod, cabecera de set o un ítem. */
public sealed interface ChecklistRow {

    record ModHeader(String modId, String modName, int obtained, int total, boolean collapsed)
            implements ChecklistRow {
    }

    /**
     * @param visibleIds ids de los ítems de la sección que pasan los filtros; el botón de sección actúa sobre ellos
     */
    record SetHeader(String modId, GearSet set, int obtained, int total, boolean collapsed,
                     List<String> visibleIds) implements ChecklistRow {
    }

    record ItemRow(CatalogEntry entry, ProgressEntry progress) implements ChecklistRow {
    }
}
