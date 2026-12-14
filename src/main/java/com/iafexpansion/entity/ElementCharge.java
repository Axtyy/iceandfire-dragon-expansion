package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonCharge;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.element.ElementBreath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

/** The fireball-style breath projectile, one entity type for every element. */
public class ElementCharge extends EntityDragonCharge {
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(ElementCharge.class, EntityDataSerializers.INT);

    public ElementCharge(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public ElementCharge(EntityType<? extends Fireball> type, Level level, EntityDragonBase shooter, double ax, double ay, double az, DragonElement element) {
        super(type, level, shooter, ax, ay, az);
        this.setElement(element);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ELEMENT, 0);
    }

    public DragonElement getElement() {
        DragonElement[] values = DragonElement.values();
        return values[Math.max(0, Math.min(values.length - 1, this.entityData.get(ELEMENT)))];
    }

    public void setElement(DragonElement element) {
        this.entityData.set(ELEMENT, element.ordinal());
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", this.getElement().id());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setElement(DragonElement.byId(tag.getString("Element")));
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ElementBreath.mainParticle(this.getElement()),
                    this.getX() + (this.random.nextDouble() - 0.5) * this.getBbWidth(),
                    this.getY() + (this.random.nextDouble() - 0.5) * this.getBbWidth(),
                    this.getZ() + (this.random.nextDouble() - 0.5) * this.getBbWidth(), 0.0, 0.0, 0.0);
            }
        }
        if (this.getElement() == DragonElement.CINDER && this.isInWater()) {
            this.discard();
            return;
        }
        super.tick();
    }

    @Override
    protected boolean shouldBurn() {
        return this.getElement() == DragonElement.CINDER;
    }

    @NotNull
    @Override
    protected ParticleOptions getTrailParticle() {
        return ElementBreath.accentParticle(this.getElement());
    }

    @Override
    public DamageSource causeDamage(@Nullable Entity cause) {
        return new DamageSource(this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(this.getElement().damageType()), this, cause);
    }

    @Override
    public void destroyArea(Level level, BlockPos center, EntityDragonBase dragon) {
        ElementBreath.breathArea(level, center, dragon, this.getElement(), true);
    }

    @Override
    public float getDamage() {
        return ExpansionConfig.BREATH_DAMAGE.get().floatValue();
    }
}
