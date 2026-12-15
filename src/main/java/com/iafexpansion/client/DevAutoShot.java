package com.iafexpansion.client;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.dread.DreadData;
import com.iafexpansion.dread.DreadLands;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.registry.ModEntities;
import com.iafexpansion.registry.ModFeatures;
import com.iafexpansion.world.ElementRoostFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Development aid, inert unless the JVM is started with -Diafexpansion.autoshot=true: creates a test world, visits the
 * expansion's places, saves screenshots to the screenshots folder and quits. Used to check how things look.
 */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID, value = Dist.CLIENT)
public final class DevAutoShot {
    /** "true" for the places tour, "showcase" for a portrait of every dragon. */
    private static final String MODE = System.getProperty("iafexpansion.autoshot", "false");
    private static final boolean ENABLED = !MODE.equals("false") && !MODE.isEmpty();
    private static boolean started;
    private static int step;
    private static int wait;

    private record Shot(String name, Runnable setup, int ticks) {
    }

    private static final List<Shot> SHOTS = new ArrayList<>();

    private DevAutoShot() {
    }

    @SubscribeEvent
    public static void onTitle(ScreenEvent.Init.Post event) {
        if (!ENABLED || started || !(event.getScreen() instanceof TitleScreen)) {
            return;
        }
        started = true;
        Minecraft mc = Minecraft.getInstance();
        LevelSettings settings = new LevelSettings("autoshot", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("autoshot", settings, new WorldOptions(424242L, false, false),
            access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions());
    }

    private static void onServer(java.util.function.Consumer<MinecraftServer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> action.accept(server));
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    // ---------------------------------------------------------------------------------------------- dragon showcase
    private static final BlockPos STUDIO = new BlockPos(0, 150, 0);
    private static final java.util.List<net.minecraft.world.entity.Entity> ON_STAGE = new ArrayList<>();

    private static void clearStage() {
        ON_STAGE.forEach(e -> {
            e.getPassengers().forEach(net.minecraft.world.entity.Entity::discard);
            e.discard();
        });
        ON_STAGE.clear();
    }

    /** A grassy platform in the open sky: nothing behind the dragons but sky and the world far below. */
    private static void buildStudio(ServerLevel level) {
        for (int x = -26; x <= 26; x++) {
            for (int z = -26; z <= 26; z++) {
                if (x * x + z * z > 26 * 26) continue;
                BlockPos p = STUDIO.offset(x, 0, z);
                level.setBlock(p.below(2), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(p.below(), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(p, net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
        }
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.setWeatherParameters(1000000, 0, false, false);
    }

    private static net.minecraft.world.entity.Entity pose(ServerLevel level, DragonElement e, double x, double z, float yaw, int age) {
        var dragon = ModEntities.dragon(e).create(level);
        dragon.moveTo(x, STUDIO.getY() + 1, z, yaw, 0);
        dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(STUDIO), MobSpawnType.COMMAND, null, null);
        if (age > dragon.getAgeInDays()) {
            dragon.growDragon(age - dragon.getAgeInDays());
        }
        dragon.setVariant(0); // each element's signature color
        dragon.setNoAi(true);
        dragon.setInvulnerable(true);
        dragon.setInSittingPose(false);
        dragon.setYRot(yaw);
        dragon.setYBodyRot(yaw);
        dragon.setYHeadRot(yaw);
        level.addFreshEntity(dragon);
        ON_STAGE.add(dragon);
        return dragon;
    }

    /** Puts the camera at a distance and angle (degrees from the dragon's front) and points it at the dragon's middle. */
    /** Ice and Fire draws a dragon at renderSize / 3 times its model size (the model is about 6 blocks nose to tail). */
    private static double scale(net.minecraft.world.entity.Entity e) {
        return e instanceof com.github.alexthe666.iceandfire.entity.EntityDragonBase d ? d.getRenderSize() / 3.0 : 1.0;
    }

    private static void frame(ServerPlayer player, ServerLevel level, net.minecraft.world.entity.Entity subject, double distance, double angle, double height) {
        frame(player, level, subject, distance, angle, height, subject.getBbHeight() * 0.55);
    }

    private static void frame(ServerPlayer player, ServerLevel level, net.minecraft.world.entity.Entity subject, double distance, double angle, double height, double lookHeight) {
        double facing = Math.toRadians(subject.getYRot());
        double a = facing + Math.toRadians(angle);
        // An entity with yaw 0 faces +Z; its front is (-sin(yaw), cos(yaw)).
        double cx = subject.getX() - Math.sin(a) * distance, cz = subject.getZ() + Math.cos(a) * distance;
        double cy = subject.getY() + height;
        double tx = subject.getX(), ty = subject.getY() + lookHeight, tz = subject.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-(tx - cx), tz - cz));
        float pitch = (float) Math.toDegrees(-Math.atan2(ty - cy, Math.hypot(tx - cx, tz - cz)));
        player.teleportTo(level, cx, cy, cz, yaw, pitch);
    }

    private static void planShowcase() {
        SHOTS.add(new Shot("studio", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) level.getChunk(cx, cz);
            buildStudio(level);
            level.setDayTime(6000);
            player(s).setGameMode(GameType.SPECTATOR);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF));
            player(s).teleportTo(level, 0, STUDIO.getY() + 10, 30, 180.0F, 15.0F);
        }), 160));
        java.util.Set<String> only = MODE.startsWith("showcase:") ? java.util.Set.of(MODE.substring(9).split(",")) : null;
        for (DragonElement e : DragonElement.values()) {
            if (only != null && !only.contains(e.id())) continue;
            int age = 80;
            SHOTS.add(new Shot("dragon_" + e.id(), () -> onServer(s -> {
                ServerLevel level = s.overworld();
                clearStage();
                level.setDayTime(6000);
                var dragon = pose(level, e, 0.5, 0.5, 200.0F, age);
                double k = scale(dragon);
                IafExpansion.LOGGER.info("[autoshot] {} render scale {}", e.id(), k);
                frame(player(s), level, dragon, 3 + k * (e == DragonElement.BLACK_FROST ? 2.7 : 2.3), -40, k * 1.0, k * 0.35);
            }), 70));
            if (only != null) {
                for (int view = 0; view < 2; view++) {
                    final int v = view;
                    SHOTS.add(new Shot("head_" + e.id() + "_" + v, () -> onServer(s -> {
                        ServerLevel level = s.overworld();
                        clearStage();
                        var dragon = pose(level, e, 0.5, 0.5, 180.0F, age);
                        double k = scale(dragon);
                        // The head sits about one scale-unit in front of the body's middle (yaw 180 faces -Z).
                        double hx = dragon.getX(), hy = dragon.getY() + k * 0.5, hz = dragon.getZ() - k * 1.3;
                        double ang = Math.toRadians(v == 0 ? -40 : 60), dist = 1.5 + k * 0.95;
                        double cx = hx + Math.sin(ang) * dist, cz = hz - Math.cos(ang) * dist, cy = hy + k * 0.35;
                        float yaw = (float) Math.toDegrees(Math.atan2(-(hx - cx), hz - cz));
                        float pitch = (float) Math.toDegrees(-Math.atan2(hy - cy, Math.hypot(hx - cx, hz - cz)));
                        player(s).teleportTo(level, cx, cy, cz, yaw, pitch);
                    }), 60));
                }
            }
        }
        if (only != null) {
            SHOTS.add(new Shot("end", () -> onServer(s -> clearStage()), 5));
            return;
        }
        // Twinfang's two heads, from the front.
        SHOTS.add(new Shot("twinfang_heads", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            clearStage();
            var dragon = pose(level, DragonElement.TWINFANG, 0.5, 0.5, 180.0F, 80);
            double k = scale(dragon);
            frame(player(s), level, dragon, 2 + k * 2.4, -12, k * 0.75, k * 0.45);
        }), 70));
        // Glowing markings at night.
        SHOTS.add(new Shot("night_glow", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            clearStage();
            level.setDayTime(18000);
            DragonElement[] glowing = {DragonElement.CINDER, DragonElement.ECHO, DragonElement.STARFALL, DragonElement.BLACK_FROST, DragonElement.TWINFANG};
            // Side by side, each given room for its own size (Black Frost is always full grown).
            double x = 0, maxK = 1;
            List<net.minecraft.world.entity.Entity> row = new ArrayList<>();
            for (DragonElement g : glowing) {
                var d = pose(level, g, 0, 0.5, 180.0F, 80);
                double k = scale(d);
                maxK = Math.max(maxK, k);
                x += k * 1.1;
                d.moveTo(x, d.getY(), 0.5, 180.0F, 0);
                x += k * 1.1;
                row.add(d);
            }
            double shift = x / 2;
            row.forEach(d -> d.moveTo(d.getX() - shift, d.getY(), d.getZ(), 180.0F, 0));
            double back = x * 0.42 + 3;
            player(s).teleportTo(level, 0.5, STUDIO.getY() + 1 + maxK * 0.55, -back, 0.0F, (float) Math.toDegrees(Math.atan2(maxK * 0.35, back)));
        }), 90));
        SHOTS.add(new Shot("end", () -> onServer(s -> clearStage()), 5));
    }

    /** Camera straight above the subject, looking down, with its head toward the top of the picture. */
    private static void overhead(ServerPlayer player, ServerLevel level, net.minecraft.world.entity.Entity subject, double height) {
        player.teleportTo(level, subject.getX(), subject.getY() + height, subject.getZ(), subject.getYRot(), 89.9F);
    }

    /** Twinfang from every side: -Pautoshot=twinfang. */
    private static void planTwinfang() {
        SHOTS.add(SHOTS.size(), new Shot("studio", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) level.getChunk(cx, cz);
            buildStudio(level);
            level.setDayTime(6000);
            player(s).setGameMode(GameType.SPECTATOR);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF));
            player(s).teleportTo(level, 0, STUDIO.getY() + 10, 30, 180.0F, 15.0F);
        }), 160));
        record View(String name, boolean hover, double angle, double dist, double height, double look, boolean top) {
        }
        View[] views = {
            new View("twinfang_side", false, -90, 2.5, 0.55, 0.4, false),
            new View("twinfang_top", false, 0, 0, 3.4, 0, true),
            new View("twinfang_front", false, 0, 2.2, 0.6, 0.45, false),
            new View("twinfang_side_fire", false, 90, 2.5, 0.55, 0.4, false),
            new View("twinfang_high", false, -30, 2.0, 2.0, 0.3, false),
        };
        for (View v : views) {
            SHOTS.add(new Shot(v.name(), () -> onServer(s -> {
                ServerLevel level = s.overworld();
                clearStage();
                var dragon = (com.github.alexthe666.iceandfire.entity.EntityDragonBase) pose(level, DragonElement.TWINFANG, 0.5, 0.5, 180.0F, 80);
                double k = scale(dragon);
                if (v.hover()) {
                    dragon.setHovering(true);
                    dragon.setNoGravity(true);
                    dragon.moveTo(dragon.getX(), dragon.getY() + k * 0.8, dragon.getZ(), 180.0F, 0);
                }
                if (v.top()) {
                    overhead(player(s), level, dragon, k * v.height());
                } else {
                    frame(player(s), level, dragon, 3 + k * v.dist(), v.angle(), k * v.height(), k * v.look());
                }
            }), 80));
        }
        SHOTS.add(new Shot("end", () -> onServer(s -> clearStage()), 5));
    }

    /**
     * Crash check (-Pautoshot=crashcheck): renders everything at once for a while: every dragon at every stage and
     * color, sleeping, dead and as a skeleton, Twinfangs in armor and with riders, Black Frost with the Queen, the Storm
     * Sovereign, every egg and every item of the mod lying on the ground.
     */
    private static void planCrashCheck() {
        SHOTS.add(new Shot("crash_setup", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) level.getChunk(cx, cz);
            buildStudio(level);
            for (int x = -90; x <= 90; x++) for (int z = -90; z <= 90; z++) {
                level.setBlock(STUDIO.offset(x, 0, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
            level.setDayTime(6000);
            player(s).setGameMode(GameType.SPECTATOR);
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF));
            int row = 0;
            java.util.Random r = new java.util.Random(7);
            for (DragonElement e : DragonElement.values()) {
                for (int stage = 1; stage <= 5; stage++) {
                    for (int state = 0; state < 4; state++) {
                        var d = (com.github.alexthe666.iceandfire.entity.EntityDragonBase) ModEntities.dragon(e).create(level);
                        d.moveTo(-80 + stage * 14 + state * 3.5, STUDIO.getY() + 1, -80 + row * 12, r.nextFloat() * 360, 0);
                        d.finalizeSpawn(level, level.getCurrentDifficultyAt(STUDIO), MobSpawnType.COMMAND, null, null);
                        d.setAgeInDays(stage * 25 - 10);
                        d.setVariant(r.nextInt(4));
                        d.setGender(state % 2 == 0);
                        d.setNoAi(true);
                        d.setInvulnerable(true);
                        if (state == 1) d.setInSittingPose(true); // asleep
                        if (state == 2) { d.setModelDead(true); d.setDeathStage(0); } // fresh corpse
                        if (state == 3) { d.setModelDead(true); d.setDeathStage(d.getAgeInDays() / 5); } // skeleton
                        level.addFreshEntity(d);
                    }
                }
                row++;
            }
            // Armored and ridden Twinfangs (the second head draws the armor too).
            String[] armor = {"iron", "gold", "diamond", "silver", "copper", "dragonsteel_fire"};
            for (int i = 0; i < 6; i++) {
                var d = (com.github.alexthe666.iceandfire.entity.EntityDragonBase) ModEntities.dragon(DragonElement.TWINFANG).create(level);
                d.moveTo(-80 + i * 16, STUDIO.getY() + 1, -80 + row * 12 + 4, 180, 0);
                d.finalizeSpawn(level, level.getCurrentDifficultyAt(STUDIO), MobSpawnType.COMMAND, null, null);
                d.setAgeInDays(60 + i * 10);
                d.setNoAi(true);
                d.setInvulnerable(true);
                String[] slots = {"head", "neck", "body", "tail"};
                net.minecraft.world.entity.EquipmentSlot[] eq = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                for (int k = 0; k < 4; k++) {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("iceandfire", "dragonarmor_" + armor[i] + "_" + slots[k]));
                    if (item != null && item != net.minecraft.world.item.Items.AIR) d.setItemSlot(eq[k], new net.minecraft.world.item.ItemStack(item));
                }
                level.addFreshEntity(d);
                if (i == 0) {
                    var rider = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                    rider.moveTo(d.getX(), d.getY() + 3, d.getZ());
                    rider.setNoAi(true);
                    level.addFreshEntity(rider);
                    rider.startRiding(d, true);
                }
            }
            // Bosses.
            ServerLevel l = level;
            com.iafexpansion.entity.StormSovereignDragon.summon(l, 60, STUDIO.getY() + 2, 60);
            com.iafexpansion.entity.BlackFrostDragon.summon(l, -60, STUDIO.getY() + 6, 60);
            // Eggs of every color, and every item of the mod on the ground.
            int i = 0;
            for (DragonElement e : DragonElement.values()) {
                if (!e.hatchable) continue;
                for (int v = 0; v < e.colorCount(); v++) {
                    var egg = new com.iafexpansion.entity.ElementEgg(ModEntities.ELEMENT_EGG.get(), level);
                    egg.setElementAndVariant(e, v);
                    egg.moveTo(-80 + (i % 20) * 2, STUDIO.getY() + 1, 70 + (i / 20) * 2, 0, 0);
                    level.addFreshEntity(egg);
                    i++;
                }
            }
            i = 0;
            for (var item : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues()) {
                var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
                if (key == null || !key.getNamespace().equals(IafExpansion.MODID)) continue;
                var drop = new net.minecraft.world.entity.item.ItemEntity(level, -30 + (i % 30) * 1.5, STUDIO.getY() + 1, 70 + (i / 30) * 1.5, new net.minecraft.world.item.ItemStack(item));
                drop.setNoGravity(false);
                drop.setNeverPickUp();
                drop.setUnlimitedLifetime();
                level.addFreshEntity(drop);
                i++;
            }
            IafExpansion.LOGGER.info("[autoshot] crash check: {} entities placed", level.getEntities().getAll().spliterator().estimateSize());
            player(s).teleportTo(level, 0, STUDIO.getY() + 70, 110, 180.0F, 40.0F);
        }), 200));
        SHOTS.add(new Shot("crash_view_items", () -> onServer(s -> player(s).teleportTo(s.overworld(), -20, STUDIO.getY() + 12, 95, 180.0F, 35.0F)), 120));
        SHOTS.add(new Shot("crash_view_dragons", () -> onServer(s -> player(s).teleportTo(s.overworld(), -10, STUDIO.getY() + 25, -20, 180.0F, 30.0F)), 120));
        SHOTS.add(new Shot("crash_view_twin_armor", () -> onServer(s -> player(s).teleportTo(s.overworld(), -45, STUDIO.getY() + 14, 120, 180.0F, 15.0F)), 120));
        SHOTS.add(new Shot("crash_night", () -> onServer(s -> {
            s.overworld().setDayTime(18000);
            player(s).teleportTo(s.overworld(), 0, STUDIO.getY() + 60, 100, 180.0F, 35.0F);
        }), 200));
    }

    private static void plan() {
        if (MODE.equals("crashcheck")) {
            planCrashCheck();
            return;
        }
        if (MODE.equals("twinfang")) {
            planTwinfang();
            return;
        }
        if (MODE.startsWith("showcase")) {
            planShowcase();
            return;
        }
        // 1. A Dread Lands landscape.
        SHOTS.add(new Shot("dread_landscape", () -> onServer(s -> {
            ServerLevel dread = s.getLevel(DreadLands.KEY);
            DreadData.get(s).ensureRimehold(dread); // build Rimehold now so the next shot is ready
            int x = 900, z = 700;
            dread.getChunk(x >> 4, z >> 4);
            int y = dread.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            player(s).teleportTo(dread, x, y + 14, z, 45.0F, 15.0F);
        }), 260));
        // 2. Rimehold from above the gate.
        SHOTS.add(new Shot("rimehold", () -> onServer(s -> {
            ServerLevel dread = s.getLevel(DreadLands.KEY);
            DreadData data = DreadData.get(s);
            data.ensureRimehold(dread);
            BlockPos c = data.rimeholdCenter();
            player(s).teleportTo(dread, c.getX() + 0.5, c.getY() + 26, c.getZ() + 58, 180.0F, 22.0F);
        }), 220));
        // 3. Black Frost and the Queen in the courtyard.
        SHOTS.add(new Shot("black_frost", () -> onServer(s -> {
            ServerLevel dread = s.getLevel(DreadLands.KEY);
            DreadData data = DreadData.get(s);
            data.summonBoss(dread, null);
            BlockPos c = data.rimeholdCenter();
            player(s).teleportTo(dread, c.getX() + 0.5, c.getY() + 12, c.getZ() + 22, 180.0F, 10.0F);
        }), 120));
        // 4. A Blossom roost and 5. a Matrix anomaly, generated in the overworld.
        for (DragonElement e : new DragonElement[]{DragonElement.BLOSSOM, DragonElement.MATRIX}) {
            SHOTS.add(new Shot(e.id() + "_home", () -> onServer(s -> {
                ServerLevel level = s.overworld();
                level.setDayTime(6000);
                BlockPos spot = e == DragonElement.BLOSSOM ? flowerBiome(level) : dryLand(level, new BlockPos(2400, 0, 2400));
                for (int cx = -3; cx <= 3; cx++) {
                    for (int cz = -3; cz <= 3; cz++) {
                        level.getChunk((spot.getX() >> 4) + cx, (spot.getZ() >> 4) + cz);
                    }
                }
                BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot).below();
                ((ElementRoostFeature) ModFeatures.ROOSTS.get(e).get()).generate(level, ground, level.getRandom());
                player(s).teleportTo(level, spot.getX() + 0.5, ground.getY() + 18, spot.getZ() + 28, 180.0F, 28.0F);
            }), 240));
        }
        // 6. The ten dragons lined up.
        SHOTS.add(new Shot("lineup", () -> onServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos base = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dryLand(level, new BlockPos(-2600, 0, 1800)));
            int i = 0;
            for (DragonElement e : DragonElement.values()) {
                var dragon = ModEntities.dragon(e).create(level);
                dragon.moveTo(base.getX() + (i++ - 5) * 9, base.getY() + 1, base.getZ(), 0, 0);
                dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(base), MobSpawnType.COMMAND, null, null);
                dragon.growDragon(55);
                dragon.setNoAi(true);
                level.addFreshEntity(dragon);
            }
            player(s).teleportTo(level, base.getX(), base.getY() + 14, base.getZ() + 34, 180.0F, 18.0F);
        }), 200));
    }

    /** Nearest dry ground (no water on top), searching outward in 64-block steps. */
    private static BlockPos dryLand(ServerLevel level, BlockPos start) {
        for (int r = 0; r <= 40; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos p = start.offset(dx * 64, 0, dz * 64);
                    level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
                    if (level.getFluidState(top.below()).isEmpty() && level.getFluidState(top).isEmpty() && top.getY() > level.getSeaLevel()) {
                        return top;
                    }
                }
            }
        }
        return start;
    }

    private static BlockPos flowerBiome(ServerLevel level) {
        var found = level.findClosestBiome3d(h -> h.is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE) || h.is(net.minecraft.world.level.biome.Biomes.FLOWER_FOREST)
            || h.is(net.minecraft.world.level.biome.Biomes.MEADOW), BlockPos.ZERO, 6400, 32, 64);
        return found != null ? found.getFirst() : dryLand(level, new BlockPos(2000, 0, 2000));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ENABLED || event.phase != TickEvent.Phase.END || mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        if (SHOTS.isEmpty() && step == 0) {
            plan();
            wait = 100;
            mc.options.hideGui = true;
            return;
        }
        if (--wait > 0) {
            return;
        }
        int index = step / 2;
        if (index >= SHOTS.size()) {
            IafExpansion.LOGGER.info("[autoshot] done");
            mc.stop();
            return;
        }
        Shot shot = SHOTS.get(index);
        if (step % 2 == 0) {
            IafExpansion.LOGGER.info("[autoshot] setting up {}", shot.name());
            shot.setup().run();
            wait = shot.ticks();
        } else {
            Screenshot.grab(mc.gameDirectory, "autoshot_" + shot.name() + ".png", mc.getMainRenderTarget(),
                msg -> IafExpansion.LOGGER.info("[autoshot] {}", msg.getString()));
            wait = 10;
        }
        step++;
    }
}
