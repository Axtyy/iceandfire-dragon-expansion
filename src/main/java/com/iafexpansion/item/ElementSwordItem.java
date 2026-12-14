package com.iafexpansion.item;

import com.iafexpansion.element.DragonElement;
import com.iafexpansion.element.ElementBreath;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

/** Dragonsteel sword: hits apply the element's breath effect (no terrain changes). */
public class ElementSwordItem extends SwordItem {
    public final DragonElement element;

    public ElementSwordItem(DragonElement element, Tier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
        this.element = element;
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (!target.level().isClientSide) {
            ElementBreath.applyEffect(target, null, this.element, 2, false);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion.dragonsteel_sword.desc." + this.element.id()).withStyle(this.element.textColor));
    }
}
