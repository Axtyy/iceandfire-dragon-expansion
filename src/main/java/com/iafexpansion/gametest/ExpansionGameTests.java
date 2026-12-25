package com.iafexpansion.gametest;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonFireCharge;
import com.github.alexthe666.iceandfire.entity.EntityDreadQueen;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.iafexpansion.ExpansionConfig;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.block.ElementForgeBlockEntity;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.element.ElementBreath;
import com.iafexpansion.entity.BlackFrostDragon;
import com.iafexpansion.entity.ElementCharge;
import com.iafexpansion.entity.ElementEgg;
import com.iafexpansion.entity.GoldStatue;
import com.iafexpansion.entity.IElementDragon;
import com.iafexpansion.registry.ModBlocks;
import com.iafexpansion.registry.ModEntities;
import com.iafexpansion.registry.ModFeatures;
import com.iafexpansion.registry.ModItems;
import com.iafexpansion.world.ElementRoostFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Automated in-game checks, run with `gradlew runGameTestServer`. */
@GameTestHolder(IafExpansion.MODID)
@PrefixGameTestTemplate(false)
public class ExpansionGameTests {

    /** Every dragon spawns, survives, and can breathe at a target without errors. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void allDragonsSpawnAndBreathe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (DragonElement e : DragonElement.values()) {
            EntityDragonBase dragon = ModEntities.dragon(e).create(level);
            helper.assertTrue(dragon != null, "could not create " + e);
            BlockPos pos = helper.absolutePos(new BlockPos(8, 2, 8));
            dragon.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null, null);
            dragon.growDragon(60);
            level.addFreshEntity(dragon);
            helper.assertTrue(dragon instanceof IElementDragon ie && ie.getElement() == e, "wrong element for " + e);
            helper.assertTrue(dragon.getVariantScale(dragon.getVariant()) != null, "no scale item for " + e);
            helper.assertTrue(dragon.getDeadLootTable().getNamespace().equals(IafExpansion.MODID), "loot table namespace for " + e);
            for (int i = 0; i < 5; i++) {
                dragon.burnProgress = 40;
                dragon.stimulateFire(pos.getX() + 6, pos.getY(), pos.getZ() + 6, 1);
            }
            dragon.discard();
        }
        helper.succeed();
    }

    /** Each element's breath converts the terrain it should. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breathConvertsTerrain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Object[][] cases = {
            {DragonElement.BLOSSOM, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK},
            {DragonElement.TIDE, Blocks.DIRT, Blocks.MUD},
            {DragonElement.DUNE, Blocks.GRASS_BLOCK, Blocks.SAND},
            {DragonElement.CINDER, Blocks.DIRT, Blocks.NETHERRACK},
            {DragonElement.ECHO, Blocks.STONE, Blocks.SCULK},
            {DragonElement.ECLIPSE, Blocks.TORCH, Blocks.AIR},
            {DragonElement.TEMPEST, Blocks.OAK_LEAVES, Blocks.AIR},
        };
        for (Object[] c : cases) {
            DragonElement e = (DragonElement) c[0];
            BlockState in = ((net.minecraft.world.level.block.Block) c[1]).defaultBlockState();
            net.minecraft.world.level.block.Block expected = (net.minecraft.world.level.block.Block) c[2];
            BlockState out = ElementBreath.transform(e, in, level.getRandom());
            helper.assertTrue(out.is(expected), e + " turned " + in + " into " + out + ", expected " + expected);
        }
        // And for real in the world: a Cinder dragon's breath area converts dirt.
        BlockPos center = new BlockPos(8, 1, 8);
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
            helper.setBlock(p, Blocks.DIRT);
        }
        EntityDragonBase dragon = ModEntities.dragon(DragonElement.CINDER).create(level);
        BlockPos abs = helper.absolutePos(new BlockPos(8, 4, 2));
        dragon.moveTo(abs.getX(), abs.getY(), abs.getZ(), 0, 0);
        dragon.growDragon(80);
        level.addFreshEntity(dragon);
        for (int i = 0; i < 20; i++) {
            ElementBreath.breathArea(level, helper.absolutePos(center), dragon, DragonElement.CINDER, false);
        }
        int converted = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
            if (helper.getBlockState(p).is(Blocks.NETHERRACK)) {
                converted++;
            }
        }
        dragon.discard();
        helper.assertTrue(converted > 0, "Cinder breath converted no dirt");
        helper.succeed();
    }

    /** A Tide egg in water hatches into a tame Tide dragon. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tideEggHatchesInWater(GameTestHelper helper) {
        BlockPos water = new BlockPos(8, 2, 8);
        helper.setBlock(water.below(), Blocks.STONE);
        helper.setBlock(water, Blocks.WATER);
        ElementEgg egg = new ElementEgg(ModEntities.ELEMENT_EGG.get(), helper.getLevel());
        egg.setElementAndVariant(DragonElement.TIDE, 2);
        egg.setDragonAge(ExpansionConfig.EGG_HATCH_TIME.get() - 40);
        BlockPos abs = helper.absolutePos(water);
        egg.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        helper.getLevel().addFreshEntity(egg);
        helper.succeedWhen(() -> {
            List<? extends EntityDragonBase> hatched = helper.getLevel().getEntitiesOfClass(EntityDragonBase.class,
                new AABB(abs).inflate(4), d -> d.getType() == ModEntities.dragon(DragonElement.TIDE));
            helper.assertTrue(!hatched.isEmpty(), "no Tide dragon hatched yet");
            helper.assertTrue(hatched.get(0).getVariant() == 2, "hatchling has the wrong color");
            helper.assertTrue(hatched.get(0).isTame(), "hatchling is not tame");
        });
    }

    /** An elemental forge makes dragonsteel while the matching dragon breathes on it. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void forgeMakesDragonsteel(GameTestHelper helper) {
        DragonElement e = DragonElement.TEMPEST;
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.FORGES.get(e).get());
        ElementForgeBlockEntity forge = (ElementForgeBlockEntity) helper.getBlockEntity(pos);
        forge.inventory.setItem(ElementForgeBlockEntity.SLOT_BLOOD, new ItemStack(ModItems.BLOOD.get(e).get()));
        forge.inventory.setItem(ElementForgeBlockEntity.SLOT_INPUT, new ItemStack(Items.IRON_INGOT));
        helper.onEachTick(() -> forge.onBreath(e));
        helper.succeedWhen(() -> helper.assertTrue(forge.inventory.getItem(ElementForgeBlockEntity.SLOT_OUTPUT).is(ModItems.INGOT.get(e).get()),
            "no dragonsteel yet"));
    }

    /** The wrong element's breath does not heat a forge. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void forgeIgnoresOtherElements(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.FORGES.get(DragonElement.ECHO).get());
        ElementForgeBlockEntity forge = (ElementForgeBlockEntity) helper.getBlockEntity(pos);
        forge.onBreath(DragonElement.CINDER);
        helper.assertTrue(forge.data.get(2) == 0, "forge heated by the wrong element");
        helper.succeed();
    }

    /** Ice and Fire's own fire charges fired by an expansion dragon are swapped for element charges. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void iafChargeIsReplaced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityDragonBase dragon = ModEntities.dragon(DragonElement.DUNE).create(level);
        BlockPos abs = helper.absolutePos(new BlockPos(4, 4, 4));
        dragon.moveTo(abs.getX(), abs.getY(), abs.getZ(), 0, 0);
        dragon.growDragon(60);
        level.addFreshEntity(dragon);
        EntityDragonFireCharge iaf = new EntityDragonFireCharge(IafEntityRegistry.FIRE_DRAGON_CHARGE.get(), level, dragon, 1, 0, 0);
        iaf.setPos(abs.getX(), abs.getY() + 3, abs.getZ());
        level.addFreshEntity(iaf);
        AABB box = new AABB(abs).inflate(16);
        helper.assertTrue(level.getEntitiesOfClass(EntityDragonFireCharge.class, box).isEmpty(), "Ice and Fire charge was not removed");
        List<ElementCharge> charges = level.getEntitiesOfClass(ElementCharge.class, box);
        helper.assertTrue(charges.size() == 1 && charges.get(0).getElement() == DragonElement.DUNE, "no Dune charge spawned");
        dragon.discard();
        charges.forEach(ElementCharge::discard);
        helper.succeed();
    }

    /** The Dread Horn's summon brings Black Frost with the Dread Queen riding it. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void blackFrostArrivesWithQueen(GameTestHelper helper) {
        Vec3 pos = Vec3.atCenterOf(helper.absolutePos(new BlockPos(8, 4, 8)));
        BlackFrostDragon frost = BlackFrostDragon.summon(helper.getLevel(), pos.x, pos.y, pos.z);
        helper.assertTrue(frost != null, "Black Frost did not spawn");
        helper.assertTrue(frost.getDragonStage() == 5, "Black Frost is not fully grown: stage " + frost.getDragonStage());
        helper.assertTrue(frost.getPassengers().stream().anyMatch(p -> p instanceof EntityDreadQueen), "the Dread Queen is not riding");
        helper.assertTrue(frost.getMaxHealth() >= ExpansionConfig.BLACK_FROST_HEALTH.get() - 1, "boss health not applied: " + frost.getMaxHealth());
        frost.getPassengers().forEach(p -> p.discard());
        frost.discard();
        helper.succeed();
    }

    /** Aurum breath turns a badly hurt mob into a gold statue. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aurumBreathGildsMobs(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(8, 2, 8));
        pig.setHealth(1.0F);
        ElementBreath.applyEffect(pig, null, DragonElement.AURUM, 3, false);
        AABB box = new AABB(helper.absolutePos(new BlockPos(8, 2, 8))).inflate(3);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(GoldStatue.class, box).isEmpty(), "no gold statue");
        helper.assertTrue(!pig.isAlive(), "the pig is still alive");
        helper.succeed();
    }

    /**
     * Regression: Aurum breath used to gild existing statues, nesting their data until it passed the 2 MB network limit and
     * disconnected players. Oversized and nested statues must repair themselves on load, and statues must not be re-gilded.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void oversizedStatuesAreRepaired(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Build the broken save data: statue -> statue -> statue -> pig, with a 1+ MB "Brain" inside.
        net.minecraft.nbt.ListTag huge = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < 60000; i++) {
            huge.add(net.minecraft.nbt.StringTag.valueOf("memory-entry-" + i));
        }
        net.minecraft.nbt.CompoundTag pig = new net.minecraft.nbt.CompoundTag();
        pig.put("Brain", huge);
        pig.putInt("Age", 0);
        net.minecraft.nbt.CompoundTag inner = pig;
        String innerType = "minecraft:pig";
        for (int i = 0; i < 3; i++) {
            net.minecraft.nbt.CompoundTag wrap = new net.minecraft.nbt.CompoundTag();
            wrap.putString("StatueEntityType", innerType);
            wrap.put("StatueEntityTag", inner);
            inner = wrap;
            innerType = IafExpansion.MODID + ":gold_statue";
        }
        GoldStatue template = ModEntities.GOLD_STATUE.get().create(level);
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        template.saveWithoutId(saved);
        saved.putString("StatueEntityType", innerType);
        saved.put("StatueEntityTag", inner);
        helper.assertTrue(GoldStatue.sizeOf(saved) > 1_000_000, "test data is not oversized");

        GoldStatue loaded = ModEntities.GOLD_STATUE.get().create(level);
        loaded.load(saved);
        helper.assertTrue(loaded.getTrappedEntityTypeString().equals("minecraft:pig"), "nested statue not unwrapped: " + loaded.getTrappedEntityTypeString());
        int size = GoldStatue.sizeOf(loaded.getTrappedTag());
        helper.assertTrue(size < 16384, "statue data still oversized: " + size + " bytes");

        // Aurum breath must not gild a statue (or anything that is not a living mob).
        BlockPos p = helper.absolutePos(new BlockPos(8, 2, 8));
        loaded.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        level.addFreshEntity(loaded);
        for (int i = 0; i < 50; i++) {
            ElementBreath.applyEffect(loaded, null, DragonElement.AURUM, 5, false);
        }
        int statues = level.getEntitiesOfClass(GoldStatue.class, new AABB(p).inflate(3)).size();
        helper.assertTrue(statues == 1 && loaded.isAlive(), "a statue was gilded again (" + statues + " statues)");
        loaded.discard();
        helper.succeed();
    }

    /**
     * Stress test for every dragon: breath and charges against a mix of mobs, then death and harvesting of the body.
     * Fails on any exception, on any entity whose saved data grows past 64 KB, or if villagers / named mobs get gilded.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyDragonFightsAndIsHarvested(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<EntityDragonBase> dragons = new java.util.ArrayList<>();
        int x = 0;
        for (DragonElement e : DragonElement.values()) {
            BlockPos base = new BlockPos(1 + (x++ % 3) * 5, 2, 1 + ((x - 1) / 3) * 5);
            helper.setBlock(base.below(), Blocks.STONE);
            EntityDragonBase dragon = ModEntities.dragon(e).create(level);
            BlockPos abs = helper.absolutePos(base);
            dragon.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
            dragon.growDragon(e == DragonElement.BLACK_FROST ? 125 : 90);
            dragon.setGender(false);
            level.addFreshEntity(dragon);
            dragons.add(dragon);
        }
        // Targets: a villager and a named pig must never be gilded; a zombie, a sheep and a plain pig may be.
        var villager = helper.spawn(EntityType.VILLAGER, new BlockPos(8, 2, 14));
        var named = helper.spawn(EntityType.PIG, new BlockPos(10, 2, 14));
        named.setCustomName(net.minecraft.network.chat.Component.literal("Bacon"));
        helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 14));
        helper.spawn(EntityType.SHEEP, new BlockPos(12, 2, 14));
        helper.spawn(EntityType.PIG, new BlockPos(4, 2, 14));
        BlockPos target = helper.absolutePos(new BlockPos(8, 2, 14));

        for (int t = 0; t < 60; t++) {
            int tick = t;
            helper.runAtTickTime(1 + t, () -> {
                long start = System.nanoTime();
                for (EntityDragonBase d : dragons) {
                    if (!d.isAlive()) {
                        continue;
                    }
                    d.burnProgress = 40;
                    d.stimulateFire(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, 1);
                    if (tick % 20 == 0 && d instanceof IElementDragon ie) {
                        com.iafexpansion.entity.ElementDragonHelper.shootCharge(d, ie.getElement(),
                            target.getX() - d.getX(), target.getY() - d.getY(), target.getZ() - d.getZ());
                    }
                }
                long ms = (System.nanoTime() - start) / 1_000_000;
                if (tick % 10 == 0 || ms > 20) {
                    IafExpansion.LOGGER.info("[gametest] breath tick {}: {} ms for 9 dragons", tick, ms);
                }
            });
        }
        helper.runAtTickTime(80, () -> {
            // Nothing may have grown oversized data (the bug that disconnected players).
            for (net.minecraft.world.entity.Entity en : level.getEntities((net.minecraft.world.entity.Entity) null,
                new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40), en -> !(en instanceof net.minecraft.world.entity.player.Player))) {
                net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                en.saveWithoutId(tag);
                int size = GoldStatue.sizeOf(tag);
                helper.assertTrue(size < 65536, en.getType().toShortString() + " has " + size + " bytes of data");
            }
            helper.assertTrue(villager.isAlive() || villager.isRemoved() && !(villager.getRemovalReason() == net.minecraft.world.entity.Entity.RemovalReason.DISCARDED),
                "the villager was turned to gold");
            helper.assertTrue(!(named.isRemoved() && named.getRemovalReason() == net.minecraft.world.entity.Entity.RemovalReason.DISCARDED),
                "the named pig was turned to gold");
            // Kill every dragon and harvest its body: empty hand (scales, meat, heart, egg) and a glass bottle (blood).
            Player player = helper.makeMockPlayer();
            for (EntityDragonBase d : dragons) {
                d.setHealth(d.getMaxHealth());
                d.setModelDead(true);
                for (int i = 0; i < 40 && !d.isRemoved(); i++) {
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                        i % 3 == 0 ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY);
                    d.interactAt(player, Vec3.ZERO, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            long expansionDrops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40),
                it -> net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(it.getItem().getItem()).getNamespace().equals(IafExpansion.MODID)).size();
            long bottles = player.getInventory().items.stream().filter(s -> !s.isEmpty()
                && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()).getNamespace().equals(IafExpansion.MODID)).count();
            IafExpansion.LOGGER.info("[gametest] harvested bodies: {} expansion item drops, {} blood stacks", expansionDrops, bottles);
            helper.assertTrue(expansionDrops > 9, "harvesting dropped too few expansion items: " + expansionDrops);
            helper.succeed();
        });
    }

    /** Matrix dragon: egg boots up on redstone, breath glitches targets, bullet time slows arrows, and an Anomaly generates. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void matrixDragonWorks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Breath applies Glitched.
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        ElementBreath.applyEffect(pig, null, DragonElement.MATRIX, 3, false);
        helper.assertTrue(pig.hasEffect(com.iafexpansion.registry.ModEffects.GLITCHED.get()), "Matrix breath did not glitch the pig");

        // Egg condition: on a block of redstone.
        helper.setBlock(new BlockPos(13, 1, 2), Blocks.REDSTONE_BLOCK);
        ElementEgg egg = new ElementEgg(ModEntities.ELEMENT_EGG.get(), level);
        egg.setElementAndVariant(DragonElement.MATRIX, 0);
        BlockPos eggPos = helper.absolutePos(new BlockPos(13, 2, 2));
        egg.moveTo(eggPos.getX() + 0.5, eggPos.getY(), eggPos.getZ() + 0.5, 0, 0);
        level.addFreshEntity(egg);
        helper.assertTrue(egg.checkCondition(), "Matrix egg does not boot up on a redstone block");
        egg.discard();

        // Bullet time: an arrow flying past a Matrix dragon loses most of its speed.
        EntityDragonBase dragon = ModEntities.dragon(DragonElement.MATRIX).create(level);
        BlockPos dpos = helper.absolutePos(new BlockPos(8, 2, 8));
        dragon.moveTo(dpos.getX() + 0.5, dpos.getY(), dpos.getZ() + 0.5, 0, 0);
        dragon.growDragon(60);
        level.addFreshEntity(dragon);
        net.minecraft.world.entity.projectile.Arrow arrow = EntityType.ARROW.create(level);
        arrow.moveTo(dpos.getX() + 4.5, dpos.getY() + 3, dpos.getZ() + 0.5, 0, 0);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(-2.0, 0, 0);
        level.addFreshEntity(arrow);
        for (int i = 0; i < 3; i++) {
            com.iafexpansion.entity.ElementDragonHelper.tick(dragon, DragonElement.MATRIX);
        }
        double speed = arrow.getDeltaMovement().length();
        helper.assertTrue(speed < 0.5, "bullet time did not slow the arrow (speed " + speed + ")");
        arrow.discard();
        dragon.discard();

        // Anomaly: a Matrix dragon below a floating cube of glitch glass.
        BlockPos origin = helper.absolutePos(new BlockPos(8, 0, 8)).offset(60, 0, 0);
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-14, 0, -14), origin.offset(14, 0, 14))) {
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        ElementRoostFeature anomaly = (ElementRoostFeature) ModFeatures.ROOSTS.get(DragonElement.MATRIX).get();
        helper.assertTrue(anomaly.generate(level, origin, level.getRandom()), "anomaly did not generate");
        int glass = 0, corrupted = 0;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-14, -1, -14), origin.offset(14, 24, 14))) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.LIME_STAINED_GLASS) || s.is(Blocks.GREEN_STAINED_GLASS)) glass++;
            if (s.is(Blocks.BLACK_CONCRETE)) corrupted++;
        }
        List<EntityDragonBase> residents = level.getEntitiesOfClass(EntityDragonBase.class, new AABB(origin).inflate(20),
            d -> d.getType() == ModEntities.dragon(DragonElement.MATRIX));
        IafExpansion.LOGGER.info("[gametest] anomaly: {} glitch glass, {} black concrete, {} dragons", glass, corrupted, residents.size());
        helper.assertTrue(glass > 40 && corrupted > 100, "anomaly is missing its cube or ground (glass " + glass + ", concrete " + corrupted + ")");
        helper.assertTrue(residents.size() == 1, "expected one Matrix dragon at the anomaly, found " + residents.size());
        residents.forEach(EntityDragonBase::discard);
        helper.succeed();
    }

    /** Aurum taming: sneaking or carrying gold does not wake it, and a wild one sleeps in its dark lair at any hour. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void aurumCanBeApproached(GameTestHelper helper) {
        Player visitor = helper.makeMockPlayer();
        visitor.setShiftKeyDown(false);
        visitor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(com.iafexpansion.entity.AurumDragon.isRespectfulVisitor(visitor), "an ordinary visitor should wake it");
        visitor.setShiftKeyDown(true);
        helper.assertTrue(com.iafexpansion.entity.AurumDragon.isRespectfulVisitor(visitor), "a sneaking visitor should not wake it");
        visitor.setShiftKeyDown(false);
        visitor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_BLOCK));
        helper.assertTrue(com.iafexpansion.entity.AurumDragon.isRespectfulVisitor(visitor), "a visitor holding gold should not wake it");

        // A wild Aurum under a roof is always ready to sleep.
        ServerLevel level = helper.getLevel();
        BlockPos floor = new BlockPos(8, 2, 8);
        for (BlockPos p : BlockPos.betweenClosed(floor.offset(-4, 8, -4), floor.offset(4, 8, 4))) {
            helper.setBlock(p, Blocks.STONE);
        }
        EntityDragonBase aurum = ModEntities.dragon(DragonElement.AURUM).create(level);
        BlockPos abs = helper.absolutePos(floor);
        aurum.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        aurum.growDragon(20);
        level.addFreshEntity(aurum);
        helper.assertFalse(aurum.isTimeToWake(), "a wild Aurum in a dark lair should want to sleep");
        aurum.discard();
        helper.succeed();
    }

    /** The Dread Lands dimension exists and generates its frozen biomes (including Biomes O' Plenty ones). */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void dreadLandsGenerate(GameTestHelper helper) {
        ServerLevel dread = helper.getLevel().getServer().getLevel(com.iafexpansion.dread.DreadLands.KEY);
        helper.assertTrue(dread != null, "the Dread Lands dimension is not loaded");
        java.util.Set<String> allowed = java.util.Set.of("iafexpansion:bone_fields", "iafexpansion:dread_wastes", "iafexpansion:black_ice_sea",
            "biomesoplenty:tundra", "biomesoplenty:dead_forest", "biomesoplenty:muskeg", "biomesoplenty:wasteland_steppe");
        java.util.Set<String> seen = new java.util.TreeSet<>();
        java.util.Map<String, Integer> tops = new java.util.TreeMap<>();
        for (int i = 0; i < 12; i++) {
            int x = 3000 + (i % 4) * 700, z = -2000 + (i / 4) * 900;
            dread.getChunk(x >> 4, z >> 4);
            int y = dread.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z);
            BlockPos ground = new BlockPos(x, y - 1, z);
            String biome = dread.getBiome(ground.above()).unwrapKey().map(k -> k.location().toString()).orElse("?");
            helper.assertTrue(allowed.contains(biome), "unexpected biome in the Dread Lands: " + biome);
            seen.add(biome);
            tops.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(dread.getBlockState(ground).getBlock()).toString(), 1, Integer::sum);
        }
        IafExpansion.LOGGER.info("[gametest] dread lands biomes {} ground {}", seen, tops);
        helper.assertTrue(seen.size() >= 2, "only one biome found: " + seen);
        helper.succeed();
    }

    /** A Dread Sigil opens a portal in a Mausoleum; travelling in builds Rimehold and a shrine; travelling out returns home. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void dreadPortalRoundTrip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A small mock Mausoleum: Dread stone floor and walls.
        for (int x = 2; x <= 12; x++) {
            for (int z = 2; z <= 12; z++) {
                helper.setBlock(new BlockPos(x, 1, z), com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_STONE_TILE.get());
                if (x == 2 || x == 12 || z == 2 || z == 12) {
                    helper.setBlock(new BlockPos(x, 2, z), com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_STONE_BRICKS.get());
                }
            }
        }
        BlockPos floor = helper.absolutePos(new BlockPos(7, 1, 7));
        helper.assertTrue(com.iafexpansion.dread.DreadLands.isInsideMausoleum(level, floor), "mock mausoleum not recognised");
        helper.assertTrue(com.iafexpansion.dread.DreadLands.openPortal(level, floor, net.minecraft.core.Direction.UP), "portal did not open");
        helper.assertTrue(level.getBlockState(floor.above()).is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_PORTAL.get()), "no portal block");

        net.minecraft.server.level.ServerPlayer player = net.minecraftforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "DreadTester"));
        // Walk into the portal from three blocks away, as a player would: that has to be enough to travel.
        player.setPos(floor.getX() + 3.5, floor.getY() + 1, floor.getZ() + 0.5);
        helper.assertFalse(com.iafexpansion.dread.DreadLands.touchesPortal(player), "the portal takes players who are not touching it");
        player.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(-3.0, 0.0, 0.0));
        IafExpansion.LOGGER.info("[gametest] walked toward the portal at x {}, stopped at x {}", floor.getX() + 0.5, player.getX());
        helper.assertTrue(com.iafexpansion.dread.DreadLands.touchesPortal(player), "walking into the portal does not count as entering it (stopped at x " + player.getX() + ")");
        // (The final cross-dimension teleport is vanilla code and needs a real network connection, so the test checks everything up to it.)
        BlockPos arrival = com.iafexpansion.dread.DreadLands.prepareArrival(player);
        var data = com.iafexpansion.dread.DreadData.get(level.getServer());
        helper.assertTrue(data.isRimeholdBuilt(), "Rimehold was not built");
        ServerLevel dread = level.getServer().getLevel(com.iafexpansion.dread.DreadLands.KEY);
        helper.assertTrue(dread.getBlockState(arrival).getCollisionShape(dread, arrival).isEmpty()
            && !dread.getBlockState(arrival.below()).getCollisionShape(dread, arrival.below()).isEmpty(), "arrival spot is not standable");
        boolean shrinePortal = false;
        for (BlockPos p : BlockPos.betweenClosed(arrival.offset(-3, -2, -4), arrival.offset(3, 3, 2))) {
            if (dread.getBlockState(p).is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_PORTAL.get())) {
                shrinePortal = true;
            }
        }
        helper.assertTrue(shrinePortal, "no return portal at the arrival shrine");

        // Rimehold: walls of Dread bricks and a throne.
        BlockPos c = data.rimeholdCenter();
        int bricks = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-31, 0, -31), c.offset(31, 12, 31))) {
            if (com.github.alexthe666.iceandfire.entity.util.DragonUtils.isDreadBlock(dread.getBlockState(p))) {
                bricks++;
            }
        }
        IafExpansion.LOGGER.info("[gametest] Rimehold at {} with {} dread blocks", c.toShortString(), bricks);
        helper.assertTrue(bricks > 5000, "Rimehold looks incomplete: " + bricks + " dread blocks");

        // The boss: Black Frost with the Queen riding.
        data.summonBoss(dread, null);
        var frosts = dread.getEntitiesOfClass(BlackFrostDragon.class, new AABB(c).inflate(40));
        helper.assertTrue(frosts.size() == 1, "expected Black Frost at Rimehold, found " + frosts.size());
        helper.assertTrue(frosts.get(0).getPassengers().stream().anyMatch(p -> p instanceof EntityDreadQueen), "the Queen is not riding");
        frosts.forEach(f -> {
            f.getPassengers().forEach(net.minecraft.world.entity.Entity::discard);
            f.discard();
        });

        // Back home: beside the Mausoleum portal, not inside it.
        var home = com.iafexpansion.dread.DreadLands.returnDestination(player);
        helper.assertTrue(home.level() == level, "would not return to the original dimension");
        helper.assertTrue(home.pos().closerThan(floor, 6), "would return too far from the portal: " + home.pos().toShortString());
        helper.assertFalse(level.getBlockState(home.pos()).is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_PORTAL.get()), "would return inside the portal");
        player.setPos(home.pos().getX() + 0.5, home.pos().getY(), home.pos().getZ() + 0.5);
        helper.assertFalse(com.iafexpansion.dread.DreadLands.touchesPortal(player), "would return touching the portal and be sent straight back");
        // The arrival spot must not touch the return portal either.
        player.setPos(arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5);
        AABB arrived = player.getBoundingBox().inflate(0.1, 0.0, 0.1);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(arrived.minX, arrived.minY, arrived.minZ), BlockPos.containing(arrived.maxX, arrived.maxY, arrived.maxZ))) {
            helper.assertFalse(dread.getBlockState(p).is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.DREAD_PORTAL.get()), "would arrive touching the return portal");
        }

        helper.succeed();
    }

    /** Dread Ruins place, and only Dread mobs are offered as spawns in the Dread Lands. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void dreadRuinsAndSpawns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.assertTrue(com.iafexpansion.world.DreadRuinFeature.placeRuin(level, pos, level.getRandom()), "ruin template not found");
        int dread = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-12, -2, -12), pos.offset(12, 18, 12))) {
            if (com.github.alexthe666.iceandfire.entity.util.DragonUtils.isDreadBlock(level.getBlockState(p))) {
                dread++;
            }
        }
        helper.assertTrue(dread > 10, "ruin placed only " + dread + " dread blocks");

        ServerLevel dreadLands = level.getServer().getLevel(com.iafexpansion.dread.DreadLands.KEY);
        var monsters = new net.minecraftforge.event.level.LevelEvent.PotentialSpawns(dreadLands, net.minecraft.world.entity.MobCategory.MONSTER, BlockPos.ZERO,
            net.minecraft.util.random.WeightedRandomList.create(new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(EntityType.ZOMBIE, 100, 1, 4)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(monsters);
        helper.assertTrue(monsters.getSpawnerDataList().stream().noneMatch(d -> d.type == EntityType.ZOMBIE), "zombies still spawn in the Dread Lands");
        helper.assertTrue(monsters.getSpawnerDataList().stream().anyMatch(d -> d.type == com.github.alexthe666.iceandfire.entity.IafEntityRegistry.DREAD_THRALL.get()),
            "Dread Thralls do not spawn");
        var animals = new net.minecraftforge.event.level.LevelEvent.PotentialSpawns(dreadLands, net.minecraft.world.entity.MobCategory.CREATURE, BlockPos.ZERO,
            net.minecraft.util.random.WeightedRandomList.create(new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(EntityType.COW, 10, 1, 4)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(animals);
        helper.assertTrue(animals.getSpawnerDataList().isEmpty(), "animals still spawn in the Dread Lands");
        helper.succeed();
    }

    /** The Aerie generates floating islands (with open sky between them) in its own and Biomes O' Plenty biomes. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aerieGenerates(GameTestHelper helper) {
        ServerLevel aerie = helper.getLevel().getServer().getLevel(com.iafexpansion.aerie.Aerie.KEY);
        helper.assertTrue(aerie != null, "the Aerie dimension is not loaded");
        java.util.Set<String> allowed = java.util.Set.of("iafexpansion:starfall_meadow", "iafexpansion:storm_reach", "minecraft:cherry_grove",
            "biomesoplenty:snowblossom_grove", "biomesoplenty:auroral_garden", "biomesoplenty:highland", "biomesoplenty:mystic_grove",
            "biomesoplenty:lavender_field", "biomesoplenty:jade_cliffs");
        java.util.Set<String> seen = new java.util.TreeSet<>();
        java.util.Map<String, Integer> tops = new java.util.TreeMap<>();
        int islands = 0, voids = 0, floating = 0;
        for (int i = 0; i < 48; i++) {
            int x = 4000 + (i % 8) * 450, z = 2500 + (i / 8) * 520;
            aerie.getChunk(x >> 4, z >> 4);
            int y = aerie.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
            BlockPos top = new BlockPos(x, y, z);
            String biome = aerie.getBiome(top).unwrapKey().map(k -> k.location().toString()).orElse("?");
            helper.assertTrue(allowed.contains(biome), "unexpected biome in the Aerie: " + biome);
            seen.add(biome);
            if (y <= aerie.getMinBuildHeight() + 1) {
                voids++;
                continue;
            }
            islands++;
            tops.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(aerie.getBlockState(top.below()).getBlock()).toString(), 1, Integer::sum);
            if (aerie.getBlockState(new BlockPos(x, aerie.getMinBuildHeight() + 2, z)).isAir()) {
                floating++;
            }
        }
        IafExpansion.LOGGER.info("[gametest] aerie: {} islands, {} open sky, {} floating; biomes {} tops {}", islands, voids, floating, seen, tops);
        helper.assertTrue(islands >= 4, "too few islands: " + islands);
        helper.assertTrue(voids >= 4, "no open sky between islands: " + voids);
        helper.assertTrue(floating == islands, "some islands reach the bottom of the world");
        helper.assertTrue(seen.size() >= 3, "too few biomes: " + seen);
        helper.succeed();
    }

    /** The Stormcrown builds at the centre of the Aerie, arrivals land on solid ground, and the Storm Sovereign can be summoned there. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aerieStormcrownAndSovereign(GameTestHelper helper) {
        ServerLevel aerie = helper.getLevel().getServer().getLevel(com.iafexpansion.aerie.Aerie.KEY);
        var data = com.iafexpansion.aerie.AerieData.get(aerie.getServer());
        data.ensureStormcrown(aerie);
        helper.assertTrue(data.isBuilt(), "the Stormcrown was not built");
        BlockPos c = data.stormcrownCenter();
        int calcite = 0, rods = 0, chests = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-18, -8, -18), c.offset(18, 16, 18))) {
            BlockState state = aerie.getBlockState(p);
            if (state.is(Blocks.CALCITE)) calcite++;
            if (state.is(Blocks.LIGHTNING_ROD)) rods++;
            if (state.is(Blocks.CHEST)) chests++;
        }
        IafExpansion.LOGGER.info("[gametest] Stormcrown at {}: {} calcite, {} lightning rods, {} chests", c.toShortString(), calcite, rods, chests);
        helper.assertTrue(calcite > 400 && rods >= 8 && chests >= 2, "the Stormcrown looks incomplete");

        BlockPos landing = com.iafexpansion.aerie.Aerie.islandNear(aerie, 6000, -3000);
        helper.assertTrue(!aerie.getBlockState(landing.below()).getCollisionShape(aerie, landing.below()).isEmpty(), "arrival spot has no floor: " + landing.toShortString());

        data.summonBoss(aerie, null);
        var bosses = aerie.getEntitiesOfClass(com.iafexpansion.entity.StormSovereignDragon.class, new AABB(c).inflate(40));
        helper.assertTrue(bosses.size() == 1, "expected one Storm Sovereign, found " + bosses.size());
        var boss = bosses.get(0);
        helper.assertTrue(boss.getMaxHealth() >= 600 && !boss.isTame() && ((IElementDragon) boss).getElement() == DragonElement.TEMPEST, "the Storm Sovereign is not set up as a boss");
        bosses.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** A tamed dragon carried into the Aerie keeps its owner, element and taming. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aerieCarriesDragon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevel aerie = level.getServer().getLevel(com.iafexpansion.aerie.Aerie.KEY);
        EntityDragonBase dragon = (EntityDragonBase) ModEntities.dragon(DragonElement.STARFALL).create(level);
        java.util.UUID owner = java.util.UUID.randomUUID();
        dragon.setAgingDisabled(false);
        dragon.setAgeInDays(60);
        dragon.setTame(true);
        dragon.setOwnerUUID(owner);
        dragon.setCustomName(net.minecraft.network.chat.Component.literal("Comet Rider"));
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        dragon.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(dragon);
        BlockPos land = com.iafexpansion.aerie.Aerie.islandNear(aerie, 5200, 5200);
        net.minecraft.world.entity.Entity moved = dragon.changeDimension(aerie, new com.iafexpansion.aerie.Aerie.Destination(Vec3.atBottomCenterOf(land).add(0, 1, 0)));
        helper.assertTrue(moved instanceof EntityDragonBase, "the dragon did not arrive");
        EntityDragonBase arrived = (EntityDragonBase) moved;
        helper.assertTrue(arrived.level() == aerie, "the dragon is not in the Aerie");
        helper.assertTrue(arrived.isTame() && owner.equals(arrived.getOwnerUUID()), "the dragon lost its owner");
        helper.assertTrue(arrived instanceof IElementDragon ie && ie.getElement() == DragonElement.STARFALL, "the dragon lost its element");
        helper.assertTrue(arrived.getAgeInDays() == 60 && "Comet Rider".equals(arrived.getName().getString()), "the dragon lost its age or name");
        helper.assertTrue(dragon.isRemoved(), "the original dragon was left behind");
        arrived.discard();
        helper.succeed();
    }

    /** Sky Spires build with a loot chest, and Starfall roosts use their starry palette. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void skySpireAndStarfallRoost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(6, 2, 6));
        com.iafexpansion.world.SkySpireFeature.build(level, base, level.getRandom());
        int quartz = 0;
        BlockPos chest = null;
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-5, 0, -5), base.offset(5, 32, 5))) {
            BlockState state = level.getBlockState(p);
            if (state.is(Blocks.QUARTZ_BRICKS) || state.is(Blocks.SMOOTH_QUARTZ)) quartz++;
            if (state.is(Blocks.CHEST)) chest = p.immutable();
        }
        helper.assertTrue(quartz > 150, "the spire is too small: " + quartz);
        helper.assertTrue(chest != null, "no chest on the spire");
        net.minecraft.nbt.CompoundTag tag = level.getBlockEntity(chest).saveWithoutMetadata();
        helper.assertTrue("iafexpansion:chests/sky_spire".equals(tag.getString("LootTable")), "the spire chest has no loot table");
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-5, 0, -5), base.offset(5, 32, 5))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }

        LootTable spire = level.getServer().getLootData().getLootTable(new ResourceLocation(IafExpansion.MODID, "chests/sky_spire"));
        LootTable sovereign = level.getServer().getLootData().getLootTable(new ResourceLocation(IafExpansion.MODID, "entities/dragon/storm_sovereign"));
        helper.assertTrue(spire != LootTable.EMPTY && sovereign != LootTable.EMPTY, "Aerie loot tables are missing");

        BlockPos origin = helper.absolutePos(new BlockPos(8, 1, 8));
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-14, -1, -14), origin.offset(14, -1, 14))) {
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        ElementRoostFeature roost = (ElementRoostFeature) ModFeatures.ROOSTS.get(DragonElement.STARFALL).get();
        helper.assertTrue(roost.generate(level, origin.below(), level.getRandom()), "Starfall roost did not generate");
        int starry = 0;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-20, -6, -20), origin.offset(20, 8, 20))) {
            BlockState state = level.getBlockState(p);
            if (state.is(Blocks.CALCITE) || state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.SMOOTH_BASALT)) starry++;
        }
        var dragons = level.getEntitiesOfClass(EntityDragonBase.class, new AABB(origin).inflate(24));
        helper.assertTrue(starry > 100, "the Starfall roost has too little calcite and amethyst: " + starry);
        helper.assertTrue(dragons.stream().anyMatch(d -> d instanceof IElementDragon ie && ie.getElement() == DragonElement.STARFALL), "no Starfall dragon at its roost");
        dragons.forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** Twinfang roosts are split: volcanic on one half, frozen on the other; its eggs need fire and ice together. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void twinfangRoostAndEgg(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(8, 1, 8));
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-16, -1, -16), origin.offset(16, -1, 16))) {
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        ElementRoostFeature roost = (ElementRoostFeature) ModFeatures.ROOSTS.get(DragonElement.TWINFANG).get();
        helper.assertTrue(roost.generate(level, origin.below(), level.getRandom()), "Twinfang roost did not generate");
        int hotWest = 0, coldWest = 0, hotEast = 0, coldEast = 0, gold = 0, silver = 0;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-22, -6, -22), origin.offset(22, 8, 22))) {
            BlockState state = level.getBlockState(p);
            boolean hot = state.is(Blocks.NETHERRACK) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.BLACKSTONE);
            boolean cold = state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
            if (p.getX() < origin.getX()) { if (hot) hotWest++; if (cold) coldWest++; } else { if (hot) hotEast++; if (cold) coldEast++; }
            if (state.is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.GOLD_PILE.get())) gold++;
            if (state.is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.SILVER_PILE.get())) silver++;
        }
        IafExpansion.LOGGER.info("[gametest] twinfang roost: west hot {} cold {}, east hot {} cold {}, gold {} silver {}", hotWest, coldWest, hotEast, coldEast, gold, silver);
        helper.assertTrue(hotWest > 100 && coldEast > 100, "the roost is not volcanic on one side and frozen on the other");
        helper.assertTrue(coldWest == 0 && hotEast == 0, "the two halves are mixed");
        var dragons = level.getEntitiesOfClass(EntityDragonBase.class, new AABB(origin).inflate(24));
        helper.assertTrue(dragons.stream().anyMatch(d -> d instanceof IElementDragon ie && ie.getElement() == DragonElement.TWINFANG), "no Twinfang at its roost");
        dragons.forEach(net.minecraft.world.entity.Entity::discard);

        BlockPos nest = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.assertFalse(ElementEgg.twinNest(level, nest), "egg would hatch without fire and ice");
        level.setBlock(nest.offset(1, -1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        helper.assertFalse(ElementEgg.twinNest(level, nest), "egg would hatch with fire alone");
        level.setBlock(nest.offset(-1, -1, 0), Blocks.PACKED_ICE.defaultBlockState(), 2);
        helper.assertTrue(ElementEgg.twinNest(level, nest), "egg would not hatch with fire and ice");
        helper.succeed();
    }

    /** A tamed Aurum (roost dragons spawn with aging off) ages again after loading, and Dragon Meal grows it. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void tamedAurumGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityDragonBase aurum = (EntityDragonBase) ModEntities.dragon(DragonElement.AURUM).create(level);
        aurum.setAgeInDays(45);
        aurum.setAgingDisabled(true);
        aurum.setTame(true);
        aurum.setOwnerUUID(java.util.UUID.randomUUID());
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        aurum.saveWithoutId(tag);
        tag.remove("IafxAgingRestored"); // as saved by an older version
        EntityDragonBase loaded = (EntityDragonBase) ModEntities.dragon(DragonElement.AURUM).create(level);
        loaded.load(tag);
        helper.assertFalse(loaded.isAgingDisabled(), "a tamed Aurum still cannot age after loading");
        int before = loaded.getAgeInDays();
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        loaded.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(loaded);
        // Dragon Meal calls growDragon(1) for the owner (a test's fake player never counts as the owner).
        for (int i = 0; i < 4; i++) {
            loaded.growDragon(1);
        }
        helper.assertTrue(loaded.getAgeInDays() > before, "Dragon Meal did not grow the Aurum (" + before + " -> " + loaded.getAgeInDays() + ")");
        // Sickly Dragon Meal (aging frozen on purpose) must stay frozen across a reload.
        loaded.setAgingDisabled(true);
        net.minecraft.nbt.CompoundTag again = new net.minecraft.nbt.CompoundTag();
        loaded.saveWithoutId(again);
        EntityDragonBase reloaded = (EntityDragonBase) ModEntities.dragon(DragonElement.AURUM).create(level);
        reloaded.load(again);
        helper.assertTrue(reloaded.isAgingDisabled(), "a deliberately frozen Aurum started aging again");
        loaded.discard();
        helper.succeed();
    }

    /** Every tameable dragon, made the way an egg hatches it, ages over time and grows from Dragon Meal. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void allDragonsAge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        java.util.Map<DragonElement, EntityDragonBase> babies = new java.util.EnumMap<>(DragonElement.class);
        java.util.Map<DragonElement, Integer> startTicks = new java.util.EnumMap<>(DragonElement.class);
        int i = 0;
        for (DragonElement e : DragonElement.values()) {
            if (!e.hatchable) continue;
            EntityDragonBase d = (EntityDragonBase) ModEntities.dragon(e).create(level);
            BlockPos at = helper.absolutePos(new BlockPos(1 + (i % 4) * 3, 2, 1 + (i / 4) * 3));
            d.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            d.setTame(true);
            d.setOwnerUUID(java.util.UUID.randomUUID());
            d.setHunger(50);
            level.addFreshEntity(d);
            helper.assertFalse(d.isAgingDisabled(), e.id() + " cannot age");
            int before = d.getAgeInDays();
            d.growDragon(3);
            helper.assertTrue(d.getAgeInDays() == before + 3, e.id() + " did not grow from Dragon Meal");
            startTicks.put(e, d.getAgeInTicks());
            babies.put(e, d);
            i++;
        }
        helper.runAfterDelay(100, () -> {
            StringBuilder stuck = new StringBuilder();
            for (var en : babies.entrySet()) {
                int grew = en.getValue().getAgeInTicks() - startTicks.get(en.getKey());
                if (grew < 50) stuck.append(en.getKey().id()).append('(').append(grew).append(") ");
                en.getValue().discard();
            }
            IafExpansion.LOGGER.info("[gametest] dragons aging over 100 ticks; stuck: [{}]", stuck);
            helper.assertTrue(stuck.length() == 0, "these dragons do not age over time: " + stuck);
            helper.succeed();
        });
    }

    /** A roost generates with converted terrain and a resident dragon of the right element. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void roostGenerates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(8, 1, 8));
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-14, -1, -14), origin.offset(14, -1, 14))) {
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        ElementRoostFeature roost = (ElementRoostFeature) ModFeatures.ROOSTS.get(DragonElement.BLOSSOM).get();
        helper.assertTrue(roost.generate(level, origin.below(), level.getRandom()), "roost did not generate");
        List<EntityDragonBase> dragons = level.getEntitiesOfClass(EntityDragonBase.class, new AABB(origin).inflate(20),
            d -> d.getType() == ModEntities.dragon(DragonElement.BLOSSOM));
        if (dragons.size() != 1) {
            StringBuilder debug = new StringBuilder();
            for (EntityDragonBase d : level.getEntitiesOfClass(EntityDragonBase.class, new AABB(origin).inflate(200))) {
                debug.append(' ').append(d.getType().toShortString()).append('@').append(d.blockPosition().toShortString()).append(d.isRemoved() ? "(removed)" : "");
            }
            helper.fail("expected one Blossom dragon near " + origin.toShortString() + ", found " + dragons.size() + "; all dragons:" + debug);
        }
        int moss = 0, petals = 0, piles = 0;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-20, -4, -20), origin.offset(20, 6, 20))) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.MOSS_BLOCK)) moss++;
            if (s.is(Blocks.PINK_PETALS) || s.is(Blocks.PINK_TULIP) || s.is(Blocks.ALLIUM) || s.is(Blocks.FLOWERING_AZALEA)) petals++;
            if (s.getBlock() instanceof com.github.alexthe666.iceandfire.block.BlockGoldPile) piles++;
        }
        EntityDragonBase resident = dragons.get(0);
        BlockState under = level.getBlockState(resident.blockPosition().below());
        IafExpansion.LOGGER.info("[gametest] blossom roost: moss={} flowers={} treasure={} dragonAt={} standingOn={}", moss, petals, piles,
            resident.blockPosition().toShortString(), under);
        helper.assertTrue(moss > 100, "roost terrain not converted (moss: " + moss + ")");
        helper.assertTrue(petals > 5, "no flowers or petals on the roost (" + petals + ")");
        helper.assertTrue(!under.isAir(), "the dragon is floating above the roost");
        dragons.forEach(EntityDragonBase::discard);
        helper.succeed();
    }

    /**
     * Every egg-laying element has a den: a sealed cave with a sleeping adult (stage 4 or 5) dragon on its floor,
     * treasure in the element's metal and one of Ice and Fire's dragon cave chests.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void densHoldAdultDragons(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(8, 18, 8));
        AABB area = new AABB(center).inflate(24, 16, 24);
        StringBuilder report = new StringBuilder();
        for (DragonElement e : DragonElement.values()) {
            if (!e.hatchable) {
                continue;
            }
            boolean male = e.ordinal() % 2 == 0;
            com.iafexpansion.world.ElementDenFeature den = (com.iafexpansion.world.ElementDenFeature) ModFeatures.DENS.get(e).get();
            EntityDragonBase dragon = den.generate(level, center, level.getRandom(), male);
            helper.assertTrue(dragon != null && !dragon.isRemoved(), "no dragon in the " + e.id() + " den");
            helper.assertTrue(dragon instanceof IElementDragon ie && ie.getElement() == e, "wrong dragon in the " + e.id() + " den");
            helper.assertTrue(dragon.getDragonStage() >= 4 && dragon.getDragonStage() <= 5,
                e.id() + " den dragon is stage " + dragon.getDragonStage() + " (age " + dragon.getAgeInDays() + "), expected an adult");
            helper.assertTrue(dragon.isMale() == male, e.id() + " den dragon has the wrong gender");
            helper.assertTrue(!dragon.isTame() && dragon.isAgingDisabled() && dragon.hasHomePosition, e.id() + " den dragon is not a wild resident");
            BlockState under = level.getBlockState(dragon.blockPosition().below());
            helper.assertTrue(under.isSolidRender(level, dragon.blockPosition().below()), e.id() + " den dragon is not on the floor (" + under + ")");

            int piles = 0, gold = 0, silver = 0, openAbove = 0;
            String chestTable = null;
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof com.github.alexthe666.iceandfire.block.BlockGoldPile) {
                    piles++;
                    if (s.is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.GOLD_PILE.get()) && p.getX() < center.getX()) gold++;
                    if (s.is(com.github.alexthe666.iceandfire.block.IafBlockRegistry.SILVER_PILE.get()) && p.getX() >= center.getX()) silver++;
                }
                if (s.is(Blocks.CHEST) && chestTable == null) {
                    chestTable = level.getBlockEntity(p).saveWithoutMetadata().getString("LootTable");
                }
            }
            // The cave is sealed: straight up from the dragon, the hollow ends at a wall.
            BlockPos up = dragon.blockPosition();
            while (level.getBlockState(up).isAir() && openAbove < 40) {
                up = up.above();
                openAbove++;
            }
            report.append(e.id()).append(": stage ").append(dragon.getDragonStage()).append(", piles ").append(piles)
                .append(", height ").append(openAbove).append("; ");
            helper.assertTrue(piles > 0, "no treasure in the " + e.id() + " den");
            String expected = com.iafexpansion.world.ElementDenFeature.caveLoot(e, male).toString();
            helper.assertTrue(expected.equals(chestTable), e.id() + " den chest has loot table " + chestTable + ", expected " + expected);
            helper.assertTrue(openAbove >= 3 && openAbove < 40,e.id() + " den has " + openAbove + " blocks of headroom");
            if (e == DragonElement.TWINFANG) {
                helper.assertTrue(gold > 0 && silver > 0, "the Twinfang den is not split into gold and silver halves (" + gold + "/" + silver + ")");
            }

            // Clear it for the next element.
            dragon.discard();
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
                if (!level.getBlockState(p).isAir()) {
                    if (level.getBlockEntity(p) instanceof net.minecraft.world.Container c) c.clearContent();
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
        IafExpansion.LOGGER.info("[gametest] dens: {}", report);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** Harvesting an adult (stage 4+) female's body drops one of her element's eggs; a stage 3 roost dragon's does not. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void adultFemaleDropsEgg(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        for (DragonElement e : new DragonElement[]{DragonElement.BLOSSOM, DragonElement.TIDE, DragonElement.ECHO}) {
            java.util.Set<net.minecraft.world.item.Item> eggs = new java.util.HashSet<>();
            ModItems.EGGS.get(e).forEach(r -> eggs.add(r.get()));
            for (int age : new int[]{com.iafexpansion.world.ElementDenFeature.MIN_AGE + 5, 55}) {
                EntityDragonBase dragon = ModEntities.dragon(e).create(level);
                BlockPos at = helper.absolutePos(new BlockPos(8, 2, 8));
                dragon.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                dragon.setGender(false);
                dragon.growDragon(age);
                level.addFreshEntity(dragon);
                dragon.setModelDead(true);
                for (int i = 0; i < 40 && !dragon.isRemoved(); i++) {
                    dragon.interactAt(player, Vec3.ZERO, net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(16));
                boolean egg = drops.stream().anyMatch(d -> eggs.contains(d.getItem().getItem()));
                if (age >= com.iafexpansion.world.ElementDenFeature.MIN_AGE) {
                    helper.assertTrue(egg, "an adult female " + e.id() + " (stage " + dragon.getDragonStage() + ") dropped no egg when harvested");
                } else {
                    helper.assertFalse(egg, "a stage " + dragon.getDragonStage() + " " + e.id() + " dropped an egg");
                }
                drops.forEach(net.minecraft.world.entity.Entity::discard);
                dragon.discard();
            }
        }
        helper.succeed();
    }

    /** /dragons tracks tamed Ice and Fire and expansion dragons, with coordinates, and forgets removed ones. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void dragonListTracksTamedDragons(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        java.util.UUID owner = java.util.UUID.randomUUID();
        EntityDragonBase fire = IafEntityRegistry.FIRE_DRAGON.get().create(level);
        EntityDragonBase blossom = ModEntities.dragon(DragonElement.BLOSSOM).create(level);
        EntityDragonBase wild = ModEntities.dragon(DragonElement.DUNE).create(level);
        int x = 2;
        for (EntityDragonBase d : new EntityDragonBase[]{fire, blossom, wild}) {
            BlockPos p = helper.absolutePos(new BlockPos(x, 2, 8));
            x += 5;
            d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            d.growDragon(30);
            if (d != wild) {
                d.setTame(true);
                d.setOwnerUUID(owner);
            }
            level.addFreshEntity(d);
        }
        blossom.setCustomName(net.minecraft.network.chat.Component.literal("Petal"));
        var tracker = com.iafexpansion.tracker.DragonTracker.get(level.getServer());
        tracker.update(blossom);
        var mine = tracker.ownedBy(owner);
        helper.assertTrue(mine.size() == 2, "expected 2 tracked dragons, got " + mine.size());
        helper.assertTrue(mine.stream().anyMatch(e -> e.type().equals("iceandfire:fire_dragon")), "Ice and Fire dragon not tracked");
        helper.assertTrue(mine.stream().anyMatch(e -> e.name().equals("Petal") && e.pos().equals(blossom.blockPosition())), "Blossom dragon not tracked with its name and position");
        helper.assertTrue(tracker.all().stream().noneMatch(e -> e.id().equals(wild.getUUID())), "a wild dragon was tracked");
        // The command runs and prints lines.
        int printed = level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput(), "dragons all");
        IafExpansion.LOGGER.info("[gametest] /dragons all line: {}", com.iafexpansion.tracker.DragonListCommand.line(
            level.getServer().createCommandSourceStack(), 1, mine.get(0), true).getString());
        blossom.discard();
        fire.discard();
        wild.discard();
        helper.assertTrue(tracker.ownedBy(owner).isEmpty(), "removed dragons are still listed");
        helper.succeed();
    }

    /** A tamed dragon that exists only in the saved world files (not loaded, never tracked) is found by the world scan. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void worldScanFindsUnloadedDragons(GameTestHelper helper) throws Exception {
        ServerLevel level = helper.getLevel();
        var server = level.getServer();
        java.util.UUID owner = java.util.UUID.randomUUID();
        EntityDragonBase dragon = IafEntityRegistry.ICE_DRAGON.get().create(level);
        BlockPos p = helper.absolutePos(new BlockPos(8, 2, 8));
        dragon.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        dragon.growDragon(50);
        dragon.setTame(true);
        dragon.setOwnerUUID(owner);
        dragon.setCustomName(net.minecraft.network.chat.Component.literal("Frostbite"));
        level.addFreshEntity(dragon);
        java.util.UUID id = dragon.getUUID();
        BlockPos savedPos = dragon.blockPosition();

        // Write it to disk, then make it vanish from memory and from the list, as if its chunk were unloaded and it was never seen.
        server.saveAllChunks(true, true, true);
        var tracker = com.iafexpansion.tracker.DragonTracker.get(server);
        java.util.List<ServerLevel> levels = new java.util.ArrayList<>();
        server.getAllLevels().forEach(levels::add);
        var found = com.iafexpansion.tracker.DragonWorldScanner.readTamedDragons(
            server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT), levels);
        dragon.discard();
        tracker.forget(id);
        helper.assertTrue(tracker.ownedBy(owner).isEmpty(), "dragon still listed before the scan");
        helper.assertTrue(found.stream().anyMatch(f -> f.tag().hasUUID("UUID") && f.tag().getUUID("UUID").equals(id)), "scan did not find the saved dragon on disk");

        com.iafexpansion.tracker.DragonWorldScanner.merge(server, found);
        var mine = tracker.ownedBy(owner);
        helper.assertTrue(mine.size() == 1, "expected the unloaded dragon in the list, got " + mine.size());
        var entry = mine.get(0);
        helper.assertTrue(entry.type().equals("iceandfire:ice_dragon") && entry.name().equals("Frostbite"), "wrong data: " + entry);
        helper.assertTrue(entry.pos().equals(savedPos) && entry.dimension().equals("minecraft:overworld"), "wrong position: " + entry.pos() + " vs " + savedPos);
        IafExpansion.LOGGER.info("[gametest] unloaded dragon line: {}",
            com.iafexpansion.tracker.DragonListCommand.line(server.createCommandSourceStack(), 1, entry, true).getString());
        tracker.forget(id);
        helper.succeed();
    }

    /** Loot tables and recipes from the data pack loaded. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void dataLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (DragonElement e : DragonElement.values()) {
            for (String g : new String[]{"male", "female", "skeleton"}) {
                ResourceLocation id = new ResourceLocation(IafExpansion.MODID, "entities/dragon/" + e.entityId() + "_" + g);
                helper.assertTrue(server.getLootData().getLootTable(id) != LootTable.EMPTY, "missing loot table " + id);
            }
        }
        var access = helper.getLevel().registryAccess();
        var placed = access.registryOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE);
        var modifiers = access.registryOrThrow(net.minecraftforge.registries.ForgeRegistries.Keys.BIOME_MODIFIERS);
        for (DragonElement e : DragonElement.values()) {
            if (e == DragonElement.BLACK_FROST) {
                continue;
            }
            ResourceLocation id = new ResourceLocation(IafExpansion.MODID, e.id() + "_roost");
            var feature = placed.get(id);
            helper.assertTrue(feature != null, "missing placed feature " + id);
            helper.assertTrue(feature.feature().value().feature() == ModFeatures.ROOSTS.get(e).get(), "placed feature " + id + " points at the wrong feature");
            helper.assertTrue(modifiers.containsKey(id), "missing biome modifier " + id);
            if (e.hatchable) {
                ResourceLocation den = new ResourceLocation(IafExpansion.MODID, e.id() + "_den");
                var denFeature = placed.get(den);
                helper.assertTrue(denFeature != null, "missing placed feature " + den);
                helper.assertTrue(denFeature.feature().value().feature() == ModFeatures.DENS.get(e).get(), "placed feature " + den + " points at the wrong feature");
                helper.assertTrue(modifiers.containsKey(den), "missing biome modifier " + den);
                for (boolean male : new boolean[]{true, false}) {
                    ResourceLocation chest = com.iafexpansion.world.ElementDenFeature.caveLoot(e, male);
                    helper.assertTrue(server.getLootData().getLootTable(chest) != LootTable.EMPTY, "missing den chest loot table " + chest);
                }
            }
        }
        long recipes = server.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals(IafExpansion.MODID)).count();
        helper.assertTrue(recipes >= 100, "only " + recipes + " recipes loaded");
        IafExpansion.LOGGER.info("[gametest] {} items registered, {} recipes loaded", ModItems.ORDERED.size(), recipes);
        helper.succeed();
    }
}
