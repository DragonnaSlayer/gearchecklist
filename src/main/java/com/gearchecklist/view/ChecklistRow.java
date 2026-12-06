package com.gearchecklist.view;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.domain.ProgressEntry;

/** Una fila de la lista: cabecera de mod, cabecera de set o un ítem. */
public sealed interface ChecklistRow {

    record ModHeader(String modId, String modName, int obtained, int total, boolean collapsed)
            implements ChecklistRow {
    }

    record SetHeader(String modId, GearSet set, int obtained, int total, boolean collapsed)
            implements ChecklistRow {
    }

    record ItemRow(CatalogEntry entry, ProgressEntry progress) implements ChecklistRow {
    }
}
