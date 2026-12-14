package com.iafexpansion.world;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostArch;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostBoulder;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.Tags;
import org.jetbrains.annotations.NotNull;

/**
 * A dragon roost for one element, built the same way as Ice and Fire's roosts (mound, hollow, converted surroundings,
 * boulders, arches, treasure piles, chest and a resident dragon) but with the element's own blocks.
 * Echo and Aurum get an underground lair instead, and Cinder builds on the Nether floor.
 */
public class ElementRoostFeature extends Feature<NoneFeatureConfiguration> {
    private final DragonElement element;

    public ElementRoostFeature(DragonElement element) {
        super(NoneFeatureConfiguration.CODEC);
        this.element = element;
    }

    private boolean underground() {
        return this.element == DragonElement.ECHO || this.element == DragonElement.AURUM;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        int chance = ExpansionConfig.ROOST_CHANCE.get(this.element).get();
        RandomSource random = context.random();
        WorldGenLevel level = context.level();
        if (chance <= 0 || random.nextInt(chance) != 0) {
            return false;
        }
        BlockPos o = context.origin();
        BlockPos origin = this.findOrigin(level, new BlockPos((o.getX() & ~15) + 8, o.getY(), (o.getZ() & ~15) + 8));
        if (origin == null || !IafWorldRegistry.isFarEnoughFromSpawn(level, origin)) {
            return false;
        }
        return this.generate(level, origin, random);
    }

    /** Builds the roost at an exact spot, skipping the spawn chance (used by tests). Origin is the top ground block. */
    public boolean generate(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (this.element == DragonElement.TWINFANG) {
            TWIN_SPLIT.set(origin.getX());
            try {
                return this.generateRoost(level, origin, random);
            } finally {
                TWIN_SPLIT.remove();
            }
        }
        return this.generateRoost(level, origin, random);
    }

    private boolean generateRoost(WorldGenLevel level, BlockPos origin, RandomSource random) {
        boolean male = random.nextBoolean();
        if (this.underground()) {
            int radius = 9 + random.nextInt(6);
            this.carveLair(level, origin, radius, random);
            for (int i = 0; i < 3 + random.nextInt(4); i++) {
                BlockPos at = this.floorBelow(level, origin.offset(random.nextInt(radius) - radius / 2, 2, random.nextInt(radius) - radius / 2));
                this.treasurePile(level, random, at);
            }
            this.placeChest(level, this.floorBelow(level, origin.offset(random.nextInt(5) - 2, 2, random.nextInt(5) - 2)), random);
            this.spawnDragon(level, this.floorBelow(level, origin.above(2)), radius, male, random);
            return true;
        }
        if (this.element == DragonElement.MATRIX) {
            this.buildAnomaly(level, origin, male, random);
            return true;
        }
        int radius = 12 + random.nextInt(8);
        this.generateSurface(level, origin, radius, random);
        this.generateShell(level, origin, radius, random);
        this.hollowOut(level, origin, radius - 2);
        this.generateDecoration(level, origin, Math.min(radius + 6, 23), male, random);
        this.spawnDragon(level, this.surface(level, origin), radius, male, random);
        return true;
    }

    // ---------------------------------------------------------------------------------------------- placement helpers

    /**
     * During world generation a feature may only write to its own chunk and the chunks right around it.
     * Writes beyond that are skipped instead of being refused (and logged) by Minecraft.
     */
    private static boolean canWrite(WorldGenLevel level, BlockPos pos) {
        if (level instanceof WorldGenRegion region) {
            net.minecraft.world.level.ChunkPos center = region.getCenter();
            return Math.abs((pos.getX() >> 4) - center.x) <= 1 && Math.abs((pos.getZ() >> 4) - center.z) <= 1;
        }
        return true;
    }

    private static boolean set(WorldGenLevel level, BlockPos pos, BlockState state) {
        Integer split = TWIN_SPLIT.get();
        if (split != null && pos.getX() >= split) {
            state = frostSide(state);
        }
        return canWrite(level, pos) && level.setBlock(pos, state, 2);
    }

    /** While a Twinfang roost generates: the x from which its blocks turn to their frozen half (per thread: features run in parallel). */
    private static final ThreadLocal<Integer> TWIN_SPLIT = new ThreadLocal<>();

    /** The frozen twin of a volcanic block, for the cold half of a Twinfang roost. */
    private static BlockState frostSide(BlockState state) {
        if (state.is(Blocks.NETHERRACK)) return Blocks.SNOW_BLOCK.defaultBlockState();
        if (state.is(Blocks.BLACKSTONE)) return Blocks.PACKED_ICE.defaultBlockState();
        if (state.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) return Blocks.PACKED_ICE.defaultBlockState();
        if (state.is(Blocks.MAGMA_BLOCK)) return Blocks.BLUE_ICE.defaultBlockState();
        if (state.is(Blocks.BASALT)) return Blocks.PACKED_ICE.defaultBlockState();
        if (state.getBlock() == IafBlockRegistry.GOLD_PILE.get()) {
            return IafBlockRegistry.SILVER_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, state.getValue(BlockGoldPile.LAYERS));
        }
        return state;
    }

    /** The worldgen-only heightmap is valid while a chunk generates; outside world generation use the live one. */
    private static Heightmap.Types surfaceMap(WorldGenLevel level) {
        return level instanceof WorldGenRegion ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.WORLD_SURFACE;
    }

    /** First open block above the ground at this column (or the floor below it in the Nether and caves). */
    private BlockPos surface(WorldGenLevel level, BlockPos pos) {
        if (this.element == DragonElement.CINDER || this.underground() || !(level instanceof WorldGenRegion)) {
            // Outside world generation (tests, commands) heightmaps can be stale: scan for the ground instead.
            return this.floorBelow(level, pos);
        }
        return level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, pos);
    }

    /** Walks to the first open block standing on something solid, near pos. */
    private BlockPos floorBelow(WorldGenLevel level, BlockPos pos) {
        BlockPos p = pos;
        for (int i = 0; i < 12 && !level.isEmptyBlock(p); i++) {
            p = p.above();
        }
        for (int i = 0; i < 24 && level.isEmptyBlock(p.below()) && p.getY() > level.getMinBuildHeight() + 1; i++) {
            p = p.below();
        }
        return p;
    }

    private BlockPos findOrigin(WorldGenLevel level, BlockPos origin) {
        if (this.element == DragonElement.CINDER) {
            for (int y = 100; y > 32; y--) {
                BlockPos p = new BlockPos(origin.getX(), y, origin.getZ());
                if (level.isEmptyBlock(p) && level.isEmptyBlock(p.above()) && level.isEmptyBlock(p.above(4))
                    && level.getBlockState(p.below()).isSolidRender(level, p.below()) && level.getFluidState(p.below()).isEmpty()) {
                    return p.below();
                }
            }
            return null;
        }
        if (this.underground()) {
            return origin;
        }
        BlockPos top = level.getHeightmapPos(surfaceMap(level), origin);
        if (top.getY() <= level.getMinBuildHeight() + 2 || level.isEmptyBlock(top.below())) {
            return null; // open void (between Aerie islands)
        }
        if (!level.getFluidState(top).isEmpty() || !level.getFluidState(top.below()).isEmpty()) {
            return null;
        }
        // Like Ice and Fire, build around the top ground block.
        return top.below();
    }

    private static double circularArea(int radius, int height) {
        double area = (radius + height + radius) * 0.333F + 0.5F;
        return Mth.floor(area * area);
    }

    private static double circularArea(int radius) {
        double area = (radius + radius) * 0.333F + 0.5F;
        return Mth.floor(area * area);
    }

    // ---------------------------------------------------------------------------------------------- element palette

    private BlockState transform(Block block) {
        return this.transform(block.defaultBlockState());
    }

    /** The element's version of each natural block (mirrors Ice and Fire's fire/ice/lightning roost palettes). */
    private BlockState transform(BlockState state) {
        boolean grass = state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.MYCELIUM) || state.is(Blocks.PODZOL)
            || state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.WARPED_NYLIUM);
        boolean path = state.is(Blocks.DIRT_PATH);
        boolean gravel = state.is(Tags.Blocks.GRAVEL);
        boolean dirt = state.is(BlockTags.DIRT) || state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND);
        boolean stone = state.is(Tags.Blocks.STONE) || state.is(Blocks.NETHERRACK) || (state.is(BlockTags.SAND) && this.element != DragonElement.DUNE);
        boolean cobble = state.is(Tags.Blocks.COBBLESTONE);
        boolean wood = state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS);
        boolean plant = state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(BlockTags.LEAVES)
            || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS) || state.is(Blocks.SNOW) || state.is(BlockTags.SAPLINGS);
        Block out = null;
        switch (this.element) {
            case BLOSSOM -> {
                if (grass || path || gravel) out = Blocks.MOSS_BLOCK;
                else if (dirt) out = Blocks.ROOTED_DIRT;
                else if (cobble) out = Blocks.MOSSY_COBBLESTONE;
                else if (stone) out = Blocks.MOSSY_STONE_BRICKS;
                else if (state.is(BlockTags.LEAVES)) out = Blocks.FLOWERING_AZALEA_LEAVES;
                else if (plant && !state.is(BlockTags.FLOWERS)) out = Blocks.AIR;
            }
            case TIDE -> {
                if (grass || path || dirt) out = Blocks.MUD;
                else if (gravel) out = Blocks.CLAY;
                else if (cobble) out = Blocks.PRISMARINE_BRICKS;
                else if (stone) out = Blocks.PRISMARINE;
                else if (wood) out = Blocks.STRIPPED_OAK_LOG;
                else if (plant) out = Blocks.AIR;
            }
            case DUNE -> {
                if (grass || path || gravel) out = Blocks.SAND;
                else if (dirt) out = Blocks.SANDSTONE;
                else if (cobble) out = Blocks.CUT_SANDSTONE;
                else if (stone) out = Blocks.SANDSTONE;
                else if (wood || plant) out = Blocks.AIR;
            }
            case TWINFANG -> {
                if (grass || path || dirt) out = Blocks.NETHERRACK;
                else if (gravel || stone) out = Blocks.BLACKSTONE;
                else if (cobble) out = Blocks.POLISHED_BLACKSTONE_BRICKS;
                else if (wood || plant || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) out = state.is(Blocks.SNOW_BLOCK) ? Blocks.NETHERRACK : Blocks.AIR;
            }
            case CINDER -> {
                if (grass || path || dirt) out = Blocks.NETHERRACK;
                else if (gravel) out = Blocks.BLACKSTONE;
                else if (cobble) out = Blocks.POLISHED_BLACKSTONE_BRICKS;
                else if (stone) out = Blocks.BLACKSTONE;
                else if (wood || plant || state.is(BlockTags.WART_BLOCKS)) out = Blocks.AIR;
            }
            case TEMPEST -> {
                if (grass || path) out = Blocks.SNOW_BLOCK;
                else if (dirt) out = Blocks.PACKED_ICE;
                else if (gravel || stone) out = Blocks.CALCITE;
                else if (cobble) out = Blocks.DIORITE;
                else if (wood || plant) out = Blocks.AIR;
            }
            case STARFALL -> {
                if (grass || path || gravel) out = Blocks.CALCITE;
                else if (dirt) out = Blocks.SMOOTH_BASALT;
                else if (cobble) out = Blocks.AMETHYST_BLOCK;
                else if (stone) out = Blocks.SMOOTH_BASALT;
                else if (wood || plant) out = Blocks.AIR;
            }
            case ECLIPSE -> {
                if (grass) out = Blocks.PODZOL;
                else if (path || dirt) out = Blocks.COARSE_DIRT;
                else if (gravel) out = Blocks.TUFF;
                else if (cobble || stone) out = Blocks.COBBLED_DEEPSLATE;
                else if (plant && !state.is(BlockTags.LEAVES)) out = Blocks.AIR;
            }
            default -> {
            }
        }
        return out != null ? out.defaultBlockState() : state;
    }

    /** Block for the small heaps scattered around a roost (Ice and Fire uses ash for fire roosts). */
    private Block heapBlock() {
        return switch (this.element) {
            case BLOSSOM -> Blocks.FLOWERING_AZALEA_LEAVES;
            case TIDE -> Blocks.PRISMARINE;
            case DUNE -> Blocks.SANDSTONE;
            case CINDER, TWINFANG -> Blocks.MAGMA_BLOCK;
            case TEMPEST -> Blocks.PACKED_ICE;
            case ECLIPSE -> Blocks.CRYING_OBSIDIAN;
            case STARFALL -> Blocks.AMETHYST_BLOCK;
            default -> Blocks.COBBLESTONE;
        };
    }

    /** Small things placed on top of the converted ground. */
    private void decorateTop(WorldGenLevel level, BlockPos ground, RandomSource random) {
        BlockPos above = ground.above();
        if (!level.isEmptyBlock(above)) {
            return;
        }
        BlockState base = level.getBlockState(ground);
        switch (this.element) {
            case BLOSSOM -> {
                if (base.is(Blocks.MOSS_BLOCK)) {
                    int r = random.nextInt(14);
                    if (r < 4) {
                        set(level, above, Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4))
                            .setValue(PinkPetalsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
                    } else if (r == 4) {
                        set(level, above, Blocks.PINK_TULIP.defaultBlockState());
                    } else if (r == 5) {
                        set(level, above, Blocks.ALLIUM.defaultBlockState());
                    } else if (r == 6) {
                        set(level, above, Blocks.FLOWERING_AZALEA.defaultBlockState());
                    } else if (r == 7) {
                        set(level, above, Blocks.MOSS_CARPET.defaultBlockState());
                    }
                }
            }
            case TIDE -> {
                if (base.is(Blocks.MUD) && random.nextInt(25) == 0) {
                    set(level, above, Blocks.SEA_PICKLE.defaultBlockState());
                }
            }
            case DUNE -> {
                if (base.is(Blocks.SAND) && random.nextInt(30) == 0) {
                    set(level, above, Blocks.DEAD_BUSH.defaultBlockState());
                }
            }
            case CINDER -> {
                if (base.isSolidRender(level, ground) && random.nextInt(12) == 0) {
                    set(level, above, Blocks.FIRE.defaultBlockState());
                }
            }
            case TEMPEST -> {
                if (base.is(Blocks.SNOW_BLOCK) && random.nextInt(3) == 0) {
                    set(level, above, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + random.nextInt(2)));
                }
            }
            case TWINFANG -> {
                if (base.is(Blocks.NETHERRACK) && random.nextInt(10) == 0) {
                    set(level, ground, Blocks.MAGMA_BLOCK.defaultBlockState());
                } else if (base.is(Blocks.SNOW_BLOCK) && random.nextInt(3) == 0) {
                    set(level, above, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + random.nextInt(2)));
                }
            }
            case STARFALL -> {
                if (base.is(Blocks.CALCITE)) {
                    int r = random.nextInt(30);
                    if (r == 0) set(level, above, Blocks.AMETHYST_CLUSTER.defaultBlockState());
                    else if (r == 1) set(level, ground, Blocks.GLOWSTONE.defaultBlockState());
                    else if (r == 2) set(level, above, Blocks.LARGE_AMETHYST_BUD.defaultBlockState());
                }
            }
            case ECLIPSE -> {
                if (base.is(Blocks.PODZOL) && random.nextInt(35) == 0) {
                    set(level, above, Blocks.WITHER_ROSE.defaultBlockState());
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- the roost (Ice and Fire layout)

    private void generateSurface(WorldGenLevel level, BlockPos origin, int radius, RandomSource random) {
        int height = 2;
        double area = circularArea(radius, height);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, 0, -radius), origin.offset(radius, height, radius))) {
            int dy = pos.getY() - origin.getY();
            if (pos.distSqr(origin) <= area && dy < 2 + random.nextInt(height) && !level.isEmptyBlock(pos.below())) {
                set(level, pos, level.isEmptyBlock(pos.above()) ? this.transform(Blocks.GRASS_BLOCK) : this.transform(Blocks.DIRT));
            }
        }
    }

    private void generateShell(WorldGenLevel level, BlockPos origin, int radius, RandomSource random) {
        int height = radius / 5;
        double area = circularArea(radius, height);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -height, -radius), origin.offset(radius, 1, radius))) {
            double d = pos.distSqr(origin);
            if (d < area) {
                set(level, pos, random.nextBoolean() ? this.transform(Blocks.GRAVEL) : this.transform(Blocks.DIRT));
            } else if (d == area) {
                set(level, pos, this.transform(Blocks.COBBLESTONE));
            }
        }
    }

    private void hollowOut(WorldGenLevel level, BlockPos origin, int radius) {
        int height = 2;
        double area = circularArea(radius, height);
        BlockPos up = origin.above(height - 1);
        for (BlockPos pos : BlockPos.betweenClosed(up.offset(-radius, 0, -radius), up.offset(radius, height, radius))) {
            if (pos.distSqr(origin) <= area) {
                set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private void generateDecoration(WorldGenLevel level, BlockPos origin, int radius, boolean male, RandomSource random) {
        int height = radius / 5;
        double area = circularArea(radius, height);
        Block cobble = this.transform(Blocks.COBBLESTONE).getBlock();
        for (BlockPos mutable : BlockPos.betweenClosed(origin.offset(-radius, -height, -radius), origin.offset(radius, height, radius))) {
            BlockPos pos = mutable.immutable();
            double dist = pos.distSqr(origin);
            if (dist > area) {
                continue;
            }
            double distance = dist / area;
            if (random.nextDouble() > distance * 0.5) {
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && !(state.getBlock() instanceof BaseEntityBlock) && state.getDestroySpeed(level, pos) >= 0.0F) {
                    BlockState transformed = this.transform(state);
                    if (transformed != state) {
                        set(level, pos, transformed);
                    }
                }
            }
        }
        // Column decorations: each is placed on the real ground of its own x/z, so nothing floats on slopes.
        int r = (int) Math.sqrt(area);
        for (BlockPos mutable : BlockPos.betweenClosed(origin.offset(-r, 0, -r), origin.offset(r, 0, r))) {
            BlockPos pos = mutable.immutable();
            double distance = pos.distSqr(origin) / area;
            if (distance > 1.0) {
                continue;
            }
            BlockPos top = this.surface(level, pos);
            if (distance < 0.9) {
                this.decorateTop(level, top.below(), random);
            }
            if (random.nextInt(250) == 0) {
                this.heap(level, random, top, this.heapBlock());
            }
            if (distance > 0.5 && random.nextInt(250) == 0 && canWrite(level, top.offset(4, 0, 4)) && canWrite(level, top.offset(-4, 0, -4))) {
                new WorldGenRoostBoulder(cobble, random.nextInt(3), true).generate(level, random, top);
            }
            if (distance < 0.3 && random.nextInt(male ? 40 : 60) == 0) {
                this.treasurePile(level, random, top);
            }
            if (distance < 0.3 && random.nextInt(male ? 120 : 170) == 0) {
                this.placeChest(level, top, random);
            }
            if (random.nextInt(1200) == 0 && canWrite(level, top.offset(8, 0, 8)) && canWrite(level, top.offset(-8, 0, -8))) {
                new WorldGenRoostArch(cobble).generate(level, random, top);
            }
        }
    }

    /** A small dome of one block (Ice and Fire's roost pile). */
    private void heap(WorldGenLevel level, RandomSource random, BlockPos position, Block block) {
        int radius = random.nextInt(4);
        for (int i = 0; i < radius; i++) {
            int layer = radius - i;
            double area = circularArea(radius);
            BlockPos up = position.above(i);
            for (BlockPos p : BlockPos.betweenClosed(up.offset(-layer, 0, -layer), up.offset(layer, 0, layer))) {
                if (p.distSqr(position) <= area) {
                    set(level, p, block.defaultBlockState());
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- treasure, chest, dragon

    private Block pileBlock() {
        if (this.element == DragonElement.AURUM) {
            return IafBlockRegistry.GOLD_PILE.get();
        }
        return switch (this.element.family) {
            case FIRE -> IafBlockRegistry.GOLD_PILE.get();
            case ICE -> IafBlockRegistry.SILVER_PILE.get();
            case LIGHTNING -> IafBlockRegistry.COPPER_PILE.get();
        };
    }

    /** Layered treasure heap (Ice and Fire's generateTreasurePile), each column placed on its own ground. */
    private void treasurePile(WorldGenLevel level, RandomSource random, BlockPos origin) {
        Block pile = this.pileBlock();
        int layers = this.element == DragonElement.AURUM ? 3 + random.nextInt(2) : 1 + random.nextInt(3);
        for (int i = 0; i < layers; i++) {
            int radius = layers - i;
            double area = circularArea(radius);
            for (BlockPos column : BlockPos.betweenClosed(origin.offset(-radius, 0, -radius), origin.offset(radius, 0, radius))) {
                if (column.distSqr(origin) > area) {
                    continue;
                }
                BlockPos at = this.surface(level, column.immutable());
                BlockState there = level.getBlockState(at);
                BlockState below = level.getBlockState(at.below());
                if (below.getBlock() instanceof BlockGoldPile) {
                    set(level, at.below(), pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, 8));
                    if (there.isAir()) {
                        set(level, at, pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, 1 + random.nextInt(7)));
                    }
                } else if ((there.isAir() || there.canBeReplaced()) && below.isSolidRender(level, at.below())) {
                    set(level, at, pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, 1 + random.nextInt(7)));
                }
            }
        }
        if (this.element == DragonElement.AURUM && random.nextBoolean()) {
            BlockPos at = this.surface(level, origin);
            if (level.getBlockState(at.below()).getBlock() instanceof BlockGoldPile) {
                set(level, at.below(), Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
    }

    private void placeChest(WorldGenLevel level, BlockPos pos, RandomSource random) {
        if (!(level.isEmptyBlock(pos) || level.getBlockState(pos).canBeReplaced()) || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
            return;
        }
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (set(level, pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing))
            && level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            String table = switch (this.element.family) {
                case FIRE -> "chest/fire_dragon_roost";
                case ICE -> "chest/ice_dragon_roost";
                case LIGHTNING -> "chest/lightning_dragon_roost";
            };
            chest.setLootTable(new ResourceLocation("iceandfire", table), random.nextLong());
        }
    }

    private void spawnDragon(WorldGenLevel level, BlockPos at, int radius, boolean male, RandomSource random) {
        EntityDragonBase dragon = ModEntities.dragon(this.element).create(level.getLevel());
        if (dragon == null) {
            return;
        }
        dragon.setGender(male);
        dragon.growDragon(40 + radius);
        dragon.setAgingDisabled(true);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setVariant(random.nextInt(this.element.colorCount()));
        dragon.absMoveTo(at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        dragon.homePos = new HomePosition(at, level.getLevel());
        dragon.hasHomePosition = true;
        dragon.setHunger(50);
        dragon.setInSittingPose(true);
        level.addFreshEntity(dragon);
    }

    // ---------------------------------------------------------------------------------------------- Matrix anomaly

    /**
     * The Matrix dragon's home: a disc of "corrupted" ground (black with green pixels), glowing data pillars,
     * and a glitched cube hanging in the air above the sleeping dragon.
     */
    private void buildAnomaly(WorldGenLevel level, BlockPos origin, boolean male, RandomSource random) {
        int radius = 10 + random.nextInt(4);
        int r2 = radius * radius;
        // Corrupted ground.
        for (BlockPos column : BlockPos.betweenClosed(origin.offset(-radius, 0, -radius), origin.offset(radius, 0, radius))) {
            BlockPos pos = column.immutable();
            int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ();
            int d = dx * dx + dz * dz;
            if (d > r2 || (d > r2 * 0.7 && random.nextInt(3) == 0)) {
                continue;
            }
            BlockPos top = this.surface(level, pos);
            BlockPos ground = top.below();
            if (level.getBlockState(ground).getDestroySpeed(level, ground) < 0 || !level.getFluidState(ground).isEmpty()) {
                continue;
            }
            int pick = random.nextInt(12);
            set(level, ground, (pick == 0 ? Blocks.LIME_CONCRETE : pick < 3 ? Blocks.GREEN_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState());
            if (level.getBlockState(top).canBeReplaced()) {
                set(level, top, Blocks.AIR.defaultBlockState());
            }
        }
        // Data pillars around the edge.
        int pillars = 8 + random.nextInt(6);
        for (int i = 0; i < pillars; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = radius * (0.55 + random.nextDouble() * 0.4);
            BlockPos base = this.surface(level, origin.offset((int) Math.round(Math.cos(angle) * dist), 0, (int) Math.round(Math.sin(angle) * dist)));
            int height = 2 + random.nextInt(7);
            for (int h = 0; h < height; h++) {
                BlockState block = h == height - 1 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState()
                    : (h % 2 == 0 ? Blocks.BLACK_CONCRETE : Blocks.LIME_STAINED_GLASS).defaultBlockState();
                set(level, base.above(h), block);
            }
        }
        // The floating glitched cube.
        BlockPos center = this.surface(level, origin).above(11 + random.nextInt(4));
        int half = 3;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-half, -half, -half), center.offset(half, half, half))) {
            int ax = Math.abs(pos.getX() - center.getX()), ay = Math.abs(pos.getY() - center.getY()), az = Math.abs(pos.getZ() - center.getZ());
            int onFaces = (ax == half ? 1 : 0) + (ay == half ? 1 : 0) + (az == half ? 1 : 0);
            if (onFaces == 0) {
                continue;
            }
            BlockState block;
            if (onFaces >= 2) {
                block = Blocks.BLACK_CONCRETE.defaultBlockState();
            } else if (random.nextInt(4) == 0) {
                continue; // missing pixel
            } else {
                block = (random.nextInt(5) == 0 ? Blocks.GREEN_STAINED_GLASS : Blocks.LIME_STAINED_GLASS).defaultBlockState();
            }
            set(level, pos.immutable(), block);
        }
        set(level, center, Blocks.VERDANT_FROGLIGHT.defaultBlockState());
        // Hoard, chest and the resident dragon.
        for (int i = 0; i < 3 + random.nextInt(3); i++) {
            this.treasurePile(level, random, origin.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
        }
        this.placeChest(level, this.surface(level, origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2)), random);
        this.spawnDragon(level, this.surface(level, origin), radius, male, random);
    }

    // ---------------------------------------------------------------------------------------------- underground lairs

    private void carveLair(WorldGenLevel level, BlockPos origin, int radius, RandomSource random) {
        int rx = radius, ry = Math.max(5, radius / 2 + 1);
        BlockState floor = this.element == DragonElement.ECHO ? Blocks.SCULK.defaultBlockState() : Blocks.SMOOTH_BASALT.defaultBlockState();
        BlockPos center = origin.above(ry - 2);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-rx - 1, -ry - 1, -rx - 1), center.offset(rx + 1, ry + 1, rx + 1))) {
            double dx = (pos.getX() - center.getX()) / (double) rx;
            double dy = (pos.getY() - center.getY()) / (double) ry;
            double dz = (pos.getZ() - center.getZ()) / (double) rx;
            double d = dx * dx + dy * dy + dz * dz;
            BlockState state = level.getBlockState(pos);
            if (state.getDestroySpeed(level, pos) < 0 || state.hasBlockEntity() || pos.getY() <= level.getMinBuildHeight() + 2) {
                continue;
            }
            if (d < 1.0 && pos.getY() > origin.getY() - 1) {
                set(level, pos, Blocks.CAVE_AIR.defaultBlockState());
            } else if (d < 1.35 && !state.isAir() && state.getFluidState().isEmpty()) {
                if (pos.getY() <= origin.getY() - 1) {
                    set(level, pos, floor);
                } else if (this.element == DragonElement.AURUM && random.nextInt(12) == 0) {
                    set(level, pos, Blocks.RAW_GOLD_BLOCK.defaultBlockState());
                } else if (this.element == DragonElement.ECHO && random.nextInt(4) == 0) {
                    set(level, pos, Blocks.SCULK.defaultBlockState());
                }
            }
        }
        if (this.element == DragonElement.ECHO) {
            for (int i = 0; i < 3; i++) {
                BlockPos p = this.floorBelow(level, origin.offset(random.nextInt(rx) - rx / 2, 2, random.nextInt(rx) - rx / 2));
                if (level.isEmptyBlock(p)) {
                    set(level, p, Blocks.SCULK_SHRIEKER.defaultBlockState());
                }
            }
        }
    }
}
