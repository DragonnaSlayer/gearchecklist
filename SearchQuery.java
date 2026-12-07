package com.gearchecklist.view;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.util.TextNormalizer;

import java.util.ArrayList;
import java.util.List;

/**
 * Búsqueda con prefijos, inspirada en JEI (los prefijos son propios, no idénticos a JEI):
 *   texto    → nombre del ítem
 *   @texto   → mod (nombre o id), por ejemplo @minecraft
 *   #texto   → set o material, por ejemplo #iron
 *   $texto   → categoría o pieza, por ejemplo $casco o $armadura
 * Varios términos se combinan con Y: todos deben cumplirse.
 */
public final class SearchQuery {

    enum Field { NAME, MOD, SET, CATEGORY }

    record Term(Field field, String text) {
    }

    private final List<Term> terms;

    private SearchQuery(List<Term> terms) {
        this.terms = List.copyOf(terms);
    }

    public static SearchQuery parse(String raw) {
        List<Term> terms = new ArrayList<>();
        String input = raw == null ? "" : raw.trim();
        for (String part : input.split("\\s+")) {
            if (part.isEmpty()) {
                continue;
            }
            Field field = switch (part.charAt(0)) {
                case '@' -> Field.MOD;
                case '#' -> Field.SET;
                case '$' -> Field.CATEGORY;
                default -> Field.NAME;
            };
            String text = field == Field.NAME ? part : part.substring(1);
            String normalized = TextNormalizer.normalize(text);
            if (!normalized.isEmpty()) {
                terms.add(new Term(field, normalized));
            }
        }
        return new SearchQuery(terms);
    }

    public boolean isEmpty() {
        return terms.isEmpty();
    }

    public boolean matches(CatalogEntry entry, Labels labels) {
        for (Term term : terms) {
            if (!matchesTerm(term, entry, labels)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesTerm(Term term, CatalogEntry entry, Labels labels) {
        return switch (term.field()) {
            case NAME -> TextNormalizer.normalize(entry.name()).contains(term.text());
            case MOD -> TextNormalizer.normalize(entry.modName()).contains(term.text())
                    || TextNormalizer.normalize(entry.modId()).contains(term.text());
            case SET -> entry.set().material() != null
                    && TextNormalizer.normalize(entry.set().material()).contains(term.text());
            case CATEGORY -> categoryMatches(term.text(), entry, labels);
        };
    }

    private static boolean categoryMatches(String text, CatalogEntry entry, Labels labels) {
        if (TextNormalizer.normalize(labels.category().apply(entry.set().category())).contains(text)) {
            return true;
        }
        if (TextNormalizer.normalize(entry.set().category().name()).contains(text)) {
            return true;
        }
        GearPiece piece = entry.piece();
        if (piece == null) {
            return false;
        }
        return TextNormalizer.normalize(labels.piece().apply(piece)).contains(text)
                || TextNormalizer.normalize(piece.name()).contains(text);
    }
}
