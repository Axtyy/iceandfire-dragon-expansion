package com.iafexpansion.tracker;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * /dragons      lists your tamed dragons with their coordinates.
 * /dragons all  lists every tamed dragon on the server (operators).
 * /dragons rescan  saves the world and rescans every dimension's saved entities (operators).
 * Covers all Ice and Fire dragons and Dragon Expansion dragons.
 */
@Mod.EventBusSubscriber(modid = IafExpansion.MODID)
public final class DragonListCommand {
    private DragonListCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("dragons")
            .executes(DragonListCommand::listOwn)
            .then(Commands.literal("all").requires(DragonListCommand::isAdmin).executes(DragonListCommand::listAll))
            .then(Commands.literal("rescan").requires(DragonListCommand::isAdmin).executes(DragonListCommand::rescan)));
    }

    /** Operators, or the owner of a singleplayer / LAN-hosted world (who has no op without cheats). */
    public static boolean isAdmin(CommandSourceStack source) {
        if (source.hasPermission(2)) {
            return true;
        }
        return source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
            && source.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    /** Scan the saved world once the server is up, so dragons in never-loaded chunks are listed too. */
    @SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        DragonWorldScanner.startScan(event.getServer(), false, null);
    }

    private static int rescan(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean started = DragonWorldScanner.startScan(source.getServer(), true,
            () -> source.sendSuccess(() -> Component.literal("Dragon scan done: " + DragonWorldScanner.lastResult()).withStyle(ChatFormatting.GOLD), true));
        source.sendSuccess(() -> Component.literal(started ? "Saving the world and scanning it for tamed dragons..." : "A scan is already running.")
            .withStyle(ChatFormatting.GRAY), false);
        return started ? 1 : 0;
    }

    private static void scanNote(CommandSourceStack source) {
        if (DragonWorldScanner.isScanning()) {
            source.sendSuccess(() -> Component.literal("  (still scanning the saved world; run the command again in a moment for the full list)")
                .withStyle(ChatFormatting.YELLOW), false);
        }
    }

    // ------------------------------------------------------------------------------------------- tracking

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof EntityDragonBase dragon && !dragon.level().isClientSide && dragon.tickCount % 100 == 0) {
            DragonTracker.get(dragon.getServer()).update(dragon);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof EntityDragonBase dragon && !event.getLevel().isClientSide && dragon.getServer() != null) {
            DragonTracker.get(dragon.getServer()).update(dragon);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof EntityDragonBase dragon) || event.getLevel().isClientSide || dragon.getServer() == null) {
            return;
        }
        DragonTracker tracker = DragonTracker.get(dragon.getServer());
        Entity.RemovalReason reason = dragon.getRemovalReason();
        if (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED) {
            // Killed for good, or stored in a dragon horn (it is listed again once released).
            tracker.forget(dragon.getUUID());
        } else {
            // Unloaded with its chunk or changing dimension: remember where it was.
            tracker.update(dragon);
        }
    }

    // ------------------------------------------------------------------------------------------- output

    private static int listOwn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        UUID me = source.getPlayerOrException().getUUID();
        List<DragonTracker.Entry> list = DragonTracker.get(source.getServer()).ownedBy(me);
        source.sendSuccess(() -> Component.literal("Your tamed dragons (" + list.size() + "):").withStyle(ChatFormatting.GOLD), false);
        scanNote(source);
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  You have no tamed dragons.").withStyle(ChatFormatting.GRAY), false);
        }
        int i = 1;
        for (DragonTracker.Entry entry : list) {
            int n = i++;
            source.sendSuccess(() -> line(source, n, entry, false), false);
        }
        return list.size();
    }

    private static int listAll(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        List<DragonTracker.Entry> list = DragonTracker.get(source.getServer()).all();
        source.sendSuccess(() -> Component.literal("All tamed dragons (" + list.size() + "):").withStyle(ChatFormatting.GOLD), false);
        scanNote(source);
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  No tamed dragons yet.").withStyle(ChatFormatting.GRAY), false);
        }
        int i = 1;
        for (DragonTracker.Entry entry : list) {
            int n = i++;
            source.sendSuccess(() -> line(source, n, entry, true), false);
        }
        return list.size();
    }

    /** One chat line: number, name, color + type, stage, owner (optional), and clickable coordinates. */
    public static MutableComponent line(CommandSourceStack source, int number, DragonTracker.Entry entry, boolean showOwner) {
        MinecraftServer server = source.getServer();
        DragonTracker.Entry live = liveEntry(server, entry);
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(live.type()));
        MutableComponent typeName = type != null ? type.getDescription().copy() : Component.literal(live.type());

        MutableComponent text = Component.literal("  " + number + ". ").withStyle(ChatFormatting.GRAY);
        if (!live.name().isEmpty()) {
            text.append(Component.literal(live.name() + " ").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        }
        MutableComponent kind = Component.literal(capitalize(live.color()) + " ").append(typeName);
        text.append(Component.literal("(").append(kind).append(", stage " + live.stage() + ")").withStyle(ChatFormatting.AQUA));
        if (live.dead()) {
            text.append(Component.literal(" [dead]").withStyle(ChatFormatting.DARK_RED));
        }
        if (showOwner) {
            String owner = server.getProfileCache() == null ? null
                : server.getProfileCache().get(live.owner()).map(p -> p.getName()).orElse(null);
            text.append(Component.literal(" owner: " + (owner != null ? owner : live.owner().toString().substring(0, 8))).withStyle(ChatFormatting.GRAY));
        }
        text.append(Component.literal(" - " + dimensionName(live.dimension()) + " ").withStyle(ChatFormatting.GRAY));

        String coords = live.pos().getX() + " " + live.pos().getY() + " " + live.pos().getZ();
        boolean canTeleport = source.hasPermission(2) && source.getEntity() != null;
        ClickEvent click = canTeleport
            ? new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/execute in " + live.dimension() + " run tp @s " + coords)
            : new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coords);
        Component hover = Component.literal(canTeleport ? "Click to teleport" : "Click to copy coordinates");
        text.append(Component.literal("[" + coords + "]").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withUnderlined(true)
            .withClickEvent(click).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover))));

        boolean loaded = live != entry || isLoaded(server, entry);
        if (!loaded) {
            long ago = Math.max(0, (server.overworld().getGameTime() - live.lastSeen()) / 20);
            text.append(Component.literal(" last seen " + formatAgo(ago) + " ago").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        return text;
    }

    /** If the dragon is currently loaded, refresh the record from the live entity. */
    private static DragonTracker.Entry liveEntry(MinecraftServer server, DragonTracker.Entry entry) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entry.id());
            if (entity instanceof EntityDragonBase dragon) {
                DragonTracker tracker = DragonTracker.get(server);
                tracker.update(dragon);
                return tracker.all().stream().filter(e -> e.id().equals(entry.id())).findFirst().orElse(entry);
            }
        }
        return entry;
    }

    private static boolean isLoaded(MinecraftServer server, DragonTracker.Entry entry) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(entry.dimension())));
        return level != null && level.getEntity(entry.id()) != null;
    }

    private static String dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> id;
        };
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) {
            return s;
        }
        StringBuilder out = new StringBuilder();
        for (String word : s.split(" ")) {
            if (!word.isEmpty()) {
                out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT)).append(' ');
            }
        }
        return out.toString().trim();
    }

    private static String formatAgo(long seconds) {
        if (seconds < 60) {
            return seconds + "s";
        }
        if (seconds < 3600) {
            return seconds / 60 + "m";
        }
        if (seconds < 86400) {
            return seconds / 3600 + "h";
        }
        return seconds / 86400 + "d";
    }
}
