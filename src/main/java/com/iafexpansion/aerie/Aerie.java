package com.iafexpansion.aerie;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.entity.StormSovereignDragon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Function;

/**
 * The Aerie: the realm Above. Floating islands, reached by flying above height 250 with a Sky Feather.
 * Your dragon comes with you. Falling off an island drops you back into the Overworld sky, slowly.
 */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID)
public final class Aerie {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(IafExpansion.MODID, "aerie"));
    public static final int ENTRY_HEIGHT = 250;
    public static final long BOSS_RESPAWN_TICKS = 72000L;

    private Aerie() {
    }

    public static boolean isAerie(Level level) {
        return level.dimension() == KEY;
    }

    /** Teleporter that puts an entity at an exact spot (used to carry dragons between dimensions). */
    public record Destination(Vec3 pos) implements ITeleporter {
        @Override
        public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
            return new PortalInfo(this.pos, Vec3.ZERO, entity.getYRot(), entity.getXRot());
        }

        @Override
        public boolean playTeleportSound(ServerPlayer player, ServerLevel sourceWorld, ServerLevel destWorld) {
            return false;
        }
    }

    /** The nearest island top to a column, searching outward; builds a small landing if the sky there is empty. */
    public static BlockPos islandNear(ServerLevel aerie, int x, int z) {
        for (int r = 0; r <= 8; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int px = x + dx * 24, pz = z + dz * 24;
                    aerie.getChunk(px >> 4, pz >> 4);
                    int y = aerie.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz);
                    if (y > aerie.getMinBuildHeight() + 8 && aerie.getFluidState(new BlockPos(px, y - 1, pz)).isEmpty()) {
                        return new BlockPos(px, y, pz);
                    }
                }
            }
        }
        BlockPos landing = new BlockPos(x, 160, z);
        for (BlockPos p : BlockPos.betweenClosed(landing.offset(-2, -1, -2), landing.offset(2, -1, 2))) {
            aerie.setBlock(p, Blocks.CALCITE.defaultBlockState(), 3);
        }
        return landing;
    }

    /** Moves a player, and the tamed dragon they are riding, to a spot in another dimension. */
    public static void carry(ServerPlayer player, ServerLevel dest, Vec3 pos) {
        Entity mount = player.getVehicle();
        if (mount instanceof EntityDragonBase dragon && dragon.isOwnedBy(player)) {
            player.stopRiding();
            Entity moved = dragon.changeDimension(dest, new Destination(pos));
            player.teleportTo(dest, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
            if (moved != null) {
                dest.getServer().execute(() -> player.startRiding(moved, true));
            }
        } else {
            player.teleportTo(dest, pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
        }
    }

    public static boolean ascend(ServerPlayer player) {
        ServerLevel aerie = player.server.getLevel(KEY);
        if (aerie == null) {
            return false;
        }
        AerieData data = AerieData.get(player.server);
        data.ensureStormcrown(aerie);
        BlockPos island = islandNear(aerie, player.getBlockX(), player.getBlockZ());
        carry(player, aerie, Vec3.atBottomCenterOf(island).add(0, 1, 0));
        BlockPos crown = data.stormcrownCenter();
        player.displayClientMessage(Component.translatable("message.iafexpansion.aerie_enter", crown.getX(), crown.getZ())
            .withStyle(ChatFormatting.AQUA), false);
        return true;
    }

    /** Back to the Overworld, high in the sky, falling slowly. */
    public static void descend(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 900, 0, false, true));
        carry(player, overworld, new Vec3(player.getX(), 300, player.getZ()));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !isAerie(player.level())) {
            return;
        }
        // Falling off the islands: back to the Overworld sky instead of the void.
        if (player.getY() < player.level().getMinBuildHeight() + 6 && !player.isSpectator()) {
            descend(player);
            player.displayClientMessage(Component.translatable("message.iafexpansion.aerie_fell").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (player.tickCount % 20 == 0 && !player.isCreative() && !player.isSpectator()) {
            AerieData.get(player.server).checkBoss((ServerLevel) player.level(), player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof StormSovereignDragon sovereign && sovereign.level() instanceof ServerLevel level && isAerie(level)) {
            AerieData.get(level.getServer()).markDefeated(level.getGameTime());
            for (ServerPlayer p : level.players()) {
                p.displayClientMessage(Component.translatable("message.iafexpansion.storm_sovereign_defeated").withStyle(ChatFormatting.AQUA), false);
            }
        }
    }

    static boolean sovereignAlive(ServerLevel level, BlockPos center) {
        return !level.getEntitiesOfClass(StormSovereignDragon.class, new AABB(center).inflate(160), d -> d.isAlive() && !d.isModelDead()).isEmpty();
    }
}
