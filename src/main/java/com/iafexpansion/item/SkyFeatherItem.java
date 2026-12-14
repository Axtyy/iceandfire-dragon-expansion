package com.iafexpansion.item;

import com.iafexpansion.aerie.Aerie;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

/** Use it high above the Overworld (above height 250) to rise into the Aerie, with your dragon. Use it in the Aerie to return. */
public class SkyFeatherItem extends Item {
    public SkyFeatherItem(Properties properties) {
        super(properties);
    }

    @NotNull
    @Override
    public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(stack);
        }
        if (Aerie.isAerie(level)) {
            Aerie.descend(sp);
        } else if (level.dimension() == Level.OVERWORLD && player.getY() >= Aerie.ENTRY_HEIGHT) {
            Aerie.ascend(sp);
        } else {
            player.displayClientMessage(Component.translatable("message.iafexpansion.sky_feather_higher", Aerie.ENTRY_HEIGHT).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 1.0F, 1.4F);
        player.getCooldowns().addCooldown(this, 100);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion.sky_feather.desc").withStyle(ChatFormatting.AQUA));
    }
}
