package com.iafexpansion.registry;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.block.ElementForgeBlock;
import com.iafexpansion.block.ElementForgeBlockEntity;
import com.iafexpansion.block.ElementForgeMenu;
import com.iafexpansion.element.DragonElement;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, IafExpansion.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, IafExpansion.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, IafExpansion.MODID);

    public static final Map<DragonElement, RegistryObject<Block>> FORGES = new EnumMap<>(DragonElement.class);

    static {
        for (DragonElement element : DragonElement.values()) {
            if (element.hasDragonsteel()) {
                FORGES.put(element, BLOCKS.register(element.id() + "_dragonforge", () -> new ElementForgeBlock(element,
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(10.0F, 1200.0F).sound(SoundType.METAL)
                        .requiresCorrectToolForDrops().lightLevel(state -> state.getValue(ElementForgeBlock.LIT) ? 12 : 0))));
            }
        }
    }

    @SuppressWarnings("ConstantConditions")
    public static final RegistryObject<BlockEntityType<ElementForgeBlockEntity>> FORGE_ENTITY = BLOCK_ENTITIES.register("element_forge",
        () -> BlockEntityType.Builder.of(ElementForgeBlockEntity::new, FORGES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static final RegistryObject<MenuType<ElementForgeMenu>> FORGE_MENU = MENUS.register("element_forge",
        () -> IForgeMenuType.create(ElementForgeMenu::new));

    private ModBlocks() {
    }
}
