package com.iafexpansion.event;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonCharge;
import com.github.alexthe666.iceandfire.misc.IafDamageRegistry;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.element.ElementBreath;
import com.iafexpansion.entity.AurumDragon;
import com.iafexpansion.entity.ElementCharge;
import com.iafexpansion.entity.IElementDragon;
import com.iafexpansion.item.ElementArmorItem;
import com.iafexpansion.item.ElementSwordItem;
import com.iafexpansion.item.GraveboneBladeItem;
import com.iafexpansion.registry.ModEffects;
import com.iafexpansion.registry.ModEntities;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = IafExpansion.MODID)
public final class CommonEvents {
    private CommonEvents() {
    }

    /**
     * Ice and Fire's dragon AI fires its own breath projectiles from a private method. When the shooter is an expansion dragon,
     * swap the projectile for the element's charge.
     */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide || !(entity instanceof EntityDragonCharge charge) || entity instanceof ElementCharge) {
            return;
        }
        if (charge.getOwner() instanceof IElementDragon elementDragon && charge.getOwner() instanceof EntityDragonBase dragon) {
            event.setCanceled(true);
            ElementCharge replacement = new ElementCharge(ModEntities.ELEMENT_CHARGE.get(), event.getLevel(), dragon,
                charge.xPower, charge.yPower, charge.zPower, elementDragon.getElement());
            replacement.setPos(charge.getX(), charge.getY(), charge.getZ());
            replacement.setDeltaMovement(charge.getDeltaMovement());
            event.getLevel().addFreshEntity(replacement);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide) {
            return;
        }
        // Glitched: jitter to a random nearby spot about once a second.
        if (living.hasEffect(ModEffects.GLITCHED.get()) && living.tickCount % 20 == 0 && !living.isPassenger() && !living.isVehicle()) {
            var r = living.getRandom();
            living.randomTeleport(living.getX() + (r.nextDouble() - 0.5) * 4.0, living.getY(), living.getZ() + (r.nextDouble() - 0.5) * 4.0, true);
        }
        if (living.hasEffect(ModEffects.SOAKED.get()) && living.isOnFire()) {
            living.clearFire();
        }
        if (living instanceof Mob mob && mob.hasEffect(ModEffects.CHARMED.get()) && mob.tickCount % 10 == 0) {
            LivingEntity target = mob.getTarget();
            if (target instanceof Player || target instanceof EntityDragonBase) {
                mob.setTarget(null);
            }
            if (mob instanceof Enemy && mob.getTarget() == null) {
                List<Mob> others = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(16.0),
                    other -> other != mob && other instanceof Enemy && other.isAlive() && !other.hasEffect(ModEffects.CHARMED.get()));
                others.stream().min((a, b) -> Double.compare(a.distanceToSqr(mob), b.distanceToSqr(mob))).ifPresent(mob::setTarget);
            }
        }
    }

    /** Matrix dragons sometimes blink out of the way of an attack. */
    @SubscribeEvent
    public static void onAttacked(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !(target instanceof IElementDragon ie) || ie.getElement() != DragonElement.MATRIX) {
            return;
        }
        if (target.isVehicle() || ((EntityDragonBase) target).isModelDead() || event.getSource().getEntity() == null
            || target.getRandom().nextFloat() > 0.25F) {
            return;
        }
        var r = target.getRandom();
        for (int i = 0; i < 8; i++) {
            if (target.randomTeleport(target.getX() + (r.nextDouble() - 0.5) * 12.0, target.getY() + r.nextInt(3), target.getZ() + (r.nextDouble() - 0.5) * 12.0, true)) {
                target.playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.6F);
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        float amount = event.getAmount();
        // Soaked targets take double lightning damage.
        if (target.hasEffect(ModEffects.SOAKED.get()) && (source.is(DamageTypes.LIGHTNING_BOLT) || source.is(IafDamageRegistry.DRAGON_LIGHTNING_TYPE))) {
            amount *= 2.0F;
        }
        // Dragonsteel swords use the same element matchups as breath.
        if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker
            && attacker.getMainHandItem().getItem() instanceof ElementSwordItem sword) {
            amount *= ElementBreath.damageMultiplier(sword.element, target);
        }
        // A full scale armor set protects against its own element's breath.
        for (DragonElement e : DragonElement.values()) {
            if (source.is(e.damageType()) && countArmor(target, e, ElementArmorItem.Kind.SCALE) >= 4) {
                amount *= 0.2F;
            }
        }
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        DamageSource source = event.getSource();
        boolean byBlackFrost = source.is(DragonElement.BLACK_FROST.damageType());
        boolean byBlade = source.getEntity() instanceof LivingEntity killer && killer.getMainHandItem().getItem() instanceof GraveboneBladeItem;
        if (byBlackFrost || byBlade) {
            ElementBreath.raiseDead(victim);
        }
    }

    /** Taking gold from a hoard wakes any wild Aurum dragon nearby. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof BlockGoldPile) && !event.getState().is(BlockTags.GOLD_ORES)
            && !event.getState().is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isCreative() || player.level().isClientSide) {
            return;
        }
        AABB box = new AABB(event.getPos()).inflate(48.0);
        for (AurumDragon aurum : player.level().getEntitiesOfClass(AurumDragon.class, box, d -> !d.isTame() && !d.isModelDead())) {
            aurum.setInSittingPose(false);
            aurum.setTarget(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 20 != 0) {
            return;
        }
        for (DragonElement e : DragonElement.values()) {
            if (countArmor(player, e, ElementArmorItem.Kind.DRAGONSTEEL) >= 4) {
                applySetBonus(player, e);
            }
            if (e == DragonElement.AURUM && countArmor(player, e, ElementArmorItem.Kind.SCALE) >= 4) {
                effect(player, MobEffects.LUCK, 0);
            }
        }
    }

    private static void applySetBonus(Player player, DragonElement e) {
        switch (e) {
            case BLOSSOM -> effect(player, MobEffects.REGENERATION, 0);
            case TIDE -> {
                effect(player, MobEffects.WATER_BREATHING, 0);
                if (player.isInWater()) {
                    effect(player, MobEffects.DOLPHINS_GRACE, 0);
                }
            }
            case DUNE -> {
                if (player.level().getBlockState(player.blockPosition().below()).is(BlockTags.SAND)) {
                    effect(player, MobEffects.MOVEMENT_SPEED, 1);
                }
            }
            case CINDER -> effect(player, MobEffects.FIRE_RESISTANCE, 0);
            case ECHO -> player.removeEffect(MobEffects.DARKNESS);
            case TEMPEST -> {
                effect(player, MobEffects.JUMP, 1);
                if (player.isShiftKeyDown() && !player.onGround()) {
                    effect(player, MobEffects.SLOW_FALLING, 0);
                }
            }
            case MATRIX -> {
                // Full set: immune to glitches.
                player.removeEffect(ModEffects.GLITCHED.get());
            }
            case TWINFANG -> {
                effect(player, MobEffects.FIRE_RESISTANCE, 0);
                player.setTicksFrozen(0);
            }
            case STARFALL -> {
                effect(player, MobEffects.NIGHT_VISION, 0);
                if (player.isShiftKeyDown() && !player.onGround()) {
                    effect(player, MobEffects.SLOW_FALLING, 0);
                }
            }
            case ECLIPSE -> {
                effect(player, MobEffects.NIGHT_VISION, 0);
                if (player.isShiftKeyDown() && player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 7) {
                    effect(player, MobEffects.INVISIBILITY, 0);
                }
            }
            default -> {
            }
        }
    }

    private static void effect(Player player, net.minecraft.world.effect.MobEffect effect, int amplifier) {
        int duration = effect == MobEffects.NIGHT_VISION ? 260 : 60;
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, true));
    }

    public static int countArmor(LivingEntity entity, DragonElement element, ElementArmorItem.Kind kind) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof ElementArmorItem armor && armor.element == element && armor.kind == kind) {
                count++;
            }
        }
        return count;
    }
}
