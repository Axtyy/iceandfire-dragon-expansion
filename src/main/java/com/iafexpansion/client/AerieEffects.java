package com.iafexpansion.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Aerie sky: clouds drift far below the islands, and there is no ground horizon. */
public class AerieEffects extends DimensionSpecialEffects {
    public AerieEffects() {
        super(40.0F, false, SkyType.NORMAL, false, false);
    }

    @NotNull
    @Override
    public Vec3 getBrightnessDependentFogColor(@NotNull Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
