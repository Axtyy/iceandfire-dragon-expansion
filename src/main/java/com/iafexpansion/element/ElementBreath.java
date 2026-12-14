package com.iafexpansion.element;

import com.github.alexthe666.iceandfire.api.event.DragonFireDamageWorldEvent;
import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDreadMob;
import com.github.alexthe666.iceandfire.entity.IafDragonDestructionManager;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.block.ElementForgeBlockEntity;
import com.iafexpansion.entity.GoldStatue;
import com.iafexpansion.entity.IElementDragon;
import com.iafexpansion.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * What each element's breath does to blocks and creatures. Mirrors Ice and Fire's IafDragonDestructionManager.
 */
public final class ElementBreath {
    private ElementBreath() {
    }

    /** Applies a breath hit (stream or charge) centered on a block. Server side only. */
    public static void breathArea(Level level, BlockPos center, EntityDragonBase dragon, DragonElement element, boolean charge) {
        if (level.isClientSide || MinecraftForge.EVENT_BUS.post(new DragonFireDamageWorldEvent(dragon, center.getX(), center.getY(), center.getZ()))) {
            return;
        }
        int stage = Math.max(1, dragon.getDragonStage());
        RandomSource random = dragon.getRandom();
        boolean grief = ExpansionConfig.BREATH_GRIEFING.get() && ForgeEventFactory.getMobGriefingEvent(level, dragon) && DragonUtils.canGrief(dragon);
        int radius = charge ? (stage <= 3 ? 2 : 3) : (stage <= 3 ? 1 : (stage == 4 ? 2 : 3));
        float f = radius + 0.5F;
        double radiusSq = f * f;
        double damageRadius = charge ? radius + 1.0 : (stage <= 3 ? 3.5 : 2.5 + f * 1.2);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof ElementForgeBlockEntity forge) {
                forge.onBreath(element);
                continue;
            }
            if (grief && center.distSqr(pos) <= radiusSq && random.nextFloat() > (float) (center.distSqr(pos) / radiusSq) * 0.85F) {
                attackBlock(level, dragon, element, pos.immutable(), random);
            }
        }

        // Starfall charges land like small meteors.
        if (charge && element == DragonElement.STARFALL) {
            level.explode(dragon, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 1.2F + stage * 0.35F,
                grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        }
        float baseDamage = charge
            ? Math.max(1, stage - 1) * 2.0F
            : (float) (stage * ExpansionConfig.BREATH_DAMAGE.get());
        Entity cause = dragon.getRidingPlayer() != null ? dragon.getRidingPlayer() : dragon;
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(element.damageType()), dragon, cause);
        AABB box = new AABB(center).inflate(damageRadius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (DragonUtils.onSameTeam(dragon, target) || dragon.is(target) || !dragon.hasLineOfSight(target) || dragon.isPassengerOfSameVehicle(target)) {
                continue;
            }
            if (target.getVehicle() == dragon) {
                continue;
            }
            float damage = baseDamage * damageMultiplier(element, target);
            target.hurt(source, damage);
            applyEffect(target, dragon, element, stage, charge);
        }
    }

    public static float damageMultiplier(DragonElement element, LivingEntity target) {
        float mult = 1.0F;
        if (element == DragonElement.BLOSSOM && target.getMobType() == MobType.UNDEAD) {
            mult *= 2.5F;
        }
        if (target instanceof IElementDragon other) {
            if (element.rival() == other.getElement()) {
                mult *= 1.5F;
            }
            if (other.getElement() == element) {
                mult *= 0.25F;
            }
        }
        return mult;
    }

    /** Status effect applied to anything hit by the breath. Also used by dragonsteel swords. */
    public static void applyEffect(LivingEntity target, EntityDragonBase dragon, DragonElement element, int stage, boolean charge) {
        int scale = charge ? 2 : 1;
        switch (element) {
            case BLOSSOM -> {
                if (target instanceof Mob && !(target instanceof IElementDragon)) {
                    target.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), (60 + stage * 40) * scale, 0));
                } else if (target instanceof Player) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40 * scale, 0));
                }
                purifyThrall(target);
            }
            case TIDE -> {
                target.addEffect(new MobEffectInstance(ModEffects.SOAKED.get(), (100 + stage * 60) * scale, 0));
                target.clearFire();
                if (dragon != null) {
                    target.knockback(0.4 * scale, dragon.getX() - target.getX(), dragon.getZ() - target.getZ());
                }
            }
            case DUNE -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (40 + stage * 20) * scale, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 * scale, 0));
            }
            case CINDER -> target.setSecondsOnFire((4 + stage * 2) * scale);
            case ECHO -> target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100 * scale, 0));
            case TEMPEST -> {
                if (dragon != null) {
                    target.knockback(0.6 + stage * 0.25 * scale, dragon.getX() - target.getX(), dragon.getZ() - target.getZ());
                }
                target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10 + stage * 4 * scale, 1));
            }
            case ECLIPSE -> {
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, (100 + stage * 20) * scale, 0));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60 * scale, 0));
            }
            case AURUM -> {
                if (!tryGild(target, dragon) && target instanceof Player) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 * scale, 3));
                }
            }
            case BLACK_FROST -> EntityDataProvider.getCapability(target).ifPresent(data -> data.frozenData.setFrozen(target, 60 * stage * scale));
            case MATRIX -> target.addEffect(new MobEffectInstance(ModEffects.GLITCHED.get(), (60 + stage * 20) * scale, 0));
            case TWINFANG -> {
                // One head burns, the other freezes: each hit is one or the other.
                if (target.getRandom().nextBoolean()) {
                    target.setSecondsOnFire((3 + stage * 2) * scale);
                } else {
                    target.clearFire();
                    EntityDataProvider.getCapability(target).ifPresent(data -> data.frozenData.setFrozen(target, 30 * stage * scale));
                }
            }
            case STARFALL -> {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, (120 + stage * 40) * scale, 0));
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
            }
        }
    }

    /** Blossom breath turns badly hurt Dread Thralls back into ordinary skeletons. */
    private static void purifyThrall(LivingEntity target) {
        if (target instanceof EntityDreadMob && target.isAlive() && target.getHealth() < target.getMaxHealth() * 0.3F
            && target.getType().toString().contains("dread_thrall")) {
            Skeleton skeleton = EntityType.SKELETON.create(target.level());
            if (skeleton != null) {
                skeleton.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), target.getXRot());
                target.level().addFreshEntity(skeleton);
                target.discard();
            }
        }
    }

    /** Aurum breath: mobs that are nearly dead (or unlucky) are turned into gold statues. */
    private static boolean tryGild(LivingEntity target, EntityDragonBase dragon) {
        // Only real, ownerless, non-boss mobs. Never statues (that nested statue data and disconnected players), eggs, pets, bosses, villagers or named mobs.
        if (!(target instanceof Mob) || target instanceof EntityDragonBase || !target.isAlive() || !target.canChangeDimensions()
            || target instanceof com.github.alexthe666.iceandfire.entity.util.IDeadMob
            || (target instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerUUID() != null)
            || target.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)
            || target instanceof net.minecraft.world.entity.npc.Npc || target.hasCustomName()) {
            return false;
        }
        if (target.getMaxHealth() > 150) {
            return false;
        }
        boolean weak = target.getHealth() < target.getMaxHealth() * 0.35F;
        if (weak || (dragon != null && dragon.getRandom().nextInt(6) == 0)) {
            GoldStatue statue = GoldStatue.fromEntity(target);
            if (statue != null) {
                target.level().addFreshEntity(statue);
                target.discard();
                return true;
            }
        }
        return false;
    }

    /** Called when something is killed by Black Frost's breath or the Gravebone Blade: it rises as a Dread mob. */
    public static void raiseDead(LivingEntity victim) {
        if (victim instanceof Player || victim instanceof EntityDragonBase || victim instanceof EntityDreadMob) {
            return;
        }
        Entity raised = EntityDreadMob.necromancyEntity(victim);
        if (raised != null) {
            raised.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.getYRot(), victim.getXRot());
            victim.level().addFreshEntity(raised);
        }
    }

    private static void attackBlock(Level level, EntityDragonBase dragon, DragonElement element, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof IDragonProof || !DragonUtils.canDragonBreak(state, dragon)) {
            return;
        }
        if (state.getDestroySpeed(level, pos) < 0) {
            return;
        }
        BlockState result = transform(element, state, random);
        if (result != state) {
            level.setBlockAndUpdate(pos, result);
        }
        decorate(level, element, pos, result, random);
    }

    /** The terrain conversion for each element. Returns the input state when nothing changes. */
    public static BlockState transform(DragonElement element, BlockState in, RandomSource random) {
        boolean soil = in.getBlock() instanceof SpreadingSnowyDirtBlock || in.is(Blocks.DIRT) || in.is(Blocks.COARSE_DIRT) || in.is(Blocks.ROOTED_DIRT);
        boolean stone = in.is(BlockTags.BASE_STONE_OVERWORLD) || in.is(Tags.Blocks.COBBLESTONE);
        boolean plant = in.is(BlockTags.LEAVES) || in.is(BlockTags.FLOWERS) || in.is(BlockTags.CROPS) || in.is(BlockTags.REPLACEABLE);
        return switch (element) {
            case BLOSSOM -> {
                if (soil) yield Blocks.MOSS_BLOCK.defaultBlockState();
                if (stone && random.nextInt(3) == 0) yield Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                if (in.is(BlockTags.LEAVES)) yield Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState();
                if (in.is(Blocks.FIRE)) yield Blocks.AIR.defaultBlockState();
                yield in;
            }
            case TIDE -> {
                if (in.is(Blocks.FIRE) || in.is(Blocks.SOUL_FIRE) || in.is(Blocks.SNOW) || in.is(Blocks.POWDER_SNOW)) yield Blocks.AIR.defaultBlockState();
                if (in.getFluidState().is(FluidTags.LAVA)) yield in.getFluidState().isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
                if (soil) yield Blocks.MUD.defaultBlockState();
                if (in.is(Tags.Blocks.COBBLESTONE)) yield Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                if (in.is(Blocks.MAGMA_BLOCK)) yield Blocks.BLACKSTONE.defaultBlockState();
                if (plant && !in.is(BlockTags.LEAVES)) yield Blocks.AIR.defaultBlockState();
                yield in;
            }
            case DUNE -> {
                if (soil || in.is(Blocks.GRAVEL) || in.is(Blocks.MUD)) yield Blocks.SAND.defaultBlockState();
                if (stone && random.nextInt(2) == 0) yield Blocks.SANDSTONE.defaultBlockState();
                if (in.is(BlockTags.LEAVES)) yield Blocks.AIR.defaultBlockState();
                if (in.is(BlockTags.FLOWERS) || in.is(BlockTags.CROPS)) yield Blocks.DEAD_BUSH.defaultBlockState();
                yield in;
            }
            case CINDER -> {
                if (soil) yield Blocks.NETHERRACK.defaultBlockState();
                if (stone) yield random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
                if (in.is(BlockTags.LOGS) || in.is(BlockTags.PLANKS)) yield Blocks.AIR.defaultBlockState();
                if (in.getFluidState().is(FluidTags.WATER) && in.is(Blocks.WATER)) yield Blocks.AIR.defaultBlockState();
                if (plant || in.is(Blocks.SNOW) || in.is(Blocks.ICE)) yield Blocks.AIR.defaultBlockState();
                yield in;
            }
            case ECHO -> {
                if (soil || stone || in.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || in.is(Blocks.GRAVEL)) yield Blocks.SCULK.defaultBlockState();
                if (plant) yield Blocks.AIR.defaultBlockState();
                yield in;
            }
            case TEMPEST -> {
                if (plant || in.is(Blocks.SNOW) || in.is(Tags.Blocks.GLASS_PANES) || in.is(Blocks.FIRE)) yield Blocks.AIR.defaultBlockState();
                yield in;
            }
            case ECLIPSE -> {
                if (isLightSource(in)) yield Blocks.AIR.defaultBlockState();
                if (in.getBlock() instanceof SpreadingSnowyDirtBlock) yield Blocks.PODZOL.defaultBlockState();
                if (in.is(BlockTags.FLOWERS)) yield Blocks.WITHER_ROSE.defaultBlockState();
                yield in;
            }
            case AURUM -> {
                if (stone && random.nextInt(25) == 0) yield Blocks.GILDED_BLACKSTONE.defaultBlockState();
                yield in;
            }
            case BLACK_FROST -> IafDragonDestructionManager.transformBlockIce(in);
            case MATRIX -> in; // code rain leaves the world alone
            case TWINFANG -> {
                if (random.nextBoolean()) {
                    if (soil) yield Blocks.NETHERRACK.defaultBlockState();
                    if (stone) yield random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
                    if (plant || in.is(Blocks.SNOW)) yield Blocks.AIR.defaultBlockState();
                    yield in;
                }
                yield IafDragonDestructionManager.transformBlockIce(in);
            }
            case STARFALL -> in; // starfire itself does not change blocks; its charges blast craters
        };
    }

    private static boolean isLightSource(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.TORCH || b == Blocks.WALL_TORCH || b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH
            || b == Blocks.LANTERN || b == Blocks.SOUL_LANTERN || b == Blocks.REDSTONE_TORCH || b == Blocks.REDSTONE_WALL_TORCH
            || b == Blocks.CAMPFIRE || b == Blocks.SOUL_CAMPFIRE || b == Blocks.JACK_O_LANTERN || b == Blocks.FIRE;
    }

    /** Extra blocks placed on top of converted terrain: flowers, fire, sculk veins. */
    private static void decorate(Level level, DragonElement element, BlockPos pos, BlockState placed, RandomSource random) {
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir() || !placed.isSolidRender(level, pos)) {
            return;
        }
        switch (element) {
            case BLOSSOM -> {
                if (random.nextInt(4) == 0 && placed.is(Blocks.MOSS_BLOCK)) {
                    BlockState flower = random.nextBoolean()
                        ? Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4))
                        : (random.nextBoolean() ? Blocks.PINK_TULIP.defaultBlockState() : Blocks.ALLIUM.defaultBlockState());
                    level.setBlockAndUpdate(above, flower);
                }
            }
            case CINDER -> {
                if (random.nextBoolean()) {
                    level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                }
            }
            case BLACK_FROST -> {
                if (random.nextInt(12) == 0) {
                    level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- client visuals

    /** Particles drawn along the breath stream. */
    public static void spawnStreamParticle(Level level, DragonElement element, double x, double y, double z, RandomSource random) {
        double s = 0.35;
        double ox = (random.nextDouble() - 0.5) * s, oy = (random.nextDouble() - 0.5) * s, oz = (random.nextDouble() - 0.5) * s;
        ParticleOptions main = mainParticle(element);
        level.addParticle(main, x + ox, y + oy, z + oz, ox * 0.1, oy * 0.1, oz * 0.1);
        if (random.nextInt(3) == 0) {
            level.addParticle(accentParticle(element), x - ox, y - oy, z - oz, 0, 0.02, 0);
        }
    }

    public static ParticleOptions mainParticle(DragonElement element) {
        return switch (element) {
            case BLOSSOM -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PINK_PETALS.defaultBlockState());
            case TIDE -> ParticleTypes.SPLASH;
            case DUNE -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
            case CINDER -> ParticleTypes.FLAME;
            case ECHO -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState());
            case TEMPEST -> ParticleTypes.CLOUD;
            case ECLIPSE -> ParticleTypes.SQUID_INK;
            case AURUM -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GOLD_BLOCK.defaultBlockState());
            case BLACK_FROST -> ParticleTypes.SNOWFLAKE;
            case MATRIX -> new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.2F, 1.0F, 0.4F), 1.3F);
            case STARFALL -> ParticleTypes.END_ROD;
            case TWINFANG -> ParticleTypes.FLAME;
        };
    }

    public static ParticleOptions accentParticle(DragonElement element) {
        return switch (element) {
            case BLOSSOM -> ParticleTypes.CHERRY_LEAVES;
            case TIDE -> ParticleTypes.FALLING_WATER;
            case DUNE -> new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
            case CINDER -> ParticleTypes.LAVA;
            case ECHO -> ParticleTypes.SCULK_SOUL;
            case TEMPEST -> ParticleTypes.POOF;
            case ECLIPSE -> ParticleTypes.LARGE_SMOKE;
            case AURUM -> ParticleTypes.WAX_ON;
            case BLACK_FROST -> ParticleTypes.SOUL;
            case MATRIX -> ParticleTypes.HAPPY_VILLAGER;
            case STARFALL -> ParticleTypes.FIREWORK;
            case TWINFANG -> ParticleTypes.SNOWFLAKE;
        };
    }

    public static SoundEvent breathSound(DragonElement element) {
        return switch (element) {
            case BLOSSOM -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case TIDE -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
            case DUNE -> SoundEvents.SAND_BREAK;
            case CINDER -> SoundEvents.FIRECHARGE_USE;
            case ECHO -> SoundEvents.WARDEN_SONIC_CHARGE;
            case TEMPEST -> SoundEvents.ELYTRA_FLYING;
            case ECLIPSE -> SoundEvents.SOUL_ESCAPE;
            case AURUM -> SoundEvents.ENCHANTMENT_TABLE_USE;
            case BLACK_FROST -> SoundEvents.GLASS_BREAK;
            case MATRIX -> SoundEvents.NOTE_BLOCK_BIT.value();
            case STARFALL -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case TWINFANG -> SoundEvents.FIRECHARGE_USE;
        };
    }

    public static SoundEvent chargeSound(DragonElement element) {
        return switch (element) {
            case ECHO -> SoundEvents.WARDEN_SONIC_BOOM;
            case TIDE -> SoundEvents.TRIDENT_RIPTIDE_3;
            case CINDER -> SoundEvents.BLAZE_SHOOT;
            case TEMPEST -> SoundEvents.ENDER_DRAGON_FLAP;
            case MATRIX -> SoundEvents.BEACON_POWER_SELECT;
            case STARFALL -> SoundEvents.FIREWORK_ROCKET_LARGE_BLAST;
            default -> SoundEvents.ENDER_DRAGON_SHOOT;
        };
    }

    /** Block rendered for the element's breath projectile. */
    public static BlockState chargeBlock(DragonElement element) {
        return switch (element) {
            case BLOSSOM -> Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState();
            case TIDE -> Blocks.PRISMARINE.defaultBlockState();
            case DUNE -> Blocks.SANDSTONE.defaultBlockState();
            case CINDER -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case ECHO -> Blocks.SCULK.defaultBlockState();
            case TEMPEST -> Blocks.WHITE_WOOL.defaultBlockState();
            case ECLIPSE -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case AURUM -> Blocks.GOLD_BLOCK.defaultBlockState();
            case BLACK_FROST -> Blocks.BLUE_ICE.defaultBlockState();
            case MATRIX -> Blocks.EMERALD_BLOCK.defaultBlockState();
            case STARFALL -> Blocks.GLOWSTONE.defaultBlockState();
            case TWINFANG -> Blocks.MAGMA_BLOCK.defaultBlockState();
        };
    }
}
