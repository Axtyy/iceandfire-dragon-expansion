package com.iafexpansion.compat.jade;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.Locale;

/** Jade tooltip for every Ice and Fire / expansion dragon: color, stage, gender and owner. */
@WailaPlugin
public class ExpansionJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(DragonInfo.INSTANCE, EntityDragonBase.class);
    }

    public enum DragonInfo implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = new ResourceLocation(IafExpansion.MODID, "dragon_info");

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!(accessor.getEntity() instanceof EntityDragonBase dragon)) {
                return;
            }
            String variant = dragon.getVariantName(dragon.getVariant());
            String color = variant == null ? "" : variant.replace("_", " ").trim();
            if (!color.isEmpty()) {
                color = Character.toUpperCase(color.charAt(0)) + color.substring(1).toLowerCase(Locale.ROOT);
            }
            tooltip.add(Component.literal(color + " - Stage " + dragon.getDragonStage() + " - " + (dragon.isMale() ? "Male" : "Female"))
                .withStyle(ChatFormatting.AQUA));
            if (dragon.isModelDead()) {
                tooltip.add(Component.literal("Dead").withStyle(ChatFormatting.DARK_RED));
            } else if (dragon.isTame() && dragon.getOwnerUUID() != null) {
                Player owner = dragon.level().getPlayerByUUID(dragon.getOwnerUUID());
                String name = owner != null ? owner.getGameProfile().getName() : dragon.getOwnerUUID().toString().substring(0, 8);
                tooltip.add(Component.literal("Owner: " + name).withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.literal("Wild").withStyle(ChatFormatting.GRAY));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
