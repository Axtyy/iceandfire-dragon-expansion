package com.iafexpansion.aerie;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Stormcrown: a floating ring of storm-worn stone high above the Aerie, where the Storm Sovereign sleeps in a nest
 * of wool and ice, surrounded by lightning-rod pillars.
 */
public final class StormcrownBuilder {
    public static final int R = 16;

    private StormcrownBuilder() {
    }

    public static void build(ServerLevel level, BlockPos c, RandomSource r) {
        int flags = 2;
        // Floating platform: a disc on top, tapering into a rocky underside.
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > R + 0.5) continue;
                BlockState top = d > R - 1.5 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState()
                    : (r.nextInt(5) == 0 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
                level.setBlock(c.offset(x, -1, z), top, flags);
                int depth = (int) Math.round((R - d) * 0.7) + r.nextInt(2);
                for (int y = 2; y <= depth + 1; y++) {
                    level.setBlock(c.offset(x, -y, z), y > depth - 1 ? Blocks.TUFF.defaultBlockState() : Blocks.ANDESITE.defaultBlockState(), flags);
                }
                for (int y = 0; y < 12; y++) {
                    if (!level.getBlockState(c.offset(x, y, z)).isAir()) {
                        level.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), flags);
                    }
                }
            }
        }
        // Lightning-rod pillars around the rim.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            BlockPos base = c.offset((int) Math.round(Math.cos(a) * (R - 3)), 0, (int) Math.round(Math.sin(a) * (R - 3)));
            int h = 5 + r.nextInt(3);
            for (int y = 0; y < h; y++) {
                level.setBlock(base.above(y), y % 3 == 2 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState(), flags);
            }
            level.setBlock(base.above(h), Blocks.LIGHTNING_ROD.defaultBlockState(), flags);
        }
        // The Sovereign's nest.
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 6.5 && d > 5.0) {
                    level.setBlock(c.offset(x, 0, z), Blocks.PACKED_ICE.defaultBlockState(), flags);
                } else if (d <= 5.0) {
                    level.setBlock(c.offset(x, -1, z), r.nextBoolean() ? Blocks.WHITE_WOOL.defaultBlockState() : Blocks.LIGHT_GRAY_WOOL.defaultBlockState(), flags);
                    if (r.nextInt(6) == 0) {
                        level.setBlock(c.offset(x, 0, z), Blocks.WHITE_CARPET.defaultBlockState(), flags);
                    }
                }
            }
        }
        // Spoils of storms past.
        for (int[] pos : new int[][]{{9, 4}, {-9, -4}}) {
            BlockPos chestPos = c.offset(pos[0], 0, pos[1]);
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), flags);
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.setLootTable(new ResourceLocation("iafexpansion", "chests/sky_spire"), r.nextLong());
            }
        }
    }
}
