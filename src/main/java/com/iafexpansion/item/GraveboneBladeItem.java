package com.iafexpansion.item;

import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

/** Made from Black Frost's bones. Freezes targets; creatures it kills rise as Dread mobs (see CommonEvents). */
public class GraveboneBladeItem extends SwordItem {
    public GraveboneBladeItem(Properties properties) {
        super(ElementMaterials.graveboneTier(), 3, -2.4F, properties);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (!target.level().isClientSide) {
            EntityDataProvider.getCapability(target).ifPresent(data -> data.frozenData.setFrozen(target, 80));
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion.gravebone_blade.desc").withStyle(ChatFormatting.DARK_AQUA));
    }
}
