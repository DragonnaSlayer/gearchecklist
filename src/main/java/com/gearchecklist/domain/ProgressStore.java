package com.gearchecklist.domain;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.LongSupplier;
import java.util.function.UnaryOperator;

/**
 * Estado de los ítems de un jugador en un mundo o servidor.
 * Registra cuándo pasó cada ítem a conseguido. Pura: sin clases de Minecraft.
 */
public final class ProgressStore {

    private final Map<String, ProgressEntry> entries = new HashMap<>();
    private final LongSupplier clock;
    private boolean dirty;
    private long revision;

    public ProgressStore() {
        this(System::currentTimeMillis);
    }

    /** @param clock fuente de la hora en milisegundos */
    public ProgressStore(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ProgressEntry get(String id) {
        return entries.getOrDefault(id, ProgressEntry.DEFAULT);
    }

    /**
     * Aplica una regla a un ítem. Devuelve true solo si el estado cambió.
     * Al pasar a conseguido se guarda la hora; si ya estaba conseguido, se conserva la original.
     */
    public boolean update(String id, UnaryOperator<ProgressEntry> rule) {
        ProgressEntry before = get(id);
        ProgressEntry after = rule.apply(before);
        if (after.equals(before)) {
            return false;
        }
        if (after.status() == ItemStatus.OBTAINED) {
            boolean keepsTime = before.status() == ItemStatus.OBTAINED && before.obtainedAt() != null;
            Long when = keepsTime ? before.obtainedAt() : Long.valueOf(clock.getAsLong());
            after = after.withObtainedAt(when);
        } else {
            after = after.withObtainedAt(null);
        }
        if (after.isDefault()) {
            entries.remove(id);
        } else {
            entries.put(id, after);
        }
        dirty = true;
        revision++;
        return true;
    }

    /** Reemplaza todo el contenido con datos cargados de disco. No marca cambios pendientes. */
    public void load(Map<String, ProgressEntry> loaded) {
        entries.clear();
        for (Map.Entry<String, ProgressEntry> e : loaded.entrySet()) {
            if (!e.getValue().isDefault()) {
                entries.put(e.getKey(), e.getValue());
            }
        }
        dirty = false;
        revision++;
    }

    /** Vista de solo lectura y ordenada, lista para guardar. */
    public Map<String, ProgressEntry> persistable() {
        return Collections.unmodifiableMap(new TreeMap<>(entries));
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        dirty = false;
    }

    /** Número que sube con cada cambio. La pantalla lo usa para saber si debe redibujarse. */
    public long revision() {
        return revision;
    }
}
