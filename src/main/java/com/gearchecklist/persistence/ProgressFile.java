package com.gearchecklist.persistence;

import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressEntry;
import com.gearchecklist.domain.StatusOrigin;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Lectura y escritura del progreso en JSON.
 * Escritura atómica: primero a un archivo temporal y luego se reemplaza.
 * Cada entrada puede tener "obtained_at" (milisegundos); los archivos anteriores no lo tienen y siguen funcionando.
 */
public final class ProgressFile {

    public static final int SCHEMA = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ProgressFile() {
    }

    /** Devuelve vacío si el archivo no existe. Lanza excepción si está dañado. */
    public static Map<String, ProgressEntry> read(Path file) throws IOException {
        Map<String, ProgressEntry> result = new HashMap<>();
        if (!Files.exists(file)) {
            return result;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonElement entries = root.get("entries");
            if (entries == null || !entries.isJsonObject()) {
                return result;
            }
            for (Map.Entry<String, JsonElement> item : entries.getAsJsonObject().entrySet()) {
                ProgressEntry parsed = parseEntry(item.getValue());
                if (parsed != null) {
                    result.put(item.getKey(), parsed);
                }
            }
        }
        return result;
    }

    public static void write(Path file, Map<String, ProgressEntry> entries) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("schema", SCHEMA);
        JsonObject items = new JsonObject();
        for (Map.Entry<String, ProgressEntry> e : new TreeMap<>(entries).entrySet()) {
            ProgressEntry value = e.getValue();
            JsonObject entry = new JsonObject();
            entry.addProperty("status", value.status().name());
            entry.addProperty("origin", value.origin().name());
            if (value.obtainedAt() != null) {
                entry.addProperty("obtained_at", value.obtainedAt());
            }
            items.add(e.getKey(), entry);
        }
        root.add("entries", items);

        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
        }
        try {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Devuelve null si la entrada es inválida; esas entradas se ignoran sin tirar el resto del archivo. */
    private static ProgressEntry parseEntry(JsonElement element) {
        if (!element.isJsonObject()) {
            return null;
        }
        JsonObject object = element.getAsJsonObject();
        try {
            ItemStatus status = ItemStatus.valueOf(object.get("status").getAsString());
            StatusOrigin origin = StatusOrigin.valueOf(object.get("origin").getAsString());
            JsonElement at = object.get("obtained_at");
            Long time = at == null || at.isJsonNull() ? null : Long.valueOf(at.getAsLong());
            return new ProgressEntry(status, origin, time);
        } catch (RuntimeException invalid) {
            return null;
        }
    }
}
