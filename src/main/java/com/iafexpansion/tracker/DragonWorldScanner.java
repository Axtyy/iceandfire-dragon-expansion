package com.iafexpansion.tracker;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * Finds every tamed dragon saved in the world files (all dimensions, loaded or not), so /dragons is complete even for dragons
 * that were tamed before the addon was installed and have not been loaded since.
 */
public final class DragonWorldScanner {
    /** A tamed dragon found on disk: its saved data and the dimension it is in. */
    public record Found(ResourceKey<Level> dimension, CompoundTag tag) {
    }

    private static final AtomicBoolean SCANNING = new AtomicBoolean(false);
    private static final Map<String, Boolean> IS_DRAGON_TYPE = new HashMap<>();
    private static volatile String lastResult = "not scanned yet";

    private DragonWorldScanner() {
    }

    public static boolean isScanning() {
        return SCANNING.get();
    }

    public static String lastResult() {
        return lastResult;
    }

    /**
     * Scans in the background. The disk reading happens off the server thread; turning the results into list entries happens
     * back on the server thread. When flushFirst is set, the world is saved first so the files are current.
     */
    public static boolean startScan(MinecraftServer server, boolean flushFirst, Runnable onDone) {
        if (!SCANNING.compareAndSet(false, true)) {
            return false;
        }
        if (flushFirst) {
            server.saveAllChunks(true, true, false);
        }
        List<ServerLevel> levels = new ArrayList<>();
        server.getAllLevels().forEach(levels::add);
        Path root = server.getWorldPath(LevelResource.ROOT);
        Thread thread = new Thread(() -> {
            List<Found> found;
            try {
                found = readTamedDragons(root, levels);
            } catch (Exception e) {
                IafExpansion.LOGGER.error("Dragon scan failed", e);
                found = List.of();
            }
            List<Found> result = found;
            server.execute(() -> {
                try {
                    int added = merge(server, result);
                    lastResult = result.size() + " tamed dragons found in the saved world (" + added + " added)";
                    IafExpansion.LOGGER.info("Dragon scan: {}", lastResult);
                } finally {
                    SCANNING.set(false);
                    if (onDone != null) {
                        onDone.run();
                    }
                }
            });
        }, "IaF Expansion dragon scan");
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    /**
     * Reads every entity region file of every dimension and returns the saved data of each tamed dragon.
     * Strictly read-only: the files are read as plain bytes (never opened for writing), so it is safe while the server runs.
     * A damaged chunk is skipped on its own.
     */
    public static List<Found> readTamedDragons(Path worldRoot, List<ServerLevel> levels) throws IOException {
        List<Found> found = new ArrayList<>();
        for (ServerLevel level : levels) {
            Path dir = DimensionType.getStorageFolder(level.dimension(), worldRoot).resolve("entities");
            if (!Files.isDirectory(dir)) {
                continue;
            }
            List<Path> regions;
            try (Stream<Path> files = Files.list(dir)) {
                regions = files.filter(p -> p.getFileName().toString().matches("r\\.-?\\d+\\.-?\\d+\\.mca")).toList();
            }
            for (Path regionPath : regions) {
                String[] parts = regionPath.getFileName().toString().split("\\.");
                int regionX = Integer.parseInt(parts[1]);
                int regionZ = Integer.parseInt(parts[2]);
                byte[] data;
                try {
                    data = Files.readAllBytes(regionPath);
                } catch (IOException e) {
                    IafExpansion.LOGGER.warn("Could not read {}", regionPath, e);
                    continue;
                }
                if (data.length < 8192) {
                    continue; // empty region
                }
                java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(data);
                for (int i = 0; i < 1024; i++) {
                    int location = buf.getInt(i * 4);
                    if (location == 0) {
                        continue;
                    }
                    long offset = (long) (location >>> 8) * 4096L;
                    ChunkPos pos = new ChunkPos(regionX * 32 + (i & 31), regionZ * 32 + (i >> 5));
                    try {
                        CompoundTag chunk = readChunk(data, buf, offset, dir, pos);
                        if (chunk != null) {
                            collect(chunk.getList("Entities", Tag.TAG_COMPOUND), level, found);
                        }
                    } catch (Exception e) {
                        IafExpansion.LOGGER.warn("Skipping unreadable entity chunk {} in {}: {}", pos, regionPath.getFileName(), e.toString());
                    }
                }
            }
        }
        return found;
    }

    /** Decodes one chunk's entity data from a region file's bytes (zlib, gzip, uncompressed, or an external .mcc file). */
    private static CompoundTag readChunk(byte[] data, java.nio.ByteBuffer buf, long offset, Path dir, ChunkPos pos) throws IOException {
        if (offset + 5 > data.length) {
            return null;
        }
        int length = buf.getInt((int) offset);
        int type = data[(int) offset + 4] & 0xFF;
        java.io.InputStream raw;
        if ((type & 0x80) != 0) {
            Path external = dir.resolve("c." + pos.x + "." + pos.z + ".mcc");
            if (!Files.exists(external)) {
                return null;
            }
            raw = Files.newInputStream(external, java.nio.file.StandardOpenOption.READ);
        } else {
            if (length <= 1 || offset + 4 + length > data.length) {
                return null;
            }
            raw = new java.io.ByteArrayInputStream(data, (int) offset + 5, length - 1);
        }
        java.io.InputStream in = switch (type & 0x7F) {
            case 1 -> new java.util.zip.GZIPInputStream(raw);
            case 2 -> new java.util.zip.InflaterInputStream(raw);
            case 3 -> raw;
            default -> null;
        };
        if (in == null) {
            raw.close();
            return null;
        }
        try (DataInputStream stream = new DataInputStream(new java.io.BufferedInputStream(in))) {
            return NbtIo.read(stream);
        }
    }

    /** Checks each saved entity (and anything riding it) for a tamed dragon. */
    private static void collect(ListTag entities, ServerLevel level, List<Found> out) {
        for (Tag t : entities) {
            CompoundTag entity = (CompoundTag) t;
            if (entity.hasUUID("Owner") && isDragonType(entity.getString("id"), level)) {
                out.add(new Found(level.dimension(), entity));
            }
            if (entity.contains("Passengers", Tag.TAG_LIST)) {
                collect(entity.getList("Passengers", Tag.TAG_COMPOUND), level, out);
            }
        }
    }

    /** Whether an entity id belongs to any Ice and Fire style dragon (including other addons' dragons). */
    private static boolean isDragonType(String id, ServerLevel level) {
        if (id.isEmpty()) {
            return false;
        }
        synchronized (IS_DRAGON_TYPE) {
            Boolean cached = IS_DRAGON_TYPE.get(id);
            if (cached != null) {
                return cached;
            }
        }
        boolean result = false;
        ResourceLocation key = ResourceLocation.tryParse(id);
        // Only consider Ice and Fire, the expansion, and other ids that look like dragons; never build unrelated modded mobs.
        boolean candidate = key != null && (key.getNamespace().equals("iceandfire") || key.getNamespace().equals(IafExpansion.MODID)
            || key.getPath().contains("dragon") || key.getPath().equals("black_frost"));
        EntityType<?> type = candidate ? ForgeRegistries.ENTITY_TYPES.getValue(key) : null;
        if (type != null && ForgeRegistries.ENTITY_TYPES.containsKey(key)) {
            // Build a throwaway instance once per type to see what class it is. It is never added to the world.
            try {
                MinecraftServer server = level.getServer();
                Entity probe = server.isSameThread() ? type.create(level) : server.submit(() -> type.create(level)).join();
                result = probe instanceof EntityDragonBase;
            } catch (Exception e) {
                IafExpansion.LOGGER.warn("Could not check entity type {} for the dragon list: {}", id, e.toString());
            }
        }
        synchronized (IS_DRAGON_TYPE) {
            IS_DRAGON_TYPE.put(id, result);
        }
        return result;
    }

    /**
     * Turns disk results into list entries (server thread). Dragons that are loaded right now keep their live data.
     * List entries for dragons that no longer exist anywhere are removed.
     */
    public static int merge(MinecraftServer server, List<Found> found) {
        DragonTracker tracker = DragonTracker.get(server);
        Set<UUID> present = new HashSet<>();
        int added = 0;
        for (Found f : found) {
            ServerLevel level = server.getLevel(f.dimension());
            if (level == null || !f.tag().hasUUID("UUID")) {
                continue;
            }
            UUID id = f.tag().getUUID("UUID");
            present.add(id);
            Entity live = level.getEntity(id);
            if (live instanceof EntityDragonBase dragon) {
                tracker.update(dragon);
                continue;
            }
            boolean known = tracker.all().stream().anyMatch(e -> e.id().equals(id));
            // Rebuild the dragon from its saved data (not added to the world) to read its type, color, name and stage.
            var restored = EntityType.create(f.tag(), level);
            if (restored.isPresent() && restored.get() instanceof EntityDragonBase dragon) {
                tracker.update(dragon);
                if (!known) {
                    added++;
                }
            }
        }
        // Anything loaded right now is present too.
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof EntityDragonBase dragon && dragon.isTame()) {
                    present.add(dragon.getUUID());
                    tracker.update(dragon);
                }
            }
        }
        for (DragonTracker.Entry entry : tracker.all()) {
            if (!present.contains(entry.id())) {
                tracker.forget(entry.id());
            }
        }
        return added;
    }
}
