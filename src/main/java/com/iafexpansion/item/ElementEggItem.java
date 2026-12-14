package com.iafexpansion.item;

import com.iafexpansion.element.DragonElement;
import com.iafexpansion.entity.ElementEgg;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

public class ElementEggItem extends Item {
    public final DragonElement element;
    public final int variant;

    public ElementEggItem(DragonElement element, int variant) {
        super(new Properties().stacksTo(1));
        this.element = element;
        this.variant = variant;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("dragon.iafexpansion." + this.element.color(this.variant)).withStyle(this.element.textColor));
        tooltip.add(Component.translatable("item.iafexpansion.dragon_egg.hatch." + this.element.id()).withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @NotNull
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Level level = context.getLevel();
        if (!level.isClientSide) {
            ElementEgg egg = new ElementEgg(ModEntities.ELEMENT_EGG.get(), level);
            egg.setElementAndVariant(this.element, this.variant);
            egg.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            egg.onPlayerPlace(context.getPlayer());
            if (stack.hasCustomHoverName()) {
                egg.setCustomName(stack.getHoverName());
            }
            level.addFreshEntity(egg);
        }
        if (!context.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
