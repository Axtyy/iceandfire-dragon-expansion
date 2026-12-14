package com.iafexpansion.item;

import com.iafexpansion.entity.BlackFrostDragon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

/** Blow it at night to summon Black Frost and the Dread Queen. Consumed on use. */
public class DreadHornItem extends Item {
    public DreadHornItem(Properties properties) {
        super(properties);
    }

    @NotNull
    @Override
    public InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isDay()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.iafexpansion.dread_horn_day").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(6).value(), SoundSource.PLAYERS, 16.0F, 0.6F);
        if (level instanceof ServerLevel server) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2;
            double x = player.getX() + Math.cos(angle) * 24;
            double z = player.getZ() + Math.sin(angle) * 24;
            double y = Math.max(player.getY() + 12, server.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) x, (int) z) + 6);
            BlackFrostDragon dragon = BlackFrostDragon.summon(server, x, y, z);
            if (dragon != null) {
                dragon.setTarget(player);
                server.getPlayers(p -> p.distanceToSqr(player) < 256 * 256)
                    .forEach(p -> p.displayClientMessage(Component.translatable("message.iafexpansion.black_frost_summoned").withStyle(ChatFormatting.DARK_AQUA), false));
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 200);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion.dread_horn.desc").withStyle(ChatFormatting.DARK_AQUA));
    }
}
