package com.iafexpansion.item;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/** Tool tiers and armor materials for every element. */
public final class ElementMaterials {
    private static final Map<DragonElement, Tier> TIERS = new EnumMap<>(DragonElement.class);

    private ElementMaterials() {
    }

    public static Tier tier(DragonElement e) {
        return TIERS.computeIfAbsent(e, el -> new ForgeTier(4, 8000, 10.0F, 17.0F, 15, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(ModItems.INGOT.get(el).get())));
    }

    public static Tier graveboneTier() {
        return GRAVEBONE;
    }

    private static final Tier GRAVEBONE = new ForgeTier(4, 3000, 9.0F, 13.0F, 18, BlockTags.NEEDS_DIAMOND_TOOL,
        () -> Ingredient.of(ModItems.GRAVEBONE.get()));

    public static ArmorMaterial armor(DragonElement e, ElementArmorItem.Kind kind) {
        boolean steel = kind == ElementArmorItem.Kind.DRAGONSTEEL;
        int[] defense = steel ? new int[]{5, 8, 10, 5} : new int[]{3, 6, 8, 3};
        Supplier<Ingredient> repair = steel
            ? () -> Ingredient.of(ModItems.INGOT.get(e).get())
            : () -> Ingredient.of(ModItems.SCALES.get(e).stream().map(r -> r.get()).toArray(net.minecraft.world.level.ItemLike[]::new));
        return new Material(IafExpansion.MODID + ":" + e.id() + "_" + kind.id, steel ? 80 : 36, defense, steel ? 20 : 15,
            steel ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_CHAIN, steel ? 6.0F : 2.0F, steel ? 0.15F : 0.0F, repair);
    }

    /** defense is indexed boots, leggings, chestplate, helmet (vanilla order). */
    private record Material(String name, int durabilityMultiplier, int[] defense, int enchantability, SoundEvent sound,
                            float toughness, float knockback, Supplier<Ingredient> repair) implements ArmorMaterial {
        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};

        @Override
        public int getDurabilityForType(ArmorItem.@NotNull Type type) {
            return BASE_DURABILITY[type.getSlot().getIndex()] * this.durabilityMultiplier;
        }

        @Override
        public int getDefenseForType(ArmorItem.@NotNull Type type) {
            return this.defense[type.getSlot().getIndex()];
        }

        @Override
        public int getEnchantmentValue() {
            return this.enchantability;
        }

        @NotNull
        @Override
        public SoundEvent getEquipSound() {
            return this.sound;
        }

        @NotNull
        @Override
        public Ingredient getRepairIngredient() {
            return this.repair.get();
        }

        @NotNull
        @Override
        public String getName() {
            return this.name;
        }

        @Override
        public float getToughness() {
            return this.toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return this.knockback;
        }
    }
}
