package com.iafexpansion.registry;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.item.DreadHornItem;
import com.iafexpansion.item.ElementArmorItem;
import com.iafexpansion.item.ElementEggItem;
import com.iafexpansion.item.ElementMaterials;
import com.iafexpansion.item.ElementSwordItem;
import com.iafexpansion.item.GraveboneBladeItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, IafExpansion.MODID);

    /** Every item in creative-tab order. */
    public static final List<RegistryObject<? extends Item>> ORDERED = new ArrayList<>();

    public static final Map<DragonElement, List<RegistryObject<Item>>> SCALES = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, List<RegistryObject<Item>>> EGGS = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> BLOOD = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> HEART = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> FLESH = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> INGOT = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, Map<String, RegistryObject<Item>>> TOOLS = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, Map<ArmorItem.Type, RegistryObject<Item>>> DRAGONSTEEL_ARMOR = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, Map<ArmorItem.Type, RegistryObject<Item>>> SCALE_ARMOR = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> SPAWN_EGGS = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, RegistryObject<Item>> FORGE_ITEMS = new EnumMap<>(DragonElement.class);

    public static RegistryObject<Item> GRAVEBONE;
    public static RegistryObject<Item> GRAVEBONE_BLADE;
    public static RegistryObject<Item> DREAD_HORN;
    public static RegistryObject<Item> DREAD_SIGIL;
    public static RegistryObject<Item> SKY_FEATHER;

    static {
        for (DragonElement e : DragonElement.values()) {
            SPAWN_EGGS.put(e, add(e.id() + "_dragon_spawn_egg",
                () -> new ForgeSpawnEggItem(() -> ModEntities.dragon(e), e.primaryColor, e.secondaryColor, new Item.Properties())));
        }
        for (DragonElement e : DragonElement.values()) {
            if (e == DragonElement.BLACK_FROST) {
                continue;
            }
            List<RegistryObject<Item>> scales = new ArrayList<>();
            List<RegistryObject<Item>> eggs = new ArrayList<>();
            for (int v = 0; v < e.colorCount(); v++) {
                String color = e.color(v);
                int variant = v;
                if (e.hatchable) {
                    eggs.add(add(color + "_dragon_egg", () -> new ElementEggItem(e, variant)));
                }
                scales.add(add(color + "_dragon_scales", () -> new Item(new Item.Properties())));
            }
            SCALES.put(e, scales);
            EGGS.put(e, eggs);
            BLOOD.put(e, add(e.id() + "_dragon_blood", () -> new Item(new Item.Properties().stacksTo(16))));
            HEART.put(e, add(e.id() + "_dragon_heart", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON))));
            FLESH.put(e, add(e.id() + "_dragon_flesh", () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(8).saturationMod(0.8F).meat().build()))));
            if (e.hasDragonsteel()) {
                FORGE_ITEMS.put(e, add(e.id() + "_dragonforge", () -> new BlockItem(ModBlocks.FORGES.get(e).get(), new Item.Properties())));
                INGOT.put(e, add(e.id() + "_dragonsteel_ingot", () -> new Item(new Item.Properties())));
                Tier tier = ElementMaterials.tier(e);
                Map<String, RegistryObject<Item>> tools = new LinkedHashMap<>();
                tools.put("sword", add(e.id() + "_dragonsteel_sword", () -> new ElementSwordItem(e, tier, 3, -2.4F, new Item.Properties())));
                tools.put("pickaxe", add(e.id() + "_dragonsteel_pickaxe", () -> new PickaxeItem(tier, 1, -2.8F, new Item.Properties())));
                tools.put("axe", add(e.id() + "_dragonsteel_axe", () -> new AxeItem(tier, 5.0F, -3.0F, new Item.Properties())));
                tools.put("shovel", add(e.id() + "_dragonsteel_shovel", () -> new ShovelItem(tier, 1.5F, -3.0F, new Item.Properties())));
                tools.put("hoe", add(e.id() + "_dragonsteel_hoe", () -> new HoeItem(tier, -4, 0.0F, new Item.Properties())));
                TOOLS.put(e, tools);
                DRAGONSTEEL_ARMOR.put(e, armorSet(e, ElementArmorItem.Kind.DRAGONSTEEL));
            }
            if (e.hasScaleArmor()) {
                SCALE_ARMOR.put(e, armorSet(e, ElementArmorItem.Kind.SCALE));
            }
        }
        HEART.put(DragonElement.BLACK_FROST, add("black_frost_heart", () -> new Item(new Item.Properties().rarity(Rarity.EPIC))));
        SCALES.put(DragonElement.BLACK_FROST, List.of(add("black_frost_scales", () -> new Item(new Item.Properties().rarity(Rarity.RARE)))));
        GRAVEBONE = add("gravebone", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
        GRAVEBONE_BLADE = add("gravebone_blade", () -> new GraveboneBladeItem(new Item.Properties().rarity(Rarity.EPIC)));
        DREAD_HORN = add("dread_horn", () -> new DreadHornItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
        SKY_FEATHER = add("sky_feather", () -> new com.iafexpansion.item.SkyFeatherItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
        DREAD_SIGIL = add("dread_sigil", () -> new com.iafexpansion.item.DreadSigilItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    }

    private static Map<ArmorItem.Type, RegistryObject<Item>> armorSet(DragonElement e, ElementArmorItem.Kind kind) {
        Map<ArmorItem.Type, RegistryObject<Item>> set = new EnumMap<>(ArmorItem.Type.class);
        String[] names = {"helmet", "chestplate", "leggings", "boots"};
        ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        for (int i = 0; i < 4; i++) {
            ArmorItem.Type type = types[i];
            set.put(type, add(e.id() + "_" + kind.id + "_" + names[i], () -> new ElementArmorItem(e, kind, type, new Item.Properties())));
        }
        return set;
    }

    private static <T extends Item> RegistryObject<T> add(String name, java.util.function.Supplier<T> supplier) {
        RegistryObject<T> obj = ITEMS.register(name, supplier);
        ORDERED.add(obj);
        return obj;
    }

    public static Item scales(DragonElement e, int variant) {
        List<RegistryObject<Item>> list = SCALES.get(e);
        return list.get(Math.floorMod(variant, list.size())).get();
    }

    public static Item egg(DragonElement e, int variant) {
        List<RegistryObject<Item>> list = EGGS.get(e);
        if (list == null || list.isEmpty()) {
            return scales(e, variant);
        }
        return list.get(Math.floorMod(variant, list.size())).get();
    }

    private ModItems() {
    }
}
