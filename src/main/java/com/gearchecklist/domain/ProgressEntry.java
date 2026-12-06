package com.gearchecklist.domain;

import java.util.Objects;

/**
 * Estado de un ítem y su origen. Inmutable.
 * Solo se persisten las entradas distintas de {@link #DEFAULT}.
 */
public record ProgressEntry(ItemStatus status, StatusOrigin origin) {

    /** Pendiente y sin origen: el valor de un ítem que nunca se ha tocado. */
    public static final ProgressEntry DEFAULT = new ProgressEntry(ItemStatus.PENDING, StatusOrigin.NONE);

    public ProgressEntry {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(origin, "origin");
    }

    /** True si la entrada equivale al valor por defecto y no debe guardarse en disco. */
    public boolean isDefault() {
        return this.equals(DEFAULT);
    }
}
