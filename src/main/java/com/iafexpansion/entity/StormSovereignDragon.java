package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The Storm Sovereign: an ancient Tempest alpha that rules the Stormcrown. A boss: fully grown, never tamed. */
public class StormSovereignDragon extends LightningFamilyDragon {
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);

    public StormSovereignDragon(EntityType<? extends EntityDragonBase> type, Level level) {
        super(type, level, DragonElement.TEMPEST);
        this.minimumHealth = 700;
        this.maximumHealth = 700;
        this.minimumDamage = 20;
        this.maximumDamage = 20;
        this.minimumArmor = 15;
        this.maximumArmor = 15;
        this.xpReward = 800;
        this.setPersistenceRequired();
    }

    public static StormSovereignDragon summon(ServerLevelAccessor level, double x, double y, double z) {
        StormSovereignDragon dragon = ModEntities.STORM_SOVEREIGN.get().create(level.getLevel());
        if (dragon == null) {
            return null;
        }
        dragon.moveTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(dragon);
        return dragon;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, difficulty, reason, data, tag);
        this.growDragon(125);
        this.setAgingDisabled(true);
        this.setVariant(0);
        this.setGender(true);
        this.setHealth(this.getMaxHealth());
        this.setHunger(100);
        return data;
    }

    @Override
    public boolean isTame() {
        return false;
    }

    @NotNull
    @Override
    public InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return super.shouldTarget(entity);
    }

    @Override
    public boolean isTimeToWake() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public ResourceLocation getDeadLootTable() {
        return new ResourceLocation(IafExpansion.MODID, "entities/dragon/storm_sovereign");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
            if (this.isSleeping()) {
                this.setInSittingPose(false);
            }
        }
    }

    @Override
    public void startSeenByPlayer(@NotNull ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(@NotNull ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }
}
