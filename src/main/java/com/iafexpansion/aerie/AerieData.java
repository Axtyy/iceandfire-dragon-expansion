package com.iafexpansion.aerie;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.entity.StormSovereignDragon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

/** World state of the Aerie: the Stormcrown and when the Storm Sovereign was last defeated. */
public class AerieData extends SavedData {
    private static final String NAME = "iafexpansion_aerie";
    public static final BlockPos CROWN = new BlockPos(0, 205, 0);
    private boolean built;
    private long defeatedAt = -1;

    public static AerieData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(AerieData::load, AerieData::new, NAME);
    }

    private static AerieData load(CompoundTag tag) {
        AerieData data = new AerieData();
        data.built = tag.getBoolean("StormcrownBuilt");
        data.defeatedAt = tag.contains("DefeatedAt") ? tag.getLong("DefeatedAt") : -1;
        return data;
    }

    @NotNull
    @Override
    public CompoundTag save(@NotNull CompoundTag tag) {
        tag.putBoolean("StormcrownBuilt", this.built);
        tag.putLong("DefeatedAt", this.defeatedAt);
        return tag;
    }

    public BlockPos stormcrownCenter() {
        return CROWN;
    }

    public boolean isBuilt() {
        return this.built;
    }

    public void ensureStormcrown(ServerLevel aerie) {
        if (this.built) {
            return;
        }
        for (int cx = -2; cx <= 2; cx++) {
            for (int cz = -2; cz <= 2; cz++) {
                aerie.getChunk(cx, cz);
            }
        }
        StormcrownBuilder.build(aerie, CROWN, aerie.getRandom());
        this.built = true;
        this.setDirty();
        IafExpansion.LOGGER.info("Built the Stormcrown at {}", CROWN.toShortString());
    }

    public void markDefeated(long gameTime) {
        this.defeatedAt = gameTime;
        this.setDirty();
    }

    public void checkBoss(ServerLevel aerie, ServerPlayer player) {
        if (!this.built || player.blockPosition().distSqr(CROWN) > 26 * 26) {
            return;
        }
        if (this.defeatedAt >= 0 && aerie.getGameTime() - this.defeatedAt < Aerie.BOSS_RESPAWN_TICKS) {
            return;
        }
        if (Aerie.sovereignAlive(aerie, CROWN)) {
            return;
        }
        this.summonBoss(aerie, player);
    }

    public void summonBoss(ServerLevel aerie, ServerPlayer target) {
        StormSovereignDragon sovereign = StormSovereignDragon.summon(aerie, CROWN.getX() + 0.5, CROWN.getY() + 3, CROWN.getZ() + 0.5);
        if (sovereign != null && target != null) {
            sovereign.setTarget(target);
        }
        for (ServerPlayer p : aerie.players()) {
            p.displayClientMessage(Component.translatable("message.iafexpansion.storm_sovereign_awakens").withStyle(ChatFormatting.AQUA), false);
        }
    }
}
