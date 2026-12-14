package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import com.iafexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

/**
 * Egg for the expansion dragons. Extends Ice and Fire's egg so breeding code accepts it; each element has its own way to hatch.
 */
public class ElementEgg extends EntityDragonEgg {
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(ElementEgg.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(ElementEgg.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WARM = SynchedEntityData.defineId(ElementEgg.class, EntityDataSerializers.BOOLEAN);

    private boolean conditionCache;

    public ElementEgg(EntityType<? extends ElementEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ELEMENT, 0);
        this.entityData.define(VARIANT, 0);
        this.entityData.define(WARM, false);
    }

    public void setElementAndVariant(DragonElement element, int variant) {
        this.entityData.set(ELEMENT, element.ordinal());
        this.entityData.set(VARIANT, Math.floorMod(variant, element.colorCount()));
    }

    public DragonElement getElement() {
        int i = this.entityData.get(ELEMENT);
        DragonElement[] values = DragonElement.values();
        return values[Math.max(0, Math.min(values.length - 1, i))];
    }

    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    /** True while the egg's hatching conditions are met (makes it wobble on the client). */
    public boolean isWarm() {
        return this.entityData.get(WARM);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", this.getElement().id());
        tag.putInt("ElementVariant", this.getVariant());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setElementAndVariant(DragonElement.byId(tag.getString("Element")), tag.getInt("ElementVariant"));
    }

    @Override
    public void updateEggCondition() {
        if (this.tickCount % 20 == 0) {
            this.conditionCache = this.checkCondition();
            this.entityData.set(WARM, this.conditionCache);
        }
        if (this.conditionCache) {
            this.setDragonAge(this.getDragonAge() + 1);
        }
        if (this.getDragonAge() > ExpansionConfig.EGG_HATCH_TIME.get()) {
            this.hatch();
        }
    }

    /** The hatching condition for each element. */
    public boolean checkCondition() {
        Level level = this.level();
        BlockPos pos = this.blockPosition();
        return switch (this.getElement()) {
            case BLOSSOM -> countFlowers(pos) >= 4;
            case TIDE -> level.getFluidState(pos).is(FluidTags.WATER);
            case DUNE -> level.getBlockState(pos.below()).is(BlockTags.SAND) && level.isDay() && level.canSeeSky(pos);
            case TWINFANG -> twinNest(level, pos);
            case CINDER -> level.getFluidState(pos).is(FluidTags.LAVA) || level.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK);
            case ECHO -> level.getBlockState(pos.below()).is(Blocks.SCULK) && level.getMaxLocalRawBrightness(pos) <= 7;
            case TEMPEST -> pos.getY() >= 150 && level.canSeeSky(pos);
            case ECLIPSE -> level.getMaxLocalRawBrightness(pos) <= 3;
            case MATRIX -> level.getBlockState(pos.below()).is(Blocks.REDSTONE_BLOCK);
            case STARFALL -> !level.isDay() && pos.getY() >= 120 && level.canSeeSky(pos);
            default -> false;
        };
    }

    /** Twinfang eggs need both fire (lava, magma, fire, campfire) and ice (ice, snow) within 2 blocks. */
    public static boolean twinNest(Level level, BlockPos center) {
        boolean hot = false, cold = false;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            net.minecraft.world.level.block.state.BlockState s = level.getBlockState(p);
            if (s.getFluidState().is(FluidTags.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES)) {
                hot = true;
            } else if (s.is(BlockTags.ICE) || s.is(BlockTags.SNOW)) {
                cold = true;
            }
            if (hot && cold) {
                return true;
            }
        }
        return false;
    }

    private int countFlowers(BlockPos center) {
        int count = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 1, 3))) {
            if (this.level().getBlockState(p).is(BlockTags.FLOWERS)) {
                count++;
            }
        }
        return count;
    }

    private void hatch() {
        DragonElement element = this.getElement();
        EntityType<? extends EntityDragonBase> type = ModEntities.dragon(element);
        EntityDragonBase dragon = type.create(this.level());
        if (dragon == null) {
            this.discard();
            return;
        }
        dragon.setVariant(this.getVariant());
        dragon.setGender(this.getRandom().nextBoolean());
        dragon.setPos(this.blockPosition().getX() + 0.5, this.blockPosition().getY() + 1, this.blockPosition().getZ() + 0.5);
        dragon.setHunger(50);
        if (this.hasCustomName()) {
            dragon.setCustomName(this.getCustomName());
        }
        dragon.setTame(true);
        dragon.setOwnerUUID(this.getOwnerId());
        this.level().addFreshEntity(dragon);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.3, this.getZ(), 20, 0.3, 0.3, 0.3, 0.05);
        }
        this.playSound(IafSoundRegistry.EGG_HATCH, 2.5F, 1.0F);
        this.discard();
    }

    public ItemStack getEggItem() {
        return new ItemStack(ModItems.egg(this.getElement(), this.getVariant()));
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_DROWNING)) {
            return false;
        }
        if (!this.level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !this.isRemoved()) {
            this.spawnAtLocation(this.getEggItem(), 0.0F);
        }
        this.discard();
        return true;
    }
}
