package com.iafexpansion.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;

/** A ruined Wingbound observatory on an Aerie island: a quartz tower with a ladder, windows and a loot chest on top. */
public class SkySpireFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceLocation LOOT = new ResourceLocation("iafexpansion", "chests/sky_spire");

    public SkySpireFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        // Only in the Aerie (the biome modifier also reaches Biomes O' Plenty biomes in the Overworld).
        if (!com.iafexpansion.aerie.Aerie.isAerie(level.getLevel())) {
            return false;
        }
        if (origin.getY() <= level.getMinBuildHeight() + 2 || origin.getY() + 34 > level.getMaxBuildHeight()
            || level.isEmptyBlock(origin.below()) || !level.getFluidState(origin.below()).isEmpty()) {
            return false;
        }
        build(level, origin, context.random());
        return true;
    }

    public static void build(WorldGenLevel level, BlockPos base, RandomSource r) {
        int h = 16 + r.nextInt(10);
        for (int y = 0; y <= h; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    BlockPos p = base.offset(x, y, z);
                    if (d > 3.5) continue;
                    if (d >= 2.5) {
                        boolean window = y % 5 == 3 && (x == 0 || z == 0);
                        boolean door = y < 3 && z == 3 && x == 0;
                        if (door) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        } else if (window) {
                            level.setBlock(p, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.defaultBlockState(), 2);
                        } else if (y > 2 && r.nextInt(12) == 0) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2); // weathered gap
                        } else {
                            level.setBlock(p, (r.nextInt(6) == 0 ? Blocks.CALCITE : Blocks.QUARTZ_BRICKS).defaultBlockState(), 2);
                        }
                    } else {
                        boolean floor = y % 6 == 0 && !(x == 0 && z == -2);
                        level.setBlock(p, floor ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            if (y > 0) {
                level.setBlock(base.offset(0, y, -2), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH), 2);
            }
        }
        // Observation deck.
        BlockPos top = base.above(h + 1);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (x * x + z * z <= 18) {
                    level.setBlock(top.offset(x, 0, z), Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                    for (int y = 1; y < 4; y++) {
                        level.setBlock(top.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        level.setBlock(top.offset(0, 0, -2), Blocks.AIR.defaultBlockState(), 2);
        for (int[] c : new int[][]{{3, 3}, {-3, 3}, {3, -3}, {-3, -3}}) {
            level.setBlock(top.offset(c[0], 1, c[1]), Blocks.QUARTZ_PILLAR.defaultBlockState(), 2);
            level.setBlock(top.offset(c[0], 2, c[1]), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        }
        level.setBlock(top.offset(0, 1, 0), Blocks.AMETHYST_BLOCK.defaultBlockState(), 2);
        level.setBlock(top.offset(0, 2, 0), Blocks.LIGHTNING_ROD.defaultBlockState(), 2);
        BlockPos chestPos = top.offset(2, 1, 0);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST), 2);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(LOOT, r.nextLong());
        }
    }
}
