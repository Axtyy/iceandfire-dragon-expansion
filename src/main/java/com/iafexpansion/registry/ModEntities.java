package com.iafexpansion.registry;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityDreadQueen;
import com.github.alexthe666.iceandfire.entity.EntityStoneStatue;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.entity.AurumDragon;
import com.iafexpansion.entity.BlackFrostDragon;
import com.iafexpansion.entity.ElementCharge;
import com.iafexpansion.entity.ElementEgg;
import com.iafexpansion.entity.FireFamilyDragon;
import com.iafexpansion.entity.GoldStatue;
import com.iafexpansion.entity.IceFamilyDragon;
import com.iafexpansion.entity.LightningFamilyDragon;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, IafExpansion.MODID);

    public static final Map<DragonElement, RegistryObject<EntityType<? extends EntityDragonBase>>> DRAGONS = new EnumMap<>(DragonElement.class);

    public static final RegistryObject<EntityType<ElementEgg>> ELEMENT_EGG = ENTITIES.register("element_egg",
        () -> EntityType.Builder.<ElementEgg>of(ElementEgg::new, MobCategory.MISC).sized(0.45F, 0.55F).fireImmune().build("element_egg"));

    public static final RegistryObject<EntityType<ElementCharge>> ELEMENT_CHARGE = ENTITIES.register("element_charge",
        () -> EntityType.Builder.<ElementCharge>of(ElementCharge::new, MobCategory.MISC).sized(0.9F, 0.9F).fireImmune()
            .clientTrackingRange(8).updateInterval(1).build("element_charge"));

    public static final RegistryObject<EntityType<GoldStatue>> GOLD_STATUE = ENTITIES.register("gold_statue",
        () -> EntityType.Builder.<GoldStatue>of(GoldStatue::new, MobCategory.MISC).sized(0.5F, 0.5F).build("gold_statue"));

    /** Ice and Fire ships the Dread Queen class but never registers it; the expansion does, as Black Frost's rider. */
    public static final RegistryObject<EntityType<EntityDreadQueen>> DREAD_QUEEN = ENTITIES.register("dread_queen",
        () -> EntityType.Builder.<EntityDreadQueen>of(EntityDreadQueen::new, MobCategory.MONSTER).sized(0.6F, 1.99F).clientTrackingRange(10).build("dread_queen"));

    /** The Storm Sovereign: a Tempest boss that lives in the Aerie. */
    public static final RegistryObject<EntityType<com.iafexpansion.entity.StormSovereignDragon>> STORM_SOVEREIGN = ENTITIES.register("storm_sovereign",
        () -> EntityType.Builder.<com.iafexpansion.entity.StormSovereignDragon>of(com.iafexpansion.entity.StormSovereignDragon::new, MobCategory.MONSTER)
            .sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10).build("storm_sovereign"));

    static {
        for (DragonElement element : DragonElement.values()) {
            DRAGONS.put(element, ENTITIES.register(element.entityId(), () -> dragonType(element)));
        }
    }

    private static EntityType<? extends EntityDragonBase> dragonType(DragonElement element) {
        EntityType.Builder<? extends EntityDragonBase> builder = switch (element) {
            case AURUM -> EntityType.Builder.<AurumDragon>of(AurumDragon::new, MobCategory.CREATURE);
            case BLACK_FROST -> EntityType.Builder.<BlackFrostDragon>of(BlackFrostDragon::new, MobCategory.MONSTER);
            default -> switch (element.family) {
                case FIRE -> EntityType.Builder.<FireFamilyDragon>of((type, level) -> new FireFamilyDragon(type, level, element), MobCategory.CREATURE);
                case ICE -> EntityType.Builder.<IceFamilyDragon>of((type, level) -> new IceFamilyDragon(type, level, element), MobCategory.CREATURE);
                case LIGHTNING -> EntityType.Builder.<LightningFamilyDragon>of((type, level) -> new LightningFamilyDragon(type, level, element), MobCategory.CREATURE);
            };
        };
        builder.sized(0.78F, 1.2F).setTrackingRange(256).clientTrackingRange(10);
        if (element == DragonElement.CINDER || element == DragonElement.AURUM) {
            builder.fireImmune();
        }
        return builder.build(element.entityId());
    }

    public static EntityType<? extends EntityDragonBase> dragon(DragonElement element) {
        return DRAGONS.get(element).get();
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        for (DragonElement element : DragonElement.values()) {
            if (element == DragonElement.BLACK_FROST) {
                event.put(DRAGONS.get(element).get(), BlackFrostDragon.createAttributes().build());
            } else {
                event.put(DRAGONS.get(element).get(), EntityDragonBase.bakeAttributes().build());
            }
        }
        event.put(ELEMENT_EGG.get(), EntityDragonEgg.bakeAttributes().build());
        event.put(GOLD_STATUE.get(), EntityStoneStatue.bakeAttributes().build());
        event.put(DREAD_QUEEN.get(), EntityDreadQueen.bakeAttributes().build());
        event.put(STORM_SOVEREIGN.get(), BlackFrostDragon.createAttributes().build());
    }

    private ModEntities() {
    }
}
