package com.gearchecklist.domain;

/** Estado visible de un ítem en el checklist. */
public enum ItemStatus {
    /** Pendiente por conseguir: casilla en blanco. */
    PENDING,
    /** Conseguido: palomita, nombre tachado y oscurecido. */
    OBTAINED,
    /** Descartado o inalcanzable: tache. No cuenta para el porcentaje. */
    EXCLUDED
}
