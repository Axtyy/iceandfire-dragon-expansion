package com.iafexpansion.client;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.dread.DreadLands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Development aid, inert unless the JVM is started with -Diafexpansion.play=dread (gradlew runClient -Pplay=dread):
 * opens (or creates) a creative test world with cheats and sends the player into the Dread Lands on joining.
 */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID, value = Dist.CLIENT)
public final class DevPlay {
    private static final String TARGET = System.getProperty("iafexpansion.play", "");
    private static final String WORLD = "devplay";
    private static boolean opened;
    private static boolean sent;
    private static int delay = -1;
    private static ServerPlayer pending;

    private DevPlay() {
    }

    @SubscribeEvent
    public static void onTitle(ScreenEvent.Init.Post event) {
        if (TARGET.isEmpty() || opened || !(event.getScreen() instanceof TitleScreen screen)) {
            return;
        }
        opened = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getLevelSource().levelExists(WORLD)) {
            mc.createWorldOpenFlows().loadLevel(screen, WORLD);
        } else {
            LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(WorldOptions.randomSeed(), true, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!TARGET.isEmpty() && !sent && event.getEntity() instanceof ServerPlayer player) {
            pending = player;
            delay = 60; // let the world finish loading first
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pending == null || --delay > 0) {
            return;
        }
        ServerPlayer player = pending;
        pending = null;
        sent = true;
        if (TARGET.equals("dread") && !DreadLands.isDread(player.level())) {
            DreadLands.enter(player);
        }
    }
}
