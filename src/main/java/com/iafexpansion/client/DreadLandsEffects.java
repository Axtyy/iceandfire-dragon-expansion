package com.iafexpansion.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Dread Lands sky: no clouds, a cold grey-blue haze and thick fog everywhere. */
public class DreadLandsEffects extends DimensionSpecialEffects {
    public DreadLandsEffects() {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    @NotNull
    @Override
    public Vec3 getBrightnessDependentFogColor(@NotNull Vec3 fogColor, float brightness) {
        return new Vec3(0.30 + brightness * 0.1, 0.33 + brightness * 0.1, 0.38 + brightness * 0.12);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }
}
