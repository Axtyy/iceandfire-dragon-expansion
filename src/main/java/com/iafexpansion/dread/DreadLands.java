package com.iafexpansion.dread;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.entity.BlackFrostDragon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * The Dread Lands: the frozen realm Below, reached through a Dread Portal opened inside a Mausoleum.
 * Handles portals, travel both ways, the arrival shrines, Dread mob spawning and the Rimehold boss trigger.
 */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID)
public final class DreadLands {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(IafExpansion.MODID, "dread_lands"));
    private static final String RETURN_DIM = "iafexp_dread_return_dim";
    private static final String RETURN_POS = "iafexp_dread_return_pos";
    private static final String COOLDOWN = "iafexp_dread_portal_cd";
    /** How long Rimehold stays quiet after Black Frost falls (ticks). */
    public static final long BOSS_RESPAWN_TICKS = 72000L;

    private DreadLands() {
    }

    public static boolean isDread(Level level) {
        return level.dimension() == KEY;
    }

    // ---------------------------------------------------------------------------------------------- portals

    /** A Mausoleum is recognised by the amount of Dread stone around the spot. */
    public static boolean isInsideMausoleum(Level level, BlockPos pos) {
        int count = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-6, -3, -6), pos.offset(6, 4, 6))) {
            if (DragonUtils.isDreadBlock(level.getBlockState(p)) && ++count >= 40) {
                return true;
            }
        }
        return false;
    }

    /** Opens a two-block Dread Portal on top of a Dread block (Ice and Fire's portal block, capped with chiseled Dread stone). */
    public static boolean openPortal(Level level, BlockPos clicked, Direction face) {
        if (face != Direction.UP || !DragonUtils.isDreadBlock(level.getBlockState(clicked))) {
            return false;
        }
        BlockPos p0 = clicked.above();
        for (int i = 0; i < 3; i++) {
            if (!level.getBlockState(p0.above(i)).canBeReplaced()) {
                return false;
            }
        }
        level.setBlock(p0.above(2), IafBlockRegistry.DREAD_STONE_BRICKS_CHISELED.get().defaultBlockState(), 3);
        level.setBlock(p0.above(1), IafBlockRegistry.DREAD_PORTAL.get().defaultBlockState(), 3);
        level.setBlock(p0, IafBlockRegistry.DREAD_PORTAL.get().defaultBlockState(), 3);
        level.playSound(null, p0, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 0.6F);
        return true;
    }

    /**
     * True when the player is in a Dread Portal or pressed against its side. Ice and Fire's portal block is solid
     * (it never got a walk-through shape), so a player walking into it stops at its face and is never inside it.
     */
    public static boolean touchesPortal(Player player) {
        AABB reach = player.getBoundingBox().inflate(0.1, 0.0, 0.1);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ), BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            if (player.level().getBlockState(p).is(IafBlockRegistry.DREAD_PORTAL.get())) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------- travel

    /** Remembers where the player came from, makes sure Rimehold and an arrival shrine exist, and returns the arrival spot. */
    public static BlockPos prepareArrival(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel dread = server.getLevel(KEY);
        CompoundTag data = player.getPersistentData();
        data.putString(RETURN_DIM, player.level().dimension().location().toString());
        data.putLong(RETURN_POS, player.blockPosition().asLong());
        DreadData state = DreadData.get(server);
        state.ensureRimehold(dread);
        BlockPos shrine = state.shrineNear(dread, player.blockPosition().getX(), player.blockPosition().getZ());
        data.putLong(COOLDOWN, dread.getGameTime() + 100);
        return shrine.offset(0, 0, 2);
    }

    public static void enter(ServerPlayer player) {
        MinecraftServer server = player.server;
        ServerLevel dread = server.getLevel(KEY);
        if (dread == null) {
            return;
        }
        BlockPos arrival = prepareArrival(player);
        player.teleportTo(dread, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5, 180.0F, 0.0F);
        BlockPos citadel = DreadData.get(server).rimeholdCenter();
        player.displayClientMessage(Component.translatable("message.iafexpansion.dread_enter", citadel.getX(), citadel.getZ())
            .withStyle(ChatFormatting.DARK_AQUA), false);
    }

    public record Destination(ServerLevel level, BlockPos pos) {
    }

    /** Where a player leaving the Dread Lands goes: beside the portal they came through, or world spawn. */
    public static Destination returnDestination(ServerPlayer player) {
        MinecraftServer server = player.server;
        CompoundTag data = player.getPersistentData();
        ServerLevel target = null;
        if (data.contains(RETURN_DIM)) {
            target = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(data.getString(RETURN_DIM))));
        }
        BlockPos pos;
        if (target == null || isDread(target) || !data.contains(RETURN_POS)) {
            target = server.overworld();
            pos = target.getSharedSpawnPos();
        } else {
            pos = BlockPos.of(data.getLong(RETURN_POS));
        }
        target.getChunk(pos);
        data.putLong(COOLDOWN, target.getGameTime() + 100);
        return new Destination(target, besideOf(target, pos));
    }

    public static void leave(ServerPlayer player) {
        Destination d = returnDestination(player);
        player.teleportTo(d.level(), d.pos().getX() + 0.5, d.pos().getY(), d.pos().getZ() + 0.5, player.getYRot(), 0.0F);
    }

    /** A free spot next to a position (so a returning player does not land inside the portal again). */
    private static BlockPos besideOf(ServerLevel level, BlockPos pos) {
        int[][] offsets = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {3, 0}, {0, 3}};
        for (int[] o : offsets) {
            BlockPos p = pos.offset(o[0], 0, o[1]);
            for (int dy = -2; dy <= 3; dy++) {
                BlockPos q = p.above(dy);
                if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()
                    && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()
                    && !level.getBlockState(q).is(IafBlockRegistry.DREAD_PORTAL.get())) {
                    return q;
                }
            }
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    /** The little shrine players arrive at: a Dread stone platform with corner pillars and a return portal. */
    public static BlockPos buildShrine(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= level.getMinBuildHeight() + 2) {
            y = 70;
        }
        BlockPos base = new BlockPos(x, y, z);
        BlockState tile = IafBlockRegistry.DREAD_STONE_TILE.get().defaultBlockState();
        BlockState bricks = IafBlockRegistry.DREAD_STONE_BRICKS.get().defaultBlockState();
        BlockState stone = IafBlockRegistry.DREAD_STONE.get().defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos column = base.offset(dx, 0, dz);
                level.setBlock(column.below(), tile, 3);
                for (int d = 2; d < 10 && level.getBlockState(column.below(d)).getCollisionShape(level, column.below(d)).isEmpty(); d++) {
                    level.setBlock(column.below(d), stone, 3);
                }
                for (int h = 0; h < 5; h++) {
                    level.setBlock(column.above(h), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            for (int h = 0; h < 3; h++) {
                level.setBlock(base.offset(c[0], h, c[1]), bricks, 3);
            }
            level.setBlock(base.offset(c[0], 3, c[1]), IafBlockRegistry.DREAD_TORCH.get().defaultBlockState(), 3);
        }
        level.setBlock(base.above(2), IafBlockRegistry.DREAD_STONE_BRICKS_CHISELED.get().defaultBlockState(), 3);
        level.setBlock(base.above(1), IafBlockRegistry.DREAD_PORTAL.get().defaultBlockState(), 3);
        level.setBlock(base, IafBlockRegistry.DREAD_PORTAL.get().defaultBlockState(), 3);
        return base;
    }

    // ---------------------------------------------------------------------------------------------- events

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        Level level = player.level();
        if (player.getVehicle() == null && level.getGameTime() >= player.getPersistentData().getLong(COOLDOWN) && touchesPortal(player)) {
            if (isDread(level)) {
                leave(player);
            } else {
                enter(player);
            }
            return;
        }
        if (isDread(level) && player.tickCount % 20 == 0 && !player.isCreative()) {
            DreadData.get(player.server).checkBoss((ServerLevel) level, player);
        }
    }

    /** Only the Dread walk here: Ice and Fire's Dread mobs spawn everywhere in the dimension, normal animals do not. */
    @SubscribeEvent
    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        LevelAccessor accessor = event.getLevel();
        if (!(accessor instanceof Level level) || !isDread(level)) {
            return;
        }
        List<MobSpawnSettings.SpawnerData> existing = List.copyOf(event.getSpawnerDataList());
        if (event.getMobCategory() == MobCategory.MONSTER) {
            existing.forEach(event::removeSpawnerData);
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_THRALL.get(), 60, 1, 3));
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_GHOUL.get(), 35, 1, 2));
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_SCUTTLER.get(), 12, 1, 1));
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_BEAST.get(), 10, 1, 2));
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_KNIGHT.get(), 6, 1, 1));
            event.addSpawnerData(new MobSpawnSettings.SpawnerData(IafEntityRegistry.DREAD_LICH.get(), 2, 1, 1));
        } else if (event.getMobCategory() != MobCategory.MISC) {
            existing.forEach(event::removeSpawnerData);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BlackFrostDragon frost && frost.level() instanceof ServerLevel level && isDread(level)) {
            DreadData data = DreadData.get(level.getServer());
            if (frost.blockPosition().closerThan(data.rimeholdCenter(), 200)) {
                data.markDefeated(level.getGameTime());
                for (ServerPlayer p : level.players()) {
                    p.displayClientMessage(Component.translatable("message.iafexpansion.black_frost_defeated").withStyle(ChatFormatting.AQUA), false);
                }
            }
        }
    }

    static boolean blackFrostAlive(ServerLevel level, BlockPos center) {
        return !level.getEntitiesOfClass(BlackFrostDragon.class, new AABB(center).inflate(160), d -> d.isAlive() && !d.isModelDead()).isEmpty();
    }
}
