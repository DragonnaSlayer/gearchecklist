package com.gearchecklist.view;

/**
 * Orden de la lista.
 * GAME_ORDER es el orden del catálogo: mod, categoría, material, pieza y nombre.
 * Los modos de porcentaje, pendientes y más cerca ordenan mods y sets; los ítems quedan en orden del juego.
 * Los modos alfabéticos también ordenan los ítems por nombre.
 */
public enum SortMode {
    GAME_ORDER,
    ALPHABETICAL,
    ALPHABETICAL_DESC,
    PERCENT_LOW,
    PERCENT_HIGH,
    MOST_PENDING,
    NEAREST;

    public SortMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public SortMode previous() {
        return values()[(ordinal() - 1 + values().length) % values().length];
    }
}
