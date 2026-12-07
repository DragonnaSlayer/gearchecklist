package com.gearchecklist.view;

import com.gearchecklist.domain.ItemStatus;

/** Qué estados muestra la lista. ALL no filtra; los demás muestran solo ese estado. */
public enum StatusView {
    ALL,
    OBTAINED,
    EXCLUDED,
    PENDING;

    public boolean accepts(ItemStatus status) {
        return switch (this) {
            case ALL -> true;
            case OBTAINED -> status == ItemStatus.OBTAINED;
            case EXCLUDED -> status == ItemStatus.EXCLUDED;
            case PENDING -> status == ItemStatus.PENDING;
        };
    }
}
