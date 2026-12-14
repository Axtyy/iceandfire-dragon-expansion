package com.iafexpansion.dread;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.entity.BlackFrostDragon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** World state of the Dread Lands: where Rimehold stands, arrival shrines, and when Black Frost was last defeated. */
public class DreadData extends SavedData {
    private static final String NAME = "iafexpansion_dread_lands";
    private boolean rimeholdBuilt;
    private BlockPos rimehold = BlockPos.ZERO;
    private long defeatedAt = -1;
    private final List<BlockPos> shrines = new ArrayList<>();

    public static DreadData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DreadData::load, DreadData::new, NAME);
    }

    private static DreadData load(CompoundTag tag) {
        DreadData data = new DreadData();
        data.rimeholdBuilt = tag.getBoolean("RimeholdBuilt");
        data.rimehold = BlockPos.of(tag.getLong("Rimehold"));
        data.defeatedAt = tag.contains("DefeatedAt") ? tag.getLong("DefeatedAt") : -1;
        for (Tag t : tag.getList("Shrines", Tag.TAG_LONG)) {
            data.shrines.add(BlockPos.of(((LongTag) t).getAsLong()));
        }
        return data;
    }

    @NotNull
    @Override
    public CompoundTag save(@NotNull CompoundTag tag) {
        tag.putBoolean("RimeholdBuilt", this.rimeholdBuilt);
        tag.putLong("Rimehold", this.rimehold.asLong());
        tag.putLong("DefeatedAt", this.defeatedAt);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        this.shrines.forEach(p -> list.add(LongTag.valueOf(p.asLong())));
        tag.put("Shrines", list);
        return tag;
    }

    public BlockPos rimeholdCenter() {
        return this.rimehold;
    }

    public boolean isRimeholdBuilt() {
        return this.rimeholdBuilt;
    }

    /** Builds Rimehold at the centre of the Dread Lands the first time anyone arrives. */
    public void ensureRimehold(ServerLevel dread) {
        if (this.rimeholdBuilt) {
            return;
        }
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                dread.getChunk(cx, cz);
            }
        }
        int y = Math.max(dread.getSeaLevel() + 1, Math.min(150, dread.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0)));
        this.rimehold = new BlockPos(0, y, 0);
        RimeholdBuilder.build(dread, this.rimehold, dread.getRandom());
        this.rimeholdBuilt = true;
        this.setDirty();
        IafExpansion.LOGGER.info("Built Rimehold at {}", this.rimehold.toShortString());
    }

    /** Reuses an arrival shrine within 48 blocks of the target, or builds a new one. */
    public BlockPos shrineNear(ServerLevel dread, int x, int z) {
        for (BlockPos s : this.shrines) {
            if (Math.abs(s.getX() - x) <= 48 && Math.abs(s.getZ() - z) <= 48) {
                return s;
            }
        }
        BlockPos built = DreadLands.buildShrine(dread, x, z);
        this.shrines.add(built);
        this.setDirty();
        return built;
    }

    public void markDefeated(long gameTime) {
        this.defeatedAt = gameTime;
        this.setDirty();
    }

    /** When a player walks into Rimehold's courtyard, the Queen and Black Frost rise (unless recently defeated). */
    public void checkBoss(ServerLevel dread, ServerPlayer player) {
        if (!this.rimeholdBuilt || player.blockPosition().distSqr(this.rimehold) > 22 * 22) {
            return;
        }
        if (this.defeatedAt >= 0 && dread.getGameTime() - this.defeatedAt < DreadLands.BOSS_RESPAWN_TICKS) {
            return;
        }
        if (DreadLands.blackFrostAlive(dread, this.rimehold)) {
            return;
        }
        summonBoss(dread, player);
    }

    public void summonBoss(ServerLevel dread, ServerPlayer target) {
        BlackFrostDragon frost = BlackFrostDragon.summon(dread, this.rimehold.getX() + 0.5, this.rimehold.getY() + 14, this.rimehold.getZ() - 4.5);
        if (frost != null && target != null) {
            frost.setTarget(target);
        }
        for (ServerPlayer p : dread.players()) {
            p.displayClientMessage(Component.translatable("message.iafexpansion.rimehold_awakens").withStyle(ChatFormatting.DARK_AQUA), false);
        }
    }
}
