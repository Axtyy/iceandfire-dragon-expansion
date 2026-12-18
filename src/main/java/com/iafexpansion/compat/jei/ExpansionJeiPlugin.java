package com.iafexpansion.compat.jei;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI support: the elemental dragonforge as a recipe category, plus "how to get it" info pages for every egg, scale,
 * drop and spawn egg (the in-game guide for hatching and finding each dragon).
 */
@JeiPlugin
public class ExpansionJeiPlugin implements IModPlugin {
    public static final RecipeType<ForgeRecipe> FORGE = RecipeType.create(IafExpansion.MODID, "element_dragonforge", ForgeRecipe.class);

    public record ForgeRecipe(DragonElement element) {
    }

    @NotNull
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(IafExpansion.MODID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new ForgeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ModItems.FORGE_ITEMS.values().forEach(item -> registration.addRecipeCatalyst(new ItemStack(item.get()), FORGE));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ForgeRecipe> recipes = new ArrayList<>();
        for (DragonElement e : DragonElement.values()) {
            if (e.hasDragonsteel()) {
                recipes.add(new ForgeRecipe(e));
            }
        }
        registration.addRecipes(FORGE, recipes);

        for (DragonElement e : DragonElement.values()) {
            String id = e.id();
            Component find = Component.translatable("jei.iafexpansion.find." + id);
            Component dragonName = Component.translatable("entity.iafexpansion." + e.entityId());
            // Spawn egg: where the dragon lives (young ones at roosts, adults in dens).
            Component den = Component.translatable("jei.iafexpansion.den." + id);
            if (e.hatchable) {
                info(registration, ModItems.SPAWN_EGGS.get(e), find, den);
            } else {
                info(registration, ModItems.SPAWN_EGGS.get(e), find);
            }
            if (e == DragonElement.BLACK_FROST) {
                continue;
            }
            // Eggs: how to hatch, and where the egg-laying adults live.
            for (RegistryObject<?> egg : ModItems.EGGS.get(e)) {
                info(registration, egg, Component.translatable("jei.iafexpansion.hatch." + id), Component.translatable("jei.iafexpansion.egg_source", dragonName), den);
            }
            // Scales, flesh, blood, heart: dropped by the dragon.
            for (RegistryObject<?> scale : ModItems.SCALES.get(e)) {
                info(registration, scale, Component.translatable("jei.iafexpansion.scale_source", dragonName), find);
            }
            info(registration, ModItems.FLESH.get(e), Component.translatable("jei.iafexpansion.scale_source", dragonName), find);
            info(registration, ModItems.BLOOD.get(e), Component.translatable("jei.iafexpansion.blood_source", dragonName), find);
            info(registration, ModItems.HEART.get(e), Component.translatable("jei.iafexpansion.heart_source", dragonName), find);
            if (e.hasDragonsteel()) {
                info(registration, ModItems.FORGE_ITEMS.get(e), Component.translatable("jei.iafexpansion.forge_use", dragonName));
                info(registration, ModItems.INGOT.get(e), Component.translatable("jei.iafexpansion.forge_use", dragonName));
            }
        }
        if (e(DragonElement.AURUM)) {
            info(registration, ModItems.SPAWN_EGGS.get(DragonElement.AURUM), Component.translatable("jei.iafexpansion.aurum_tame"));
        }
        Component blackFrost = Component.translatable("jei.iafexpansion.find.black_frost");
        info(registration, ModItems.DREAD_HORN, Component.translatable("jei.iafexpansion.dread_horn"), blackFrost);
        info(registration, ModItems.DREAD_SIGIL, Component.translatable("jei.iafexpansion.dread_sigil"));
        info(registration, ModItems.SKY_FEATHER, Component.translatable("jei.iafexpansion.sky_feather"));
        info(registration, ModItems.GRAVEBONE, Component.translatable("jei.iafexpansion.black_frost_drop"), blackFrost);
        info(registration, ModItems.SCALES.get(DragonElement.BLACK_FROST).get(0), Component.translatable("jei.iafexpansion.black_frost_drop"), blackFrost);
        info(registration, ModItems.HEART.get(DragonElement.BLACK_FROST), Component.translatable("jei.iafexpansion.black_frost_drop"), blackFrost);
    }

    private static boolean e(DragonElement element) {
        return ModItems.SPAWN_EGGS.containsKey(element);
    }

    private static void info(IRecipeRegistration registration, RegistryObject<?> item, Component... lines) {
        if (item != null && item.get() instanceof net.minecraft.world.level.ItemLike like) {
            registration.addIngredientInfo(new ItemStack(like), VanillaTypes.ITEM_STACK, lines);
        }
    }

    /** Iron ingot + element blood, breathed on by a dragon of that element, makes element dragonsteel. */
    public static class ForgeCategory implements IRecipeCategory<ForgeRecipe> {
        private final IDrawable icon;
        private final IDrawableStatic slot;
        private final IDrawableAnimated arrow;

        public ForgeCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(new ItemStack(ModItems.FORGE_ITEMS.get(DragonElement.BLOSSOM).get()));
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.createAnimatedRecipeArrow(80);
        }

        @NotNull
        @Override
        public RecipeType<ForgeRecipe> getRecipeType() {
            return FORGE;
        }

        @NotNull
        @Override
        public Component getTitle() {
            return Component.translatable("jei.iafexpansion.forge_category");
        }

        @Override
        public int getWidth() {
            return 150;
        }

        @Override
        public int getHeight() {
            return 46;
        }

        @NotNull
        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ForgeRecipe recipe, @NotNull IFocusGroup focuses) {
            DragonElement e = recipe.element();
            builder.addSlot(RecipeIngredientRole.INPUT, 6, 6).addItemStack(new ItemStack(Items.IRON_INGOT));
            builder.addSlot(RecipeIngredientRole.INPUT, 26, 6).addItemStack(new ItemStack(ModItems.BLOOD.get(e).get()));
            builder.addSlot(RecipeIngredientRole.CATALYST, 46, 6).addItemStack(new ItemStack(ModItems.FORGE_ITEMS.get(e).get()));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 6).addItemStack(new ItemStack(ModItems.INGOT.get(e).get()));
        }

        @Override
        public void draw(ForgeRecipe recipe, @NotNull IRecipeSlotsView slots, @NotNull GuiGraphics graphics, double mouseX, double mouseY) {
            this.slot.draw(graphics, 5, 5);
            this.slot.draw(graphics, 25, 5);
            this.slot.draw(graphics, 45, 5);
            this.slot.draw(graphics, 119, 5);
            this.arrow.draw(graphics, 78, 6);
            Component hint = Component.translatable("jei.iafexpansion.forge_breath",
                Component.translatable("entity.iafexpansion." + recipe.element().entityId()));
            graphics.drawString(Minecraft.getInstance().font, hint, 2, 30, 0x5A2A2A, false);
        }
    }
}
