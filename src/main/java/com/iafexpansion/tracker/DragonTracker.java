package com.iafexpansion.tracker;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Remembers every tamed dragon (Ice and Fire and Dragon Expansion) and where it was last seen,
 * so dragons in unloaded chunks can still be listed. Saved with the world.
 */
public class DragonTracker extends SavedData {
    private static final String NAME = "iafexpansion_tamed_dragons";

    public record Entry(UUID id, UUID owner, String type, String color, String name, int stage, boolean dead,
                        String dimension, BlockPos pos, long lastSeen) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("Id", this.id);
            tag.putUUID("Owner", this.owner);
            tag.putString("Type", this.type);
            tag.putString("Color", this.color);
            tag.putString("Name", this.name);
            tag.putInt("Stage", this.stage);
            tag.putBoolean("Dead", this.dead);
            tag.putString("Dimension", this.dimension);
            tag.putLong("Pos", this.pos.asLong());
            tag.putLong("LastSeen", this.lastSeen);
            return tag;
        }

        static Entry load(CompoundTag tag) {
            return new Entry(tag.getUUID("Id"), tag.getUUID("Owner"), tag.getString("Type"), tag.getString("Color"), tag.getString("Name"),
                tag.getInt("Stage"), tag.getBoolean("Dead"), tag.getString("Dimension"), BlockPos.of(tag.getLong("Pos")), tag.getLong("LastSeen"));
        }
    }

    private final Map<UUID, Entry> entries = new LinkedHashMap<>();

    public static DragonTracker get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DragonTracker::load, DragonTracker::new, NAME);
    }

    private static DragonTracker load(CompoundTag tag) {
        DragonTracker tracker = new DragonTracker();
        for (Tag t : tag.getList("Dragons", Tag.TAG_COMPOUND)) {
            Entry e = Entry.load((CompoundTag) t);
            tracker.entries.put(e.id(), e);
        }
        return tracker;
    }

    @NotNull
    @Override
    public CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        this.entries.values().forEach(e -> list.add(e.save()));
        tag.put("Dragons", list);
        return tag;
    }

    /** Records the dragon's current state, or forgets it if it is no longer tamed. */
    public void update(EntityDragonBase dragon) {
        UUID owner = dragon.getOwnerUUID();
        if (!dragon.isTame() || owner == null) {
            this.forget(dragon.getUUID());
            return;
        }
        var key = ForgeRegistries.ENTITY_TYPES.getKey(dragon.getType());
        String variant = dragon.getVariantName(dragon.getVariant());
        String color = variant == null ? "" : variant.replace("_", " ").trim();
        String name = dragon.hasCustomName() ? dragon.getCustomName().getString() : "";
        Entry entry = new Entry(dragon.getUUID(), owner, key == null ? "unknown" : key.toString(), color, name, dragon.getDragonStage(),
            dragon.isModelDead(), dragon.level().dimension().location().toString(), dragon.blockPosition(), dragon.level().getGameTime());
        Entry old = this.entries.put(dragon.getUUID(), entry);
        if (old == null || !old.pos().equals(entry.pos()) || !old.dimension().equals(entry.dimension()) || old.dead() != entry.dead()
            || !old.name().equals(entry.name()) || old.stage() != entry.stage()) {
            this.setDirty();
        }
    }

    public void forget(UUID id) {
        if (this.entries.remove(id) != null) {
            this.setDirty();
        }
    }

    public List<Entry> all() {
        List<Entry> list = new ArrayList<>(this.entries.values());
        list.sort(Comparator.comparing(Entry::type).thenComparing(Entry::name).thenComparing(Entry::color));
        return list;
    }

    public List<Entry> ownedBy(UUID owner) {
        return this.all().stream().filter(e -> e.owner().equals(owner)).toList();
    }
}
