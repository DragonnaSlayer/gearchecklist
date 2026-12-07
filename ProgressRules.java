package com.gearchecklist.domain;

/**
 * Máquina de estados del checklist.
 *
 * Todas las operaciones son puras: reciben una entrada y devuelven una nueva.
 * La regla central: nada automático sobrescribe un cambio MANUAL.
 */
public final class ProgressRules {

    private ProgressRules() {
    }

    /**
     * Detección automática: el ítem está en inventario o Curios.
     * Pasa de PENDING a OBTAINED con origen AUTO, salvo que el origen sea MANUAL.
     * Nunca toca un ítem EXCLUDED y nunca retrocede a PENDING.
     */
    public static ProgressEntry autoObtain(ProgressEntry current) {
        if (current.origin() == StatusOrigin.MANUAL) {
            return current;
        }
        if (current.status() != ItemStatus.PENDING) {
            return current;
        }
        return new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.AUTO);
    }

    /**
     * Clic izquierdo: alterna conseguido.
     * OBTAINED pasa a PENDING; PENDING o EXCLUDED pasan a OBTAINED. Origen MANUAL.
     */
    public static ProgressEntry toggleObtained(ProgressEntry current) {
        ItemStatus next = current.status() == ItemStatus.OBTAINED
                ? ItemStatus.PENDING
                : ItemStatus.OBTAINED;
        return new ProgressEntry(next, StatusOrigin.MANUAL);
    }

    /**
     * Clic derecho: alterna descartado.
     * EXCLUDED pasa a PENDING; PENDING u OBTAINED pasan a EXCLUDED. Origen MANUAL.
     */
    public static ProgressEntry toggleExcluded(ProgressEntry current) {
        ItemStatus next = current.status() == ItemStatus.EXCLUDED
                ? ItemStatus.PENDING
                : ItemStatus.EXCLUDED;
        return new ProgressEntry(next, StatusOrigin.MANUAL);
    }

    /** Botón de sección (completar): deja el ítem como conseguido a mano. */
    public static ProgressEntry markObtained(ProgressEntry current) {
        return new ProgressEntry(ItemStatus.OBTAINED, StatusOrigin.MANUAL);
    }

    /** Botón de sección (deshacer): deja el ítem como pendiente a mano. */
    public static ProgressEntry markPending(ProgressEntry current) {
        return new ProgressEntry(ItemStatus.PENDING, StatusOrigin.MANUAL);
    }

    /**
     * Shift + clic: devuelve el ítem a automático.
     * La entrada vuelve al valor por defecto y la siguiente detección la reevalúa.
     */
    public static ProgressEntry resetToAuto() {
        return ProgressEntry.DEFAULT;
    }
}
