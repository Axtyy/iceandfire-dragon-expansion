package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityFireDragon;
import com.iafexpansion.element.DragonElement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** Expansion dragon built on Ice and Fire's fire dragon model. Generated variants: IceFamilyDragon, LightningFamilyDragon. */
public class FireFamilyDragon extends EntityFireDragon implements IElementDragon {
    private final DragonElement element;

    public FireFamilyDragon(EntityType<? extends EntityDragonBase> type, Level level, DragonElement element) {
        super(type, level);
        this.element = element;
        ElementDragonHelper.init(this, element);
    }

    @Override
    public DragonElement getElement() {
        return this.element;
    }

    @Override
    protected boolean shouldTarget(Entity entity) {
        boolean base = super.shouldTarget(entity);
        return this.element == null ? base : ElementDragonHelper.shouldTarget(this, this.element, entity, base);
    }

    @Override
    public boolean isTimeToWake() {
        return this.element == null ? super.isTimeToWake() : ElementDragonHelper.isTimeToWake(this, this.element);
    }

    @Override
    public void setVariant(int variant) {
        super.setVariant(this.element == null ? variant : Math.floorMod(variant, this.element.colorCount()));
    }

    @Override
    public String getVariantName(int variant) {
        return ElementDragonHelper.variantName(this.element, variant);
    }

    @Override
    public Item getVariantScale(int variant) {
        return ElementDragonHelper.scale(this.element, variant);
    }

    @Override
    public Item getVariantEgg(int variant) {
        return ElementDragonHelper.egg(this.element, variant);
    }

    @Override
    public Item getSummoningCrystal() {
        return ElementDragonHelper.summoningCrystal(this.element);
    }

    @Override
    public Item getBloodItem() {
        return ElementDragonHelper.blood(this.element);
    }

    @Override
    public Item getFleshItem() {
        return ElementDragonHelper.flesh(this.element);
    }

    @Override
    public ItemLike getHeartItem() {
        return ElementDragonHelper.heart(this.element);
    }

    @Override
    public ItemStack getSkull() {
        return ElementDragonHelper.skull(this.element);
    }

    @Override
    public ResourceLocation getDeadLootTable() {
        return ElementDragonHelper.lootTable(this, this.element);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return ElementDragonHelper.isFood(this.element, stack);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        if (this.element != null && ElementDragonHelper.isImmune(this.element, source)) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean canMate(@NotNull Animal other) {
        return super.canMate(other) && ElementDragonHelper.canMate(this.element, (EntityDragonBase) other);
    }

    @Override
    public EntityDragonEgg createEgg(EntityDragonBase mate) {
        return ElementDragonHelper.createEgg(this, this.element);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.element != null) {
            ElementDragonHelper.tick(this, this.element);
        }
    }

    @Override
    protected void breathFireAtPos(BlockPos target) {
        ElementDragonHelper.breathFireAtPos(this, this.element, target);
    }

    @Override
    public void riderShootFire(Entity controller) {
        ElementDragonHelper.riderShootFire(this, this.element, controller);
    }

    @Override
    public void stimulateFire(double x, double y, double z, int syncType) {
        ElementDragonHelper.stimulateFire(this, this.element, x, y, z, syncType);
    }
}
