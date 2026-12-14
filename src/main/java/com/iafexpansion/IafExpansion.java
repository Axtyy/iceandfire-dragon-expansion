package com.iafexpansion;

import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModBlocks;
import com.iafexpansion.registry.ModEffects;
import com.iafexpansion.registry.ModEntities;
import com.iafexpansion.registry.ModFeatures;
import com.iafexpansion.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(IafExpansion.MODID)
public class IafExpansion {
    public static final String MODID = "iafexpansion";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.iafexpansion"))
        .withTabsBefore(new net.minecraft.resources.ResourceLocation("iceandfire", "iceandfire"))
        .icon(() -> new ItemStack(ModItems.egg(DragonElement.BLOSSOM, 0)))
        .displayItems((params, output) -> ModItems.ORDERED.forEach(item -> output.accept(item.get())))
        .build());

    public IafExpansion() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEffects.EFFECTS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModBlocks.MENUS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModFeatures.FEATURES.register(modBus);
        TABS.register(modBus);
        modBus.addListener(ModEntities::onAttributes);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ExpansionConfig.SPEC);
    }
}
