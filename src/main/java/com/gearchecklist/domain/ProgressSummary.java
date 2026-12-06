package com.gearchecklist.domain;

/**
 * Resumen del avance.
 *
 * El total excluye los ítems EXCLUDED (✗): un ítem descartado no baja el porcentaje.
 *
 * @param obtained  ítems OBTAINED
 * @param total     ítems que cuentan para el porcentaje (todo menos EXCLUDED)
 * @param excluded  ítems EXCLUDED, informativo
 */
public record ProgressSummary(int obtained, int total, int excluded) {

    public ProgressSummary {
        if (obtained < 0 || total < 0 || excluded < 0) {
            throw new IllegalArgumentException("Los conteos no pueden ser negativos");
        }
        if (obtained > total) {
            throw new IllegalArgumentException("obtained no puede superar total");
        }
    }

    /** Calcula el resumen a partir del estado de cada ítem del catálogo. */
    public static ProgressSummary of(Iterable<ItemStatus> statuses) {
        int obtained = 0;
        int total = 0;
        int excluded = 0;
        for (ItemStatus status : statuses) {
            switch (status) {
                case OBTAINED -> {
                    obtained++;
                    total++;
                }
                case PENDING -> total++;
                case EXCLUDED -> excluded++;
            }
        }
        return new ProgressSummary(obtained, total, excluded);
    }

    /** Porcentaje de 0 a 100. Sin ítems contables devuelve 0, nunca NaN. */
    public double percent() {
        return total == 0 ? 0.0 : (obtained * 100.0) / total;
    }
}
