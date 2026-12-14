package com.iafexpansion.dread;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rimehold, the Dread Queen's frozen citadel at the centre of the Dread Lands. Built from Ice and Fire's unbreakable
 * Dread stone: an outer wall with four towers and a gatehouse, an open courtyard (the boss arena) and the Queen's keep
 * with her throne.
 */
public final class RimeholdBuilder {
    /** Half-width of the outer wall. */
    public static final int R = 30;

    private RimeholdBuilder() {
    }

    private static BlockState bricks(RandomSource r) {
        int i = r.nextInt(20);
        if (i == 0) return IafBlockRegistry.DREAD_STONE_BRICKS_CRACKED.get().defaultBlockState();
        if (i == 1) return IafBlockRegistry.DREAD_STONE_BRICKS_MOSSY.get().defaultBlockState();
        return IafBlockRegistry.DREAD_STONE_BRICKS.get().defaultBlockState();
    }

    public static void build(ServerLevel level, BlockPos c, RandomSource r) {
        int g = c.getY();
        BlockState stone = IafBlockRegistry.DREAD_STONE.get().defaultBlockState();
        BlockState tile = IafBlockRegistry.DREAD_STONE_TILE.get().defaultBlockState();
        BlockState chiseled = IafBlockRegistry.DREAD_STONE_BRICKS_CHISELED.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int flags = 2;

        // Foundation, floor and a cleared volume above.
        for (int x = -R - 6; x <= R + 6; x++) {
            for (int z = -R - 6; z <= R + 6; z++) {
                boolean inside = Math.max(Math.abs(x), Math.abs(z)) <= R + 2;
                for (int y = g - 7; y < g; y++) {
                    if (inside || y < g - 2) {
                        level.setBlock(c.offset(x, y - g, z), y == g - 1 && inside ? (r.nextInt(14) == 0 ? Blocks.BLUE_ICE.defaultBlockState() : tile) : stone, flags);
                    }
                }
                for (int y = g; y < g + 34; y++) {
                    BlockPos p = c.offset(x, y - g, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, air, flags);
                    }
                }
            }
        }

        // Outer wall with crenellations, and the gate on the south side.
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                int m = Math.max(Math.abs(x), Math.abs(z));
                if (m < R - 2) continue;
                for (int y = 0; y < 12; y++) {
                    level.setBlock(c.offset(x, y, z), bricks(r), flags);
                }
                if (m == R && ((x + z) & 1) == 0) {
                    level.setBlock(c.offset(x, 12, z), bricks(r), flags);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = R - 2; z <= R; z++) {
                for (int y = 0; y < 9; y++) {
                    level.setBlock(c.offset(x, y, z), air, flags);
                }
                level.setBlock(c.offset(x, 9, z), chiseled, flags);
            }
        }

        // Four round corner towers.
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                BlockPos t = c.offset(sx * R, 0, sz * R);
                for (int x = -5; x <= 5; x++) {
                    for (int z = -5; z <= 5; z++) {
                        int d2 = x * x + z * z;
                        if (d2 > 25) continue;
                        for (int y = 0; y < 20; y++) {
                            level.setBlock(t.offset(x, y, z), d2 >= 10 ? bricks(r) : (y == 0 ? tile : air), flags);
                        }
                        level.setBlock(t.offset(x, 20, z), d2 >= 17 && ((x + z) & 1) == 0 ? bricks(r) : (d2 >= 17 ? air : tile), flags);
                    }
                }
                level.setBlock(t.offset(0, 21, 0), IafBlockRegistry.DREAD_TORCH.get().defaultBlockState(), flags);
            }
        }

        // The keep (north side): hollow hall with pillars and the throne.
        int kx = 14, zFront = -9, zBack = -R + 3, top = 15;
        for (int x = -kx; x <= kx; x++) {
            for (int z = zBack; z <= zFront; z++) {
                for (int y = 0; y <= top; y++) {
                    boolean shell = Math.abs(x) == kx || z == zBack || z == zFront || y == top;
                    level.setBlock(c.offset(x, y, z), shell ? bricks(r) : air, flags);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y < 8; y++) {
                level.setBlock(c.offset(x, y, zFront), air, flags);
            }
            level.setBlock(c.offset(x, 8, zFront), chiseled, flags);
        }
        for (int px : new int[]{-9, -3, 3, 9}) {
            for (int pz : new int[]{-22, -15}) {
                for (int y = 0; y < top; y++) {
                    level.setBlock(c.offset(px, y, pz), chiseled, flags);
                }
            }
        }
        // Stone faces glaring over the keep's door.
        BlockState face = IafBlockRegistry.DREAD_STONE_FACE.get().defaultBlockState();
        if (face.hasProperty(HorizontalDirectionalBlock.FACING)) {
            face = face.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        }
        for (int fx : new int[]{-7, 7}) {
            level.setBlock(c.offset(fx, 10, zFront), face, flags);
        }
        // Dais and throne at the back of the hall.
        int throneZ = zBack + 2;
        BlockState stair = IafBlockRegistry.DREAD_STONE_BRICKS_STAIRS.get().defaultBlockState();
        if (stair.hasProperty(StairBlock.FACING)) {
            stair = stair.setValue(StairBlock.FACING, Direction.NORTH);
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = zBack + 1; z <= throneZ + 3; z++) {
                level.setBlock(c.offset(x, 0, z), z == throneZ + 3 ? stair : tile, flags);
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = zBack + 1; z <= throneZ + 1; z++) {
                level.setBlock(c.offset(x, 1, z), z == throneZ + 1 ? stair : tile, flags);
            }
        }
        level.setBlock(c.offset(0, 2, throneZ), chiseled, flags);
        for (int y = 2; y < 7; y++) {
            level.setBlock(c.offset(0, y, throneZ - 1), chiseled, flags);
        }
        level.setBlock(c.offset(-1, 2, throneZ), chiseled, flags);
        level.setBlock(c.offset(1, 2, throneZ), chiseled, flags);
        level.setBlock(c.offset(-1, 3, throneZ), IafBlockRegistry.DREAD_TORCH.get().defaultBlockState(), flags);
        level.setBlock(c.offset(1, 3, throneZ), IafBlockRegistry.DREAD_TORCH.get().defaultBlockState(), flags);

        // Treasure in the back corners of the hall.
        for (int x : new int[]{-12, 12}) {
            BlockPos chestPos = c.offset(x, 0, zBack + 1);
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), flags);
            if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.setLootTable(new ResourceLocation("iceandfire", "chest/mausoleum_chest"), r.nextLong());
            }
        }

        // Courtyard: broken pillars and dread torches.
        int placed = 0;
        for (int attempt = 0; attempt < 60 && placed < 10; attempt++) {
            int x = r.nextInt(2 * R - 10) - (R - 5);
            int z = r.nextInt(2 * R - 10) - (R - 5);
            if (z <= zFront + 2 || (Math.abs(x) <= 5 && z > 0) || x * x + z * z < 36) {
                continue;
            }
            int h = 2 + r.nextInt(6);
            for (int y = 0; y < h; y++) {
                level.setBlock(c.offset(x, y, z), y == h - 1 ? IafBlockRegistry.DREAD_STONE_BRICKS_CRACKED.get().defaultBlockState() : chiseled, flags);
            }
            level.setBlock(c.offset(x, h, z), IafBlockRegistry.DREAD_TORCH.get().defaultBlockState(), flags);
            placed++;
        }
    }
}
