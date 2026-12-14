package com.iafexpansion.client;

import com.github.alexthe666.iceandfire.client.IafClientSetup;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModBlocks;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = IafExpansion.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (DragonElement element : DragonElement.values()) {
            // Ice and Fire loads its dragon models during client setup; read them when the renderer is built.
            event.registerEntityRenderer(ModEntities.dragon(element), context -> new ElementDragonRenderer(context, switch (element.family) {
                case FIRE -> IafClientSetup.FIRE_DRAGON_BASE_MODEL;
                case ICE -> IafClientSetup.ICE_DRAGON_BASE_MODEL;
                case LIGHTNING -> IafClientSetup.LIGHTNING_DRAGON_BASE_MODEL;
            }, element));
        }
        event.registerEntityRenderer(ModEntities.ELEMENT_EGG.get(), SimpleRenderers.EggRenderer::new);
        event.registerEntityRenderer(ModEntities.ELEMENT_CHARGE.get(), SimpleRenderers.ChargeRenderer::new);
        event.registerEntityRenderer(ModEntities.GOLD_STATUE.get(), SimpleRenderers.GoldStatueRenderer::new);
        event.registerEntityRenderer(ModEntities.DREAD_QUEEN.get(), SimpleRenderers.DreadQueenRenderer::new);
        event.registerEntityRenderer(ModEntities.STORM_SOVEREIGN.get(), context -> new ElementDragonRenderer(context, IafClientSetup.LIGHTNING_DRAGON_BASE_MODEL, DragonElement.TEMPEST));
    }

    @SubscribeEvent
    public static void onDimensionEffects(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(new net.minecraft.resources.ResourceLocation(IafExpansion.MODID, "dread_lands"), new DreadLandsEffects());
        event.register(new net.minecraft.resources.ResourceLocation(IafExpansion.MODID, "aerie"), new AerieEffects());
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModBlocks.FORGE_MENU.get(), ElementForgeScreen::new));
    }
}
