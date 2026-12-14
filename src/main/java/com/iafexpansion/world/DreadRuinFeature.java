package com.iafexpansion.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.jetbrains.annotations.NotNull;

/** Places one of Ice and Fire's thirteen unused Dread Ruin structures (they ship in its jar but never generate). */
public class DreadRuinFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceLocation LOOT = new ResourceLocation("iceandfire", "chest/mausoleum_chest");

    public DreadRuinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!level.getFluidState(origin.below()).isEmpty() || level.getBlockState(origin.below()).isAir()) {
            return false;
        }
        return placeRuin(level, origin.below(1 + context.random().nextInt(2)), context.random());
    }

    public static boolean placeRuin(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        ResourceLocation id = new ResourceLocation("iceandfire", "dread_ruin_" + random.nextInt(13));
        StructureTemplate template = level.getLevel().getStructureManager().get(id).orElse(null);
        if (template == null) {
            return false;
        }
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(Rotation.getRandom(random)).setMirror(Mirror.NONE)
            .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        template.placeInWorld(level, pos, pos, settings, random, 2);
        for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(pos, settings, Blocks.CHEST)) {
            if (level.getBlockEntity(info.pos()) instanceof ChestBlockEntity chest) {
                chest.setLootTable(LOOT, random.nextLong());
            }
        }
        return true;
    }
}
