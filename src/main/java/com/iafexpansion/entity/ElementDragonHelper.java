package com.iafexpansion.entity;

import com.github.alexthe666.iceandfire.IceAndFire;
import com.github.alexthe666.iceandfire.api.event.DragonFireEvent;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.message.MessageDragonSyncFire;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.element.ElementBreath;
import com.iafexpansion.registry.ModEntities;
import com.iafexpansion.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;

/**
 * Behavior shared by every expansion dragon, regardless of which Ice and Fire dragon class it extends.
 */
public final class ElementDragonHelper {
    private ElementDragonHelper() {
    }

    public static void init(EntityDragonBase d, DragonElement e) {
        switch (e) {
            case CINDER -> {
                d.setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
                d.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
                d.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
            }
            case TIDE, BLACK_FROST -> d.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
            default -> {
            }
        }
    }

    public static String variantName(DragonElement e, int variant) {
        return e.color(variant) + "_";
    }

    public static Item scale(DragonElement e, int variant) {
        return ModItems.scales(e, variant);
    }

    public static Item egg(DragonElement e, int variant) {
        return ModItems.egg(e, variant);
    }

    public static Item blood(DragonElement e) {
        var blood = ModItems.BLOOD.get(e);
        return blood != null ? blood.get() : IafItemRegistry.ICE_DRAGON_BLOOD.get();
    }

    public static Item flesh(DragonElement e) {
        var flesh = ModItems.FLESH.get(e);
        return flesh != null ? flesh.get() : Items.ROTTEN_FLESH;
    }

    public static ItemLike heart(DragonElement e) {
        return ModItems.HEART.get(e).get();
    }

    public static Item summoningCrystal(DragonElement e) {
        return switch (e.family) {
            case FIRE -> IafItemRegistry.SUMMONING_CRYSTAL_FIRE.get();
            case ICE -> IafItemRegistry.SUMMONING_CRYSTAL_ICE.get();
            case LIGHTNING -> IafItemRegistry.SUMMONING_CRYSTAL_LIGHTNING.get();
        };
    }

    public static ItemStack skull(DragonElement e) {
        return new ItemStack(switch (e.family) {
            case FIRE -> IafItemRegistry.DRAGON_SKULL_FIRE.get();
            case ICE -> IafItemRegistry.DRAGON_SKULL_ICE.get();
            case LIGHTNING -> IafItemRegistry.DRAGON_SKULL_LIGHTNING.get();
        });
    }

    public static ResourceLocation lootTable(EntityDragonBase d, DragonElement e) {
        String suffix;
        if (d.getDeathStage() >= d.getAgeInDays() / 5 / 2) {
            suffix = "skeleton";
        } else {
            suffix = d.isMale() ? "male" : "female";
        }
        return new ResourceLocation(IafExpansion.MODID, "entities/dragon/" + e.entityId() + "_" + suffix);
    }

    /** Breeding food. */
    public static boolean isFood(DragonElement e, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return switch (e) {
            case BLOSSOM -> stack.is(Items.HONEY_BOTTLE) || stack.is(Items.SWEET_BERRIES);
            case TIDE -> stack.is(ItemTags.FISHES);
            case DUNE -> stack.is(Items.RABBIT) || stack.is(Items.COOKED_RABBIT);
            case CINDER -> stack.is(Items.MAGMA_CREAM);
            case TWINFANG -> stack.is(Items.MAGMA_CREAM) || stack.is(Items.SNOWBALL);
            case ECHO -> stack.is(Items.ECHO_SHARD);
            case TEMPEST -> stack.is(Items.PHANTOM_MEMBRANE);
            case ECLIPSE -> stack.is(Items.INK_SAC) || stack.is(Items.GLOW_INK_SAC);
            case MATRIX -> stack.is(Items.REDSTONE);
            case STARFALL -> stack.is(Items.GLOWSTONE_DUST);
            case AURUM, BLACK_FROST -> false; // cannot breed: no love mode
        };
    }

    /** Adds rival and element-specific rules on top of Ice and Fire's targeting. */
    public static boolean shouldTarget(EntityDragonBase d, DragonElement e, Entity entity, boolean base) {
        if (entity instanceof IElementDragon other && entity instanceof EntityDragonBase otherDragon) {
            if (!d.isTame() && other.getElement() == e.rival() && other.getElement() != e && !otherDragon.isMobDead()) {
                return true;
            }
            if (other.getElement() == e) {
                return false;
            }
        }
        if (e == DragonElement.ECHO && !d.isTame() && entity instanceof LivingEntity living && living.isShiftKeyDown()) {
            return false;
        }
        return base;
    }

    public static boolean isTimeToWake(EntityDragonBase d, DragonElement e) {
        if (e == DragonElement.BLACK_FROST) {
            return true;
        }
        if (e == DragonElement.ECLIPSE) {
            return !d.level().isDay() || d.getCommand() == 2;
        }
        return d.level().isDay() || d.getCommand() == 2;
    }

    /** @return true when immune, false to fall back to the normal checks. */
    public static boolean isImmune(DragonElement e, DamageSource source) {
        if (source.is(e.damageType())) {
            return true;
        }
        return switch (e) {
            case CINDER -> source.is(DamageTypeTags.IS_FIRE);
            case TWINFANG -> source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FREEZING);
            case TIDE -> source.is(DamageTypes.DROWN);
            case TEMPEST, STARFALL -> source.is(DamageTypeTags.IS_FALL);
            case ECHO -> source.is(DamageTypes.SONIC_BOOM);
            case BLACK_FROST -> source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.DROWN);
            default -> false;
        };
    }

    public static boolean canMate(DragonElement e, EntityDragonBase other) {
        return e.hatchable && other instanceof IElementDragon o && o.getElement() == e;
    }

    public static ElementEgg createEgg(EntityDragonBase d, DragonElement e) {
        ElementEgg egg = new ElementEgg(ModEntities.ELEMENT_EGG.get(), d.level());
        egg.setElementAndVariant(e, d.getRandom().nextInt(e.colorCount()));
        egg.setPos(Mth.floor(d.getX()) + 0.5, Mth.floor(d.getY()) + 1, Mth.floor(d.getZ()) + 0.5);
        return egg;
    }

    /** Element passives, run every tick after Ice and Fire's own aiStep. */
    public static void tick(EntityDragonBase d, DragonElement e) {
        Level level = d.level();
        if (level.isClientSide || d.isModelDead()) {
            return;
        }
        switch (e) {
            case ECLIPSE -> {
                if (d.tickCount % 20 == 0 && level.isDay() && !level.isRaining() && !d.isSleeping()
                    && level.canSeeSky(d.blockPosition().above((int) d.getBbHeight()))) {
                    if (d.isTame()) {
                        d.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false));
                    } else {
                        d.hurt(level.damageSources().magic(), 2.0F);
                    }
                }
            }
            case TEMPEST -> {
                for (Entity passenger : d.getPassengers()) {
                    if (passenger instanceof Player player) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false));
                    }
                }
            }
            case MATRIX -> {
                // Bullet time: projectiles aimed at the dragon's side slow to a crawl and drop.
                for (net.minecraft.world.entity.projectile.Projectile p : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                    d.getBoundingBox().inflate(10.0), p -> !(p instanceof ElementCharge) && p.getOwner() != d
                        && !(p.getOwner() instanceof LivingEntity shooter && d.isTame() && d.isOwnedBy(shooter)))) {
                    p.setDeltaMovement(p.getDeltaMovement().scale(0.55));
                }
            }
            case DUNE -> {
                // A sleeping wild Dune dragon buried in sand bursts out when a player comes close.
                if (!d.isTame() && d.isSleeping() && d.tickCount % 10 == 0 && isOnSand(d)) {
                    Player near = level.getNearestPlayer(d, 10.0);
                    if (near != null && !near.isCreative() && !near.isSpectator()) {
                        d.setInSittingPose(false);
                        d.setTarget(near);
                    }
                }
            }
            default -> {
            }
        }
    }

    public static boolean isOnSand(EntityDragonBase d) {
        return d.level().getBlockState(d.blockPosition().below()).is(BlockTags.SAND)
            || d.level().getBlockState(d.blockPosition()).is(BlockTags.SAND);
    }

    // -------------------------------------------------------------------------------------------- breath

    public static void breathFireAtPos(EntityDragonBase d, DragonElement e, BlockPos target) {
        if (d.isBreathingFire()) {
            if (d.isActuallyBreathingFire()) {
                d.setYRot(d.yBodyRot);
                if (d.tickCount % 7 == 0) {
                    d.playSound(ElementBreath.breathSound(e), 4.0F, 1.0F);
                }
                d.stimulateFire(target.getX() + 0.5F, target.getY() + 0.5F, target.getZ() + 0.5F, 1);
            }
        } else {
            d.setBreathingFire(true);
        }
    }

    public static void riderShootFire(EntityDragonBase d, DragonElement e, Entity controller) {
        if (d.getRandom().nextInt(5) == 0 && !d.isBaby()) {
            if (d.getAnimation() != EntityDragonBase.ANIMATION_FIRECHARGE) {
                d.setAnimation(EntityDragonBase.ANIMATION_FIRECHARGE);
            } else if (d.getAnimationTick() == 20) {
                d.setYRot(d.yBodyRot);
                Vec3 look = controller.getLookAngle();
                shootCharge(d, e, look.x, look.y, look.z);
            }
        } else if (d.isBreathingFire()) {
            if (d.isActuallyBreathingFire()) {
                d.setYRot(d.yBodyRot);
                if (d.tickCount % 7 == 0) {
                    d.playSound(ElementBreath.breathSound(e), 4.0F, 1.0F);
                }
                HitResult hit = d.rayTraceRider(controller, 10 * d.getDragonStage(), 1.0F);
                if (hit != null) {
                    d.stimulateFire(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 1);
                }
            }
        } else {
            d.setBreathingFire(true);
        }
    }

    public static void shootCharge(EntityDragonBase d, DragonElement e, double dx, double dy, double dz) {
        Vec3 head = d.getHeadPosition();
        dx += d.getRandom().nextGaussian() * 0.0075;
        dy += d.getRandom().nextGaussian() * 0.0075;
        dz += d.getRandom().nextGaussian() * 0.0075;
        d.playSound(ElementBreath.chargeSound(e), 4.0F, 1.0F);
        ElementCharge charge = new ElementCharge(ModEntities.ELEMENT_CHARGE.get(), d.level(), d, dx, dy, dz, e);
        charge.setPos(head.x, head.y, head.z);
        if (!d.level().isClientSide) {
            d.level().addFreshEntity(charge);
        }
    }

    /** Replacement for Ice and Fire's stimulateFire: streams the element's breath toward a point. */
    public static void stimulateFire(EntityDragonBase d, DragonElement e, double burnX, double burnY, double burnZ, int syncType) {
        if (MinecraftForge.EVENT_BUS.post(new DragonFireEvent(d, burnX, burnY, burnZ))) {
            return;
        }
        Level level = d.level();
        if (syncType == 1 && !level.isClientSide) {
            IceAndFire.sendMSGToAll(new MessageDragonSyncFire(d.getId(), burnX, burnY, burnZ, 0));
        }
        if (syncType == 2 && level.isClientSide) {
            IceAndFire.NETWORK_WRAPPER.sendToServer(new MessageDragonSyncFire(d.getId(), burnX, burnY, burnZ, 0));
        }
        if (syncType == 3 && !level.isClientSide) {
            IceAndFire.sendMSGToAll(new MessageDragonSyncFire(d.getId(), burnX, burnY, burnZ, 5));
        }
        if (syncType == 4 && level.isClientSide) {
            IceAndFire.NETWORK_WRAPPER.sendToServer(new MessageDragonSyncFire(d.getId(), burnX, burnY, burnZ, 5));
        }

        if (syncType > 2 && syncType < 6) {
            if (d.getAnimation() != EntityDragonBase.ANIMATION_FIRECHARGE) {
                d.setAnimation(EntityDragonBase.ANIMATION_FIRECHARGE);
            } else if (d.getAnimationTick() == 20) {
                d.setYRot(d.yBodyRot);
                Vec3 head = d.getHeadPosition();
                shootCharge(d, e, burnX - head.x, burnY - head.y, burnZ - head.z);
                d.randomizeAttacks();
            }
            return;
        }

        d.getNavigation().stop();
        d.burnParticleX = burnX;
        d.burnParticleY = burnY;
        d.burnParticleZ = burnZ;
        Vec3 head = d.getHeadPosition();
        double dx = burnX - head.x;
        double dy = burnY - head.y;
        double dz = burnZ - head.z;
        double distance = Math.max(2.5 * d.distanceToSqr(burnX, burnY, burnZ), 0.0);
        double conquered = d.burnProgress / 40.0 * distance;
        int increment = Math.max(1, (int) Math.ceil(conquered / 100.0));
        int particleChance = d.getDragonStage() <= 3 ? 4 : 2;
        for (int i = 0; i < conquered; i += increment) {
            double px = head.x + dx * (i / distance);
            double py = head.y + dy * (i / distance);
            double pz = head.z + dz * (i / distance);
            if (d.canPositionBeSeen(px, py, pz)) {
                if (level.isClientSide && d.getRandom().nextInt(particleChance) == 0) {
                    ElementBreath.spawnStreamParticle(level, e, px, py, pz, d.getRandom());
                }
            } else if (!level.isClientSide) {
                HitResult result = level.clip(new ClipContext(new Vec3(d.getX(), d.getY() + d.getEyeHeight(), d.getZ()),
                    new Vec3(px, py, pz), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d));
                ElementBreath.breathArea(level, BlockPos.containing(result.getLocation()), d, e, false);
            }
        }
        if (d.burnProgress >= 40 && d.canPositionBeSeen(burnX, burnY, burnZ)) {
            double sx = burnX + d.getRandom().nextFloat() * 3.0 - 1.5;
            double sy = burnY + d.getRandom().nextFloat() * 3.0 - 1.5;
            double sz = burnZ + d.getRandom().nextFloat() * 3.0 - 1.5;
            if (!level.isClientSide) {
                ElementBreath.breathArea(level, BlockPos.containing(sx, sy, sz), d, e, false);
            } else {
                for (int i = 0; i < 4; i++) {
                    ElementBreath.spawnStreamParticle(level, e, sx, sy, sz, d.getRandom());
                }
            }
        }
    }
}
