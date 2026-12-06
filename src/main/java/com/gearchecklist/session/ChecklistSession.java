package com.gearchecklist.session;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogBuilder;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.ProgressSummary;
import com.gearchecklist.persistence.ProgressFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Progreso activo. Se carga al entrar a un mundo o servidor y se guarda al salir
 * y cada 30 segundos mientras haya cambios.
 */
public final class ChecklistSession {

    private static final long SAVE_INTERVAL_MS = 30_000L;
    private static final ChecklistSession INSTANCE = new ChecklistSession();
    private static Catalog catalog;

    private final ProgressStore store = new ProgressStore();
    private Level level;
    private Path file;
    private long lastSave;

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

    public ProgressSummary summary() {
        List<ItemStatus> statuses = new ArrayList<>();
        for (String id : catalog().ids()) {
            statuses.add(store.get(id).status());
        }
        return ProgressSummary.of(statuses);
    }

    /** Llamar una vez por tick del cliente. Arranca la sesión al entrar y la cierra al salir. */
    public void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            if (isActive()) {
                stop();
            }
            return;
        }
        if (mc.level != level) {
            if (isActive()) {
                stop();
            }
            start(mc);
        }
        if (store.isDirty() && System.currentTimeMillis() - lastSave >= SAVE_INTERVAL_MS) {
            flush();
        }
    }

    public void flush() {
        if (!isActive() || !store.isDirty()) {
            return;
        }
        try {
            ProgressFile.write(file, store.persistable());
            store.markClean();
        } catch (IOException e) {
            GearChecklist.LOGGER.error("No se pudo guardar el checklist en {}", file, e);
        }
        lastSave = System.currentTimeMillis();
    }

    private void start(Minecraft mc) {
        level = mc.level;
        file = resolveFile(mc);
        try {
            store.load(ProgressFile.read(file));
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

    /** config/gearchecklist/progress/&lt;mundo o servidor&gt;/&lt;uuid del jugador&gt;.json */
    private static Path resolveFile(Minecraft mc) {
        String scope;
        MinecraftServer server = mc.getSingleplayerServer();
        ServerData remote = mc.getCurrentServer();
        if (server != null) {
            Path worldPath = server.getWorldPath(LevelResource.ROOT);
            scope = "mundo-" + clean(String.valueOf(worldPath.getFileName()));
        } else if (remote != null) {
            scope = "servidor-" + clean(remote.ip);
        } else {
            scope = "otro";
        }
        return FMLPaths.CONFIGDIR.get()
                .resolve("gearchecklist")
                .resolve("progress")
                .resolve(scope)
                .resolve(mc.player.getUUID() + ".json");
    }

    private static String clean(String raw) {
        return raw.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
