package com.iafexpansion.registry;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.world.ElementDenFeature;
import com.iafexpansion.world.ElementRoostFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, IafExpansion.MODID);
    public static final Map<DragonElement, RegistryObject<Feature<NoneFeatureConfiguration>>> ROOSTS = new EnumMap<>(DragonElement.class);
    /** Dens of adult (stage 4-5) dragons, for every element that lays eggs. */
    public static final Map<DragonElement, RegistryObject<Feature<NoneFeatureConfiguration>>> DENS = new EnumMap<>(DragonElement.class);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SKY_SPIRE = FEATURES.register("sky_spire", com.iafexpansion.world.SkySpireFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DREAD_RUIN = FEATURES.register("dread_ruin", com.iafexpansion.world.DreadRuinFeature::new);

    static {
        for (DragonElement e : DragonElement.values()) {
            if (e != DragonElement.BLACK_FROST) {
                ROOSTS.put(e, FEATURES.register(e.id() + "_roost", () -> new ElementRoostFeature(e)));
            }
            if (e.hatchable) {
                DENS.put(e, FEATURES.register(e.id() + "_den", () -> new ElementDenFeature(e)));
            }
        }
    }

    private ModFeatures() {
    }
}
