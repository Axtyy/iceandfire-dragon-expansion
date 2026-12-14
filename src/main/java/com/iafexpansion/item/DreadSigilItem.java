package com.iafexpansion.item;

import com.iafexpansion.dread.DreadLands;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;

/** Used on the floor inside a Mausoleum, it breaks the Seal Below and opens a Dread Portal to the Dread Lands. */
public class DreadSigilItem extends Item {
    public DreadSigilItem(Properties properties) {
        super(properties);
    }

    @NotNull
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide || player == null) {
            return InteractionResult.SUCCESS;
        }
        if (DreadLands.isDread(level)) {
            player.displayClientMessage(Component.translatable("message.iafexpansion.dread_sigil_inside").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        if (!DreadLands.isInsideMausoleum(level, context.getClickedPos())) {
            player.displayClientMessage(Component.translatable("message.iafexpansion.dread_sigil_need_mausoleum").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        if (!DreadLands.openPortal(level, context.getClickedPos(), context.getClickedFace())) {
            player.displayClientMessage(Component.translatable("message.iafexpansion.dread_sigil_need_floor").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        player.displayClientMessage(Component.translatable("message.iafexpansion.dread_portal_opened").withStyle(ChatFormatting.DARK_AQUA), false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iafexpansion.dread_sigil.desc").withStyle(ChatFormatting.DARK_AQUA));
    }
}
