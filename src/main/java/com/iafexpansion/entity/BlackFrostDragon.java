package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDreadQueen;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Black Frost, the Dread Queen's undead ice dragon. A boss: always fully grown, never tamed, and usually ridden by the Queen.
 * Anything its breath kills rises again as a Dread mob.
 */
public class BlackFrostDragon extends IceFamilyDragon {
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private boolean queenSeen;

    public BlackFrostDragon(EntityType<? extends EntityDragonBase> type, Level level) {
        super(type, level, DragonElement.BLACK_FROST);
        double health = ExpansionConfig.BLACK_FROST_HEALTH.get();
        double damage = ExpansionConfig.BLACK_FROST_DAMAGE.get();
        this.minimumHealth = health;
        this.maximumHealth = health;
        this.minimumDamage = damage;
        this.maximumDamage = damage;
        this.minimumArmor = 20.0;
        this.maximumArmor = 20.0;
        this.xpReward = 1000;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityDragonBase.bakeAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty, @NotNull MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        data = super.finalizeSpawn(level, difficulty, reason, data, tag);
        this.growDragon(125);
        this.setAgingDisabled(true);
        this.setVariant(0);
        this.setHealth(this.getMaxHealth());
        this.setHunger(100);
        return data;
    }

    /** Spawns Black Frost with the Dread Queen on its back. */
    public static BlackFrostDragon summon(ServerLevelAccessor level, double x, double y, double z) {
        BlackFrostDragon dragon = (BlackFrostDragon) ModEntities.dragon(DragonElement.BLACK_FROST).create(level.getLevel());
        if (dragon == null) {
            return null;
        }
        dragon.moveTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), MobSpawnType.EVENT, null, null);
        level.addFreshEntity(dragon);
        EntityDreadQueen queen = ModEntities.DREAD_QUEEN.get().create(level.getLevel());
        if (queen != null) {
            queen.moveTo(x, y, z, dragon.getYRot(), 0.0F);
            queen.finalizeSpawn(level, level.getCurrentDifficultyAt(dragon.blockPosition()), MobSpawnType.EVENT, null, null);
            queen.setPersistenceRequired();
            level.addFreshEntity(queen);
            queen.startRiding(dragon, true);
        }
        return dragon;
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
        if (entity instanceof EntityDreadQueen || entity instanceof com.github.alexthe666.iceandfire.entity.EntityDreadMob) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return super.shouldTarget(entity);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        boolean hasQueen = this.getPassengers().stream().anyMatch(p -> p instanceof EntityDreadQueen);
        if (hasQueen) {
            this.queenSeen = true;
        } else if (this.queenSeen && this.tickCount % 40 == 0 && !this.isModelDead()) {
            // The Queen has fallen: Black Frost is enraged.
            this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 1, true, true));
            this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 0, true, true));
        }
        if (this.isSleeping()) {
            this.setInSittingPose(false);
        }
        // A dead dragon stays as a body: the Dread Queen climbs off and fights on her own.
        if (this.isModelDead() && this.isVehicle()) {
            this.ejectPassengers();
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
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

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("QueenSeen", this.queenSeen);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.queenSeen = tag.getBoolean("QueenSeen");
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }
}
