package com.iafexpansion;

import com.iafexpansion.element.DragonElement;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;

public final class ExpansionConfig {
    public static final ForgeConfigSpec SPEC;

    public static final Map<DragonElement, ForgeConfigSpec.IntValue> ROOST_CHANCE = new EnumMap<>(DragonElement.class);
    public static final Map<DragonElement, ForgeConfigSpec.IntValue> DEN_CHANCE = new EnumMap<>(DragonElement.class);
    public static final ForgeConfigSpec.DoubleValue BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue BREATH_GRIEFING;
    public static final ForgeConfigSpec.IntValue EGG_HATCH_TIME;
    public static final ForgeConfigSpec.DoubleValue BLACK_FROST_HEALTH;
    public static final ForgeConfigSpec.DoubleValue BLACK_FROST_DAMAGE;
    public static final ForgeConfigSpec.IntValue AURUM_TAME_CHANCE;
    public static final ForgeConfigSpec.IntValue FORGE_COOK_TIME;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("World generation: each roost/lair is attempted once per chunk with a 1 in N chance. Set to 0 to disable.").push("worldgen");
        int[] defaults = {140, 160, 140, 90, 60, 110, 140, 450, 700, 40, 220};
        DragonElement[] spawning = {DragonElement.BLOSSOM, DragonElement.TIDE, DragonElement.DUNE, DragonElement.CINDER,
            DragonElement.ECHO, DragonElement.TEMPEST, DragonElement.ECLIPSE, DragonElement.AURUM, DragonElement.MATRIX, DragonElement.STARFALL, DragonElement.TWINFANG};
        for (int i = 0; i < spawning.length; i++) {
            ROOST_CHANCE.put(spawning[i], b.defineInRange(spawning[i].id() + "RoostChance", defaults[i], 0, 100000));
        }
        b.comment("Dens: sealed caves deep underground, each holding a sleeping adult (stage 4 or 5) dragon and its hoard.",
            "Harvesting the body of an adult female drops an egg. 1 in N chance per chunk; 0 disables.").push("dens");
        int[] denDefaults = {200, 240, 200, 130, 90, 160, 200, 900, 60, 300};
        DragonElement[] denning = {DragonElement.BLOSSOM, DragonElement.TIDE, DragonElement.DUNE, DragonElement.CINDER,
            DragonElement.ECHO, DragonElement.TEMPEST, DragonElement.ECLIPSE, DragonElement.MATRIX, DragonElement.STARFALL, DragonElement.TWINFANG};
        for (int i = 0; i < denning.length; i++) {
            DEN_CHANCE.put(denning[i], b.defineInRange(denning[i].id() + "DenChance", denDefaults[i], 0, 100000));
        }
        b.pop();
        b.pop();
        b.push("dragons");
        BREATH_DAMAGE = b.comment("Breath damage per dragon stage (Ice and Fire's fire dragons use 2.0).").defineInRange("breathDamage", 2.0, 0.0, 100.0);
        BREATH_GRIEFING = b.comment("Whether breath attacks change terrain (also respects the mobGriefing rule).").define("breathGriefing", true);
        EGG_HATCH_TIME = b.comment("Ticks an egg must spend in its hatching conditions.").defineInRange("eggHatchTime", 7200, 20, 1000000);
        AURUM_TAME_CHANCE = b.comment("A gold block gift to a sleeping Aurum dragon tames it with a 1 in N chance.").defineInRange("aurumTameChance", 12, 1, 1000);
        FORGE_COOK_TIME = b.comment("Ticks an elemental dragonforge needs to make one dragonsteel ingot while being breathed on.").defineInRange("forgeCookTime", 400, 1, 100000);
        b.pop();
        b.push("black_frost");
        BLACK_FROST_HEALTH = b.defineInRange("health", 900.0, 1.0, 100000.0);
        BLACK_FROST_DAMAGE = b.defineInRange("attackDamage", 25.0, 0.0, 10000.0);
        b.pop();
        SPEC = b.build();
    }

    private ExpansionConfig() {
    }
}
