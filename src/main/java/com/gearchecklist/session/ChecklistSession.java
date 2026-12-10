package com.gearchecklist.session;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogBuilder;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.ProgressSummary;
import com.gearchecklist.persistence.ProgressFile;
import com.gearchecklist.view.CompletionTracker;
import com.gearchecklist.view.NearCompletionTracker;
import com.gearchecklist.view.ObtainedTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Progreso activo. Se carga al entrar a un mundo o servidor y se guarda al salir
 * y cada 30 segundos mientras haya cambios. Cada archivo guarda a qué mundo pertenece:
 * si un archivo es de otro mundo, no se usa y se abre uno propio para este.
 */
public final class ChecklistSession {

    private static final long SAVE_INTERVAL_MS = 30_000L;
    private static final ChecklistSession INSTANCE = new ChecklistSession();
    private static Catalog catalog;

    private final ProgressStore store = new ProgressStore();
    private final CompletionTracker tracker = new CompletionTracker();
    private final NearCompletionTracker nearTracker = new NearCompletionTracker();
    private final ObtainedTracker obtainedTracker = new ObtainedTracker();
    private Level level;
    private Path file;
    private String identity;
    private String scopeName = "";
    private long lastSave;
    private long trackedRevision = -1L;
    private long trackedNearRevision = -1L;
    private long trackedObtainedRevision = -1L;

    /** Destino de una sesión: carpeta lógica, identidad del mundo y archivo. */
    private record Target(String scope, String identity, Path file) {
    }

    private ChecklistSession() {
    }

    public static ChecklistSession get() {
        return INSTANCE;
    }

    /** El registro no cambia durante la partida, así que el catálogo se construye una sola vez. */
    public static Catalog catalog() {
        if (catalog == null) {
            catalog = CatalogBuilder.build();
            GearChecklist.LOGGER.info("Checklist: {} ítems de equipo detectados", catalog.size());
        }
        return catalog;
    }

    public ProgressStore store() {
        return store;
    }

    public boolean isActive() {
        return level != null;
    }

    /** Nombre de la carpeta de progreso que usa esta sesión. Vacío si no hay sesión. */
    public String sourceLabel() {
        return isActive() ? scopeName : "";
    }

    public ProgressSummary summary() {
        List<ItemStatus> statuses = new ArrayList<>();
        for (String id : catalog().ids()) {
            statuses.add(store.get(id).status());
        }
        return ProgressSummary.of(statuses);
    }

    /**
     * Llamar una vez por tick del cliente.
     * Devuelve true si la sesión arrancó en este tick (entrar a un mundo o servidor).
     */
    public boolean tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            if (isActive()) {
                stop();
            }
            return false;
        }
        boolean started = false;
        if (mc.level != level) {
            if (isActive()) {
                stop();
            }
            Optional<Target> target = resolveTarget(mc);
            if (target.isPresent()) {
                start(mc, target.get());
                started = true;
            }
        }
        if (store.isDirty() && System.currentTimeMillis() - lastSave >= SAVE_INTERVAL_MS) {
            flush();
        }
        return started;
    }

    /**
     * Devuelve los sets y mods completados desde la última revisión.
     * Con prime = true solo toma la foto actual, sin avisar; se usa al arrancar la sesión.
     */
    public List<CompletionTracker.Completion> checkCompletions(boolean prime) {
        if (!isActive()) {
            return List.of();
        }
        if (prime) {
            tracker.prime(catalog(), store);
            trackedRevision = store.revision();
            return List.of();
        }
        if (store.revision() == trackedRevision) {
            return List.of();
        }
        trackedRevision = store.revision();
        return tracker.poll(catalog(), store);
    }

    /**
     * Avisa cuando un set queda con un solo ítem por conseguir.
     * Con prime = true solo toma la foto actual, sin avisar; se usa al arrancar la sesión.
     */
    public List<NearCompletionTracker.Near> checkNear(boolean prime) {
        if (!isActive()) {
            return List.of();
        }
        if (prime) {
            nearTracker.prime(catalog(), store);
            trackedNearRevision = store.revision();
            return List.of();
        }
        if (store.revision() == trackedNearRevision) {
            return List.of();
        }
        trackedNearRevision = store.revision();
        return nearTracker.poll(catalog(), store);
    }

    /**
     * Ítems que acaban de conseguirse. Con prime = true solo toma la foto actual, sin avisar.
     */
    public List<ObtainedTracker.Obtained> checkObtained(boolean prime) {
        if (!isActive()) {
            return List.of();
        }
        if (prime) {
            obtainedTracker.prime(catalog(), store);
            trackedObtainedRevision = store.revision();
            return List.of();
        }
        if (store.revision() == trackedObtainedRevision) {
            return List.of();
        }
        trackedObtainedRevision = store.revision();
        return obtainedTracker.poll(catalog(), store);
    }

    public void flush() {
        if (!isActive() || !store.isDirty()) {
            return;
        }
        try {
            ProgressFile.write(file, store.persistable(), identity);
            store.markClean();
        } catch (IOException e) {
            GearChecklist.LOGGER.error("No se pudo guardar el checklist en {}", file, e);
        }
        lastSave = System.currentTimeMillis();
    }

    /** Copia el progreso de este mundo a un archivo nuevo junto al original. Nulo si no hay sesión. */
    public Path backup() throws IOException {
        if (!isActive()) {
            return null;
        }
        flush();
        Path copy = file.resolveSibling(baseName(file) + "-respaldo-" + System.currentTimeMillis() + ".json");
        if (Files.exists(file)) {
            Files.copy(file, copy);
        } else {
            ProgressFile.write(copy, store.persistable(), identity);
        }
        return copy;
    }

    /** Borra todo el progreso de este mundo, también en el archivo. */
    public void reset() {
        if (!isActive()) {
            return;
        }
        store.load(Map.of());
        try {
            ProgressFile.write(file, Map.of(), identity);
        } catch (IOException e) {
            GearChecklist.LOGGER.error("No se pudo borrar el progreso en {}", file, e);
        }
    }

    private void start(Minecraft mc, Target target) {
        level = mc.level;
        identity = target.identity();
        scopeName = target.scope();
        file = target.file();
        try {
            ProgressFile.Loaded loaded = ProgressFile.read(file);
            if (loaded.identity() != null && !loaded.identity().equals(identity)) {
                Path own = file.resolveSibling(baseName(file) + "-" + shortHash(identity) + ".json");
                GearChecklist.LOGGER.warn("Checklist: {} es de otro mundo; se usa {}", file, own);
                file = own;
                loaded = ProgressFile.read(file);
            }
            GearChecklist.LOGGER.info("Checklist: progreso de esta sesión en {} ({})", file, identity);
            store.load(loaded.entries());
        } catch (IOException | RuntimeException e) {
            GearChecklist.LOGGER.error("Archivo de checklist dañado; se respalda y se empieza limpio: {}", file, e);
            backupBrokenFile();
            store.load(Map.of());
        }
        lastSave = System.currentTimeMillis();
    }

    private void stop() {
        flush();
        level = null;
        file = null;
        identity = null;
        scopeName = "";
        store.load(Map.of());
    }

    private void backupBrokenFile() {
        try {
            if (Files.exists(file)) {
                Files.move(file, file.resolveSibling(file.getFileName() + ".roto-" + System.currentTimeMillis()));
            }
        } catch (IOException e) {
            GearChecklist.LOGGER.error("No se pudo respaldar {}", file, e);
        }
    }

    /**
     * Carpeta y archivo de este mundo o servidor. Vacío si Minecraft todavía no entrega cuál es;
     * en ese caso no se carga nada y se reintenta en el siguiente tick.
     */
    private static Optional<Target> resolveTarget(Minecraft mc) {
        if (mc.player == null) {
            return Optional.empty();
        }
        MinecraftServer server = mc.getSingleplayerServer();
        ServerData remote = mc.getCurrentServer();
        String scope;
        String identityText;
        if (server != null) {
            Path worldPath = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            scope = "mundo-" + clean(String.valueOf(worldPath.getFileName()));
            identityText = "mundo:" + worldPath;
        } else if (remote != null && remote.ip != null) {
            scope = "servidor-" + clean(remote.ip);
            identityText = "servidor:" + remote.ip + "|" + remote.name;
        } else {
            return Optional.empty();
        }
        Path path = FMLPaths.CONFIGDIR.get()
                .resolve("gearchecklist")
                .resolve("progress")
                .resolve(scope)
                .resolve(mc.player.getUUID() + ".json");
        return Optional.of(new Target(scope, identityText, path));
    }

    private static String baseName(Path path) {
        return path.getFileName().toString().replace(".json", "");
    }

    private static String clean(String raw) {
        return raw.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    /** Cuatro bytes del SHA-256 en hexadecimal: un sufijo corto y estable para cada identidad. */
    private static String shortHash(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                out.append(String.format("%02x", digest[i] & 0xff));
            }
            return out.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
