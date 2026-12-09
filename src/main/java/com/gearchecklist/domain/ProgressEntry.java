package com.gearchecklist.domain;

import java.util.Objects;

/**
 * Estado de un ítem, su origen y, si está conseguido, cuándo.
 * La igualdad compara solo estado y origen: cambiar la hora no cuenta como cambio de estado.
 * Solo se persisten las entradas distintas de DEFAULT.
 */
public record ProgressEntry(ItemStatus status, StatusOrigin origin, Long obtainedAt) {

    /** Pendiente y sin origen: el valor de un ítem que nunca se ha tocado. */
    public static final ProgressEntry DEFAULT = new ProgressEntry(ItemStatus.PENDING, StatusOrigin.NONE, null);

    public ProgressEntry {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(origin, "origin");
    }

    public ProgressEntry(ItemStatus status, StatusOrigin origin) {
        this(status, origin, null);
    }

    public ProgressEntry withObtainedAt(Long time) {
        return new ProgressEntry(status, origin, time);
    }

    /** True si la entrada equivale al valor por defecto y no debe guardarse. */
    public boolean isDefault() {
        return status == ItemStatus.PENDING && origin == StatusOrigin.NONE;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ProgressEntry that)) {
            return false;
        }
        return status == that.status && origin == that.origin;
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, origin);
    }
}
