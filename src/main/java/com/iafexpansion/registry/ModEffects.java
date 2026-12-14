package com.iafexpansion.registry;

import com.iafexpansion.IafExpansion;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, IafExpansion.MODID);

    /** Tide breath: slows, puts out fire and doubles lightning damage. */
    public static final RegistryObject<MobEffect> SOAKED = EFFECTS.register("soaked", () -> new ExpansionEffect(MobEffectCategory.HARMFUL, 0x1E5FD6)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, "6f0a2b1e-4f1d-4c2a-9a5e-1d2c3b4a5f60", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));

    /** Blossom breath: charmed mobs stop attacking the dragon's side and fight other monsters instead. */
    public static final RegistryObject<MobEffect> CHARMED = EFFECTS.register("charmed", () -> new ExpansionEffect(MobEffectCategory.NEUTRAL, 0xF06BB4));

    /** Matrix breath: the target jitters (short random teleports) and slows down. */
    public static final RegistryObject<MobEffect> GLITCHED = EFFECTS.register("glitched", () -> new ExpansionEffect(MobEffectCategory.HARMFUL, 0x33FF66)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, "3b1f8e2a-7c44-4f0e-b2d1-9a6e5c3d2f10", -0.2, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static class ExpansionEffect extends MobEffect {
        public ExpansionEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private ModEffects() {
    }
}
