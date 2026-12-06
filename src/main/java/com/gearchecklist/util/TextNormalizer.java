package com.gearchecklist.util;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;

import static java.util.stream.Collectors.joining;

/** Normalización para el buscador: minúsculas y sin acentos. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }

    /** True si cada palabra de la consulta aparece en alguno de los campos. Consulta vacía acepta todo. */
    public static boolean matches(String query, String... fields) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return true;
        }
        String haystack = Arrays.stream(fields).map(TextNormalizer::normalize).collect(joining(" "));
        for (String token : q.split("\\s+")) {
            if (!haystack.contains(token)) {
                return false;
            }
        }
        return true;
    }
}
