package com.iafexpansion.world;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A dragon den: the element's version of Ice and Fire's dragon caves. A sealed cavern lined with the element's stone
 * and ores, hung with stalactites, its floor heaped with treasure, home to a sleeping stage 4 or 5 dragon.
 * <p>
 * Roosts hold young (stage 3) dragons. Dens are where the adults live: harvesting the body of an adult female
 * (stage 4+) drops an egg, so dens are how a player gets their first egg of each element.
 */
public class ElementDenFeature extends Feature<NoneFeatureConfiguration> {
    /** Ice and Fire: stage 4 starts at 75 days, stage 5 at 100. Dens hold dragons aged 75 to 124 days, like its caves. */
    public static final int MIN_AGE = 75;
    public static final int MAX_AGE = 124;

    private static final TagKey<Block> COMMON_ORES = blockTag("dragon_cave_common_ores");
    private static final TagKey<Block> UNCOMMON_ORES = blockTag("dragon_cave_uncommon_ores");
    private static final TagKey<Block> RARE_ORES = blockTag("dragon_cave_rare_ores");
    /** Ice and Fire places an ore in 1 of this many cave wall blocks (its oreToStoneRatioForDragonCaves default + 1). */
    private static final int ORE_RATIO = 46;
    /** Ice and Fire: 1 in this many floor blocks gets treasure in a male's den, half as often in a female's. */
    private static final int GOLD_AMOUNT = 4;

    private final DragonElement element;

    public ElementDenFeature(DragonElement element) {
        super(NoneFeatureConfiguration.CODEC);
        this.element = element;
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation("iceandfire", path));
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        int chance = ExpansionConfig.DEN_CHANCE.get(this.element).get();
        RandomSource random = context.random();
        WorldGenLevel level = context.level();
        if (chance <= 0 || random.nextInt(chance) != 0) {
            return false;
        }
        BlockPos o = context.origin();
        int age = MIN_AGE + random.nextInt(MAX_AGE - MIN_AGE + 1);
        int radius = radiusFor(age, random);
        BlockPos center = this.findCenter(level, new BlockPos((o.getX() & ~15) + 8, o.getY(), (o.getZ() & ~15) + 8), radius, random);
        if (center == null || !IafWorldRegistry.isFarEnoughFromSpawn(level, center)) {
            return false;
        }
        this.build(level, center, radius, age, random.nextBoolean(), random);
        return true;
    }

    /** Builds a den around this exact center, skipping the spawn chance and site checks (used by tests). Returns the dragon. */
    public EntityDragonBase generate(WorldGenLevel level, BlockPos center, RandomSource random, boolean male) {
        int age = MIN_AGE + random.nextInt(MAX_AGE - MIN_AGE + 1);
        return this.build(level, center, radiusFor(age, random), age, male, random);
    }

    /** Bigger dragons get bigger dens: 9 to 14 blocks, small enough to stay inside what a feature may write. */
    private static int radiusFor(int age, RandomSource random) {
        return 9 + (age - MIN_AGE) / 12 + random.nextInt(2);
    }

    // ---------------------------------------------------------------------------------------------- choosing the site

    private BlockPos findCenter(WorldGenLevel level, BlockPos column, int radius, RandomSource random) {
        int min = level.getMinBuildHeight();
        int y;
        if (this.element == DragonElement.ECHO || this.element == DragonElement.CINDER) {
            // Placed at a height inside the Deep Dark / the Nether's netherrack by the placed feature.
            y = column.getY();
        } else {
            // Like Ice and Fire: well below the lowest ground (or sea floor) around the chunk.
            Heightmap.Types floorMap = level instanceof WorldGenRegion ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.OCEAN_FLOOR;
            int lowest = Integer.MAX_VALUE;
            boolean voidBelow = false;
            for (int dx = -10; dx < 10; dx += 3) {
                for (int dz = -10; dz < 10; dz += 3) {
                    int h = level.getHeight(floorMap, column.getX() + dx, column.getZ() + dz);
                    if (h <= min + 2) {
                        voidBelow = true; // open sky below an Aerie island's edge
                    } else {
                        lowest = Math.min(lowest, h);
                    }
                }
            }
            if (lowest == Integer.MAX_VALUE) {
                return null;
            }
            if (voidBelow) {
                // Floating island: tuck the den into the island's core, just below its surface.
                y = level.getHeight(floorMap, column.getX(), column.getZ()) - radius - 4;
            } else {
                y = lowest - 16 - random.nextInt(24);
            }
        }
        if (y - radius / 2 - 3 <= min + 2) {
            return null;
        }
        BlockPos center = new BlockPos(column.getX(), y, column.getZ());
        return isEnclosed(level, center, radius + 3) ? center : null;
    }

    /**
     * True when the den would sit inside solid ground: of 26 points around the cave, at most 5 may be open air.
     * Water and lava count as enclosed: the den's walls seal them out.
     */
    private static boolean isEnclosed(WorldGenLevel level, BlockPos center, int distance) {
        int open = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    BlockPos p = center.offset((int) Math.round(dx / len * distance), (int) Math.round(dy / len * distance * (dy < 0 ? 0.5 : 1.0)),
                        (int) Math.round(dz / len * distance));
                    if (level.getBlockState(p).isAir()) {
                        open++;
                    }
                }
            }
        }
        return open <= 5;
    }

    // ---------------------------------------------------------------------------------------------- building

    private record Sphere(BlockPos center, int radius) {
    }

    private EntityDragonBase build(WorldGenLevel level, BlockPos center, int radius, int age, boolean male, RandomSource random) {
        List<Sphere> spheres = new ArrayList<>();
        spheres.add(new Sphere(center, radius));
        // Side chambers branching off the main hall (Ice and Fire adds 3 to 4).
        Direction[] horizontal = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int chambers = 2 + random.nextInt(2);
        for (int i = 0; i < chambers; i++) {
            Direction d = horizontal[random.nextInt(horizontal.length)];
            int r = Math.min(2 * radius / 3 + random.nextInt(3), 21 - (radius - 2));
            spheres.add(new Sphere(center.relative(d, radius - 2), r));
        }

        Set<BlockPos> shell = new HashSet<>();
        Set<BlockPos> hollow = new HashSet<>();
        for (Sphere s : spheres) {
            int r = s.radius();
            int inner = r - 2;
            for (BlockPos m : BlockPos.betweenClosed(s.center().offset(-r, -r / 2, -r), s.center().offset(r, r, r))) {
                int dx = m.getX() - s.center().getX(), dy = m.getY() - s.center().getY(), dz = m.getZ() - s.center().getZ();
                if (dx * dx + dy * dy + dz * dz > r * r) {
                    continue;
                }
                BlockPos p = m.immutable();
                // The hollow: a dome on a flat floor, its walls a little uneven like Ice and Fire's caves.
                double ry = dy > 0 ? inner * 0.75 : inner;
                double e = (dx * dx) / (double) (inner * inner) + (dy * dy) / (ry * ry) + (dz * dz) / (double) (inner * inner);
                if (dy >= -inner / 2 && e <= 1.0 - random.nextDouble() * 0.12) {
                    hollow.add(p);
                } else {
                    shell.add(p);
                }
            }
        }
        shell.removeAll(hollow);

        // Walls: the element's stone, studded with ore.
        Palette palette = new Palette(this.element);
        List<Block> common = tagBlocks(COMMON_ORES), uncommon = tagBlocks(UNCOMMON_ORES), rare = tagBlocks(RARE_ORES);
        for (BlockPos p : shell) {
            BlockState here = level.getBlockState(p);
            if (here.hasBlockEntity() || here.getDestroySpeed(level, p) < 0) {
                continue;
            }
            boolean cold = palette.coldSide(p, center);
            BlockState wall = palette.wall(cold, random);
            if (random.nextInt(ORE_RATIO) == 0) {
                Block ore;
                if (random.nextBoolean()) {
                    ore = palette.ore(cold, random);
                } else {
                    double roll = random.nextDouble();
                    List<Block> pool = roll <= 0.15 ? rare : roll <= 0.45 ? uncommon : common;
                    ore = pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
                }
                if (ore != null) {
                    wall = ore.defaultBlockState();
                }
            }
            set(level, p, wall);
        }
        for (BlockPos p : hollow) {
            BlockState here = level.getBlockState(p);
            if (!here.hasBlockEntity() && here.getDestroySpeed(level, p) >= 0) {
                set(level, p, Blocks.CAVE_AIR.defaultBlockState());
            }
        }

        // The dragon's bed: chosen on the bare floor, and kept clear of the treasure and decorations placed below.
        BlockPos bed = floorBelow(level, center);

        // Ceiling: stalactites and the element's lights.
        for (Sphere s : spheres) {
            int r = s.radius();
            for (int i = 0; i < 10 + random.nextInt(8); i++) {
                BlockPos column = s.center().offset(random.nextInt(r) - r / 2, 0, random.nextInt(r) - r / 2);
                BlockPos top = ceilingAbove(level, column, r + 2);
                if (top != null) {
                    boolean cold = palette.coldSide(top, center);
                    if (random.nextInt(6) == 0 && palette.light(cold) != null) {
                        set(level, top.below(), palette.light(cold));
                    } else {
                        int length = 1 + random.nextInt(3);
                        for (int k = 1; k <= length && level.isEmptyBlock(top.below(k)); k++) {
                            set(level, top.below(k), palette.stalactite(cold));
                        }
                    }
                }
            }
        }

        // Floor: treasure, chests and the element's touches (Ice and Fire's setGoldPile).
        BlockPos chestAt = null;
        int goldChance = GOLD_AMOUNT * (male ? 1 : 2);
        for (BlockPos p : hollow) {
            if (p.getY() >= center.getY() || !level.isEmptyBlock(p) || !shell.contains(p.below())) {
                continue;
            }
            if (Math.abs(p.getX() - bed.getX()) <= 2 && Math.abs(p.getZ() - bed.getZ()) <= 2) {
                continue; // the dragon sleeps here
            }
            boolean cold = palette.coldSide(p, center);
            int roll = random.nextInt(99) + 1;
            if (roll < 60) {
                if (random.nextInt(goldChance) == 0) {
                    set(level, p, palette.pile(cold).defaultBlockState().setValue(BlockGoldPile.LAYERS, 1 + random.nextInt(7)));
                }
            } else if (roll == 61) {
                if (this.placeChest(level, p, male, random)) {
                    chestAt = p;
                }
            } else if (roll > 92) {
                BlockState deco = palette.floorDecoration(cold, random);
                if (deco != null && deco.canSurvive(level, p)) {
                    set(level, p, deco);
                }
            }
        }

        // Every den has at least one chest, a few steps from the dragon.
        if (chestAt == null) {
            BlockPos at = floorBelow(level, bed.above().relative(Direction.Plane.HORIZONTAL.getRandomDirection(random), 4));
            this.placeChest(level, at, male, random);
        }
        // The resident: an adult, asleep in the middle of its hoard.
        return this.spawnDragon(level, bed, age, male, random);
    }

    private static List<Block> tagBlocks(TagKey<Block> tag) {
        var tags = ForgeRegistries.BLOCKS.tags();
        return tags == null ? List.of() : tags.getTag(tag).stream().toList();
    }

    /** The first solid block above this point, or null if there is none within reach. */
    private static BlockPos ceilingAbove(WorldGenLevel level, BlockPos from, int reach) {
        BlockPos p = from;
        for (int i = 0; i < reach; i++) {
            BlockPos up = p.above();
            if (!level.isEmptyBlock(up)) {
                return level.isEmptyBlock(p) ? up : null;
            }
            p = up;
        }
        return null;
    }

    private static BlockPos floorBelow(WorldGenLevel level, BlockPos from) {
        BlockPos p = from;
        for (int i = 0; i < 24 && level.isEmptyBlock(p.below()) && p.getY() > level.getMinBuildHeight() + 1; i++) {
            p = p.below();
        }
        return p;
    }

    private boolean placeChest(WorldGenLevel level, BlockPos pos, boolean male, RandomSource random) {
        if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
            return false;
        }
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (set(level, pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing))
            && level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(caveLoot(this.element, male), random.nextLong());
            return true;
        }
        return false;
    }

    /** Ice and Fire's own dragon cave chests for the element's family (a female's hoard differs from a male's). */
    public static ResourceLocation caveLoot(DragonElement element, boolean male) {
        String family = switch (element.family) {
            case FIRE -> "fire";
            case ICE -> "ice";
            case LIGHTNING -> "lightning";
        };
        return new ResourceLocation("iceandfire", "chest/" + family + "_dragon_" + (male ? "male" : "female") + "_cave");
    }

    private EntityDragonBase spawnDragon(WorldGenLevel level, BlockPos at, int age, boolean male, RandomSource random) {
        EntityDragonBase dragon = ModEntities.dragon(this.element).create(level.getLevel());
        if (dragon == null) {
            return null;
        }
        dragon.setGender(male);
        dragon.growDragon(age);
        dragon.setAgingDisabled(true);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setVariant(random.nextInt(this.element.colorCount()));
        dragon.absMoveTo(at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        dragon.homePos = new HomePosition(at, level.getLevel());
        dragon.hasHomePosition = true;
        dragon.setHunger(50);
        dragon.setInSittingPose(true);
        level.addFreshEntity(dragon);
        return dragon;
    }

    // ---------------------------------------------------------------------------------------------- writing blocks

    /** A feature may only write to its own chunk and the ones right around it during world generation. */
    private static boolean canWrite(WorldGenLevel level, BlockPos pos) {
        if (level instanceof WorldGenRegion region) {
            net.minecraft.world.level.ChunkPos c = region.getCenter();
            return Math.abs((pos.getX() >> 4) - c.x) <= 1 && Math.abs((pos.getZ() >> 4) - c.z) <= 1;
        }
        return true;
    }

    private static boolean set(WorldGenLevel level, BlockPos pos, BlockState state) {
        return canWrite(level, pos) && level.setBlock(pos, state, 2);
    }

    // ---------------------------------------------------------------------------------------------- element palettes

    /** The blocks of one element's den. Twinfang dens are split: volcanic to the west, frozen to the east. */
    private static final class Palette {
        private final DragonElement element;

        Palette(DragonElement element) {
            this.element = element;
        }

        boolean coldSide(BlockPos p, BlockPos center) {
            return this.element == DragonElement.TWINFANG && p.getX() >= center.getX();
        }

        BlockState wall(boolean cold, RandomSource r) {
            boolean a = r.nextBoolean();
            Block b = switch (this.element) {
                case BLOSSOM -> r.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : a ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSSY_STONE_BRICKS;
                case TIDE -> r.nextInt(5) == 0 ? Blocks.DARK_PRISMARINE : a ? Blocks.PRISMARINE : Blocks.PRISMARINE_BRICKS;
                case DUNE -> r.nextInt(5) == 0 ? Blocks.TERRACOTTA : a ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE;
                case CINDER -> r.nextInt(14) == 0 ? Blocks.MAGMA_BLOCK : a ? Blocks.BLACKSTONE : Blocks.BASALT;
                case ECHO -> r.nextInt(3) == 0 ? Blocks.SCULK : a ? Blocks.DEEPSLATE : Blocks.COBBLED_DEEPSLATE;
                case TEMPEST -> r.nextInt(4) == 0 ? Blocks.PACKED_ICE : a ? Blocks.CALCITE : Blocks.DIORITE;
                case ECLIPSE -> r.nextInt(16) == 0 ? Blocks.CRYING_OBSIDIAN : a ? Blocks.COBBLED_DEEPSLATE : Blocks.TUFF;
                case MATRIX -> r.nextInt(10) == 0 ? Blocks.GREEN_CONCRETE : Blocks.BLACK_CONCRETE;
                case STARFALL -> r.nextInt(8) == 0 ? Blocks.AMETHYST_BLOCK : a ? Blocks.SMOOTH_BASALT : Blocks.CALCITE;
                case TWINFANG -> cold ? (a ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK) : (r.nextInt(12) == 0 ? Blocks.MAGMA_BLOCK : a ? Blocks.BLACKSTONE : Blocks.BASALT);
                default -> a ? Blocks.STONE : Blocks.COBBLESTONE;
            };
            return b.defaultBlockState();
        }

        /** The element's own ore (Ice and Fire's caves use emerald for fire, sapphire for ice, budding amethyst for lightning). */
        Block ore(boolean cold, RandomSource r) {
            return switch (this.element) {
                case BLOSSOM -> Blocks.EMERALD_ORE;
                case TIDE -> r.nextBoolean() ? IafBlockRegistry.SAPPHIRE_ORE.get() : Blocks.LAPIS_ORE;
                case DUNE -> r.nextBoolean() ? Blocks.GOLD_ORE : Blocks.EMERALD_ORE;
                case CINDER -> r.nextInt(8) == 0 ? Blocks.ANCIENT_DEBRIS : r.nextBoolean() ? Blocks.NETHER_GOLD_ORE : Blocks.NETHER_QUARTZ_ORE;
                case ECHO -> r.nextBoolean() ? Blocks.DEEPSLATE_DIAMOND_ORE : Blocks.BUDDING_AMETHYST;
                case TEMPEST -> r.nextBoolean() ? Blocks.COPPER_ORE : Blocks.BUDDING_AMETHYST;
                case ECLIPSE -> r.nextBoolean() ? Blocks.OBSIDIAN : Blocks.BUDDING_AMETHYST;
                case MATRIX -> Blocks.REDSTONE_ORE;
                case STARFALL -> r.nextBoolean() ? Blocks.GLOWSTONE : Blocks.BUDDING_AMETHYST;
                case TWINFANG -> cold ? IafBlockRegistry.SAPPHIRE_ORE.get() : Blocks.EMERALD_ORE;
                default -> Blocks.EMERALD_ORE;
            };
        }

        BlockState stalactite(boolean cold) {
            Block b = switch (this.element) {
                case BLOSSOM -> Blocks.MOSSY_COBBLESTONE_WALL;
                case TIDE -> Blocks.PRISMARINE_WALL;
                case DUNE -> Blocks.SANDSTONE_WALL;
                case CINDER -> Blocks.BASALT;
                case ECHO -> Blocks.COBBLED_DEEPSLATE_WALL;
                case TEMPEST -> Blocks.PACKED_ICE;
                case ECLIPSE -> Blocks.TUFF;
                case MATRIX -> Blocks.LIME_STAINED_GLASS;
                case STARFALL -> Blocks.AMETHYST_BLOCK;
                case TWINFANG -> cold ? Blocks.PACKED_ICE : Blocks.BASALT;
                default -> Blocks.COBBLESTONE_WALL;
            };
            return b.defaultBlockState();
        }

        /** A light hung from the ceiling, or null for a dark den. */
        BlockState light(boolean cold) {
            Block b = switch (this.element) {
                case BLOSSOM -> Blocks.SPORE_BLOSSOM;
                case TIDE -> Blocks.SEA_LANTERN;
                case DUNE -> Blocks.SHROOMLIGHT;
                case CINDER -> Blocks.MAGMA_BLOCK;
                case TEMPEST -> Blocks.PEARLESCENT_FROGLIGHT;
                case MATRIX -> Blocks.VERDANT_FROGLIGHT;
                case STARFALL -> Blocks.GLOWSTONE;
                case TWINFANG -> cold ? Blocks.BLUE_ICE : Blocks.MAGMA_BLOCK;
                default -> null; // Echo and Eclipse dens stay dark
            };
            return b == null ? null : b.defaultBlockState();
        }

        Block pile(boolean cold) {
            if (this.element == DragonElement.TWINFANG) {
                return cold ? IafBlockRegistry.SILVER_PILE.get() : IafBlockRegistry.GOLD_PILE.get();
            }
            return switch (this.element.family) {
                case FIRE -> IafBlockRegistry.GOLD_PILE.get();
                case ICE -> IafBlockRegistry.SILVER_PILE.get();
                case LIGHTNING -> IafBlockRegistry.COPPER_PILE.get();
            };
        }

        BlockState floorDecoration(boolean cold, RandomSource r) {
            Block b = switch (this.element) {
                case BLOSSOM -> r.nextBoolean() ? Blocks.MOSS_CARPET : Blocks.AZALEA;
                case TIDE -> Blocks.SEA_PICKLE;
                case DUNE -> Blocks.DEAD_BUSH;
                case CINDER -> Blocks.FIRE;
                case ECHO -> r.nextInt(3) == 0 ? Blocks.SCULK_SHRIEKER : Blocks.SCULK_SENSOR;
                case TEMPEST -> Blocks.SNOW;
                case ECLIPSE -> Blocks.WITHER_ROSE;
                case MATRIX -> Blocks.REDSTONE_WIRE;
                case STARFALL -> r.nextBoolean() ? Blocks.AMETHYST_CLUSTER : Blocks.SMALL_AMETHYST_BUD;
                case TWINFANG -> cold ? Blocks.SNOW : Blocks.FIRE;
                default -> null;
            };
            return b == null ? null : b.defaultBlockState();
        }
    }
}
