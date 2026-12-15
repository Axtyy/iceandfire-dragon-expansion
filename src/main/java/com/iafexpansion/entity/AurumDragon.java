package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The legendary golden dragon. Never hatches; a wild one can be won over with gifts of gold blocks while it sleeps.
 */
public class AurumDragon extends FireFamilyDragon {
    /** Set once aging has been turned back on for a tamed Aurum (roost dragons spawn with aging disabled). */
    private static final String AGING_RESTORED = "IafxAgingRestored";
    private boolean agingRestored;

    public AurumDragon(EntityType<? extends EntityDragonBase> type, Level level) {
        super(type, level, DragonElement.AURUM);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.agingRestored = tag.getBoolean(AGING_RESTORED);
        // Aurums tamed before this fix stayed frozen at their roost age: let them grow again, once.
        if (this.isTame() && !this.agingRestored) {
            this.setAgingDisabled(false);
            this.agingRestored = true;
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(AGING_RESTORED, this.agingRestored);
    }

    /** A visitor who sneaks, or who brings gold, does not wake a sleeping Aurum. */
    public static boolean isRespectfulVisitor(Player player) {
        return player.isShiftKeyDown() || player.getMainHandItem().is(Items.GOLD_BLOCK) || player.getOffhandItem().is(Items.GOLD_BLOCK);
    }

    @Override
    public void updateCheckPlayer() {
        if (!this.isTame() && this.isSleeping()) {
            Player near = this.level().getNearestPlayer(this, this.getBoundingBox().getSize() * 3.0);
            if (near != null && isRespectfulVisitor(near)) {
                return;
            }
        }
        super.updateCheckPlayer();
    }

    /** A wild Aurum in its dark lair settles back to sleep at any hour once it calms down. */
    @Override
    public boolean isTimeToWake() {
        if (!this.isTame() && !this.level().canSeeSky(this.blockPosition().above((int) this.getBbHeight()))) {
            return false;
        }
        return super.isTimeToWake();
    }

    @NotNull
    @Override
    public InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!this.isTame() && !this.isModelDead() && stack.is(Items.GOLD_BLOCK)) {
            if (!this.isSleeping()) {
                if (!this.level().isClientSide) {
                    player.displayClientMessage(Component.translatable("message.iafexpansion.aurum_awake"), true);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + this.getBbHeight(), this.getZ(), 20, 1.0, 1.0, 1.0, 0.1);
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.8F);
                if (this.getRandom().nextInt(ExpansionConfig.AURUM_TAME_CHANCE.get()) == 0) {
                    this.setTame(true);
                    this.setOwnerUUID(player.getUUID());
                    // Wild roost dragons do not age; a tamed Aurum grows up like any other dragon.
                    this.setAgingDisabled(false);
                    this.agingRestored = true;
                    this.setTarget(null);
                    server.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + this.getBbHeight(), this.getZ(), 12, 1.5, 1.0, 1.5, 0.1);
                    player.displayClientMessage(Component.translatable("message.iafexpansion.aurum_tamed"), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.iafexpansion.aurum_gift"), true);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }
}
