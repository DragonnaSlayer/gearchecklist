package com.gearchecklist.view;

import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;

import java.util.Objects;
import java.util.function.Function;

/** Nombres visibles de categorías y piezas, en el idioma del jugador. Los usa la búsqueda con $. */
public record Labels(Function<GearCategory, String> category, Function<GearPiece, String> piece) {

    public Labels {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(piece, "piece");
    }
}
