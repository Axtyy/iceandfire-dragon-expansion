package com.iafexpansion.client;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.dread.DreadLands;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A heavy grey haze in the Dread Lands: thick, but you can still make out Rimehold's walls from about 120 blocks. */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID, value = Dist.CLIENT)
public final class DreadFog {
    private DreadFog() {
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !DreadLands.isDread(mc.level) || event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        float far = Math.min(event.getFarPlaneDistance(), 130.0F);
        event.setNearPlaneDistance(Math.min(20.0F, far * 0.2F));
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }
}
