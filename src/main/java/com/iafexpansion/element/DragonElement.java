package com.iafexpansion.element;

import com.iafexpansion.IafExpansion;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;

import java.util.Locale;

/**
 * The new dragons. Each one reuses an Ice and Fire model family and has up to four color variants.
 */
public enum DragonElement {
    BLOSSOM(ModelFamily.FIRE, ChatFormatting.LIGHT_PURPLE, 0xF48FC0, 0x7A2E55, true,
        "rose", "coral", "lilac", "pearl"),
    TIDE(ModelFamily.ICE, ChatFormatting.DARK_AQUA, 0x1E6FB5, 0x7FE0D0, true,
        "abyssal", "kelp", "reef", "brine"),
    DUNE(ModelFamily.FIRE, ChatFormatting.GOLD, 0xD9A441, 0x7A4A1C, true,
        "ochre", "umber", "dunegold", "rust"),
    CINDER(ModelFamily.FIRE, ChatFormatting.RED, 0x8E1B1B, 0xFF7A1A, true,
        "crimson", "warped", "basalt", "obsidian"),
    ECHO(ModelFamily.LIGHTNING, ChatFormatting.DARK_AQUA, 0x0E4A52, 0x29DFEB, true,
        "sculk", "shrieker", "hollow", "ash"),
    TEMPEST(ModelFamily.LIGHTNING, ChatFormatting.WHITE, 0xB9C7D6, 0x5A6B80, true,
        "slate", "dawn", "dusk", "cloud"),
    ECLIPSE(ModelFamily.LIGHTNING, ChatFormatting.DARK_PURPLE, 0x1B1428, 0x9B6BE0, true,
        "umbra", "moonlit", "nightshade", "starless"),
    AURUM(ModelFamily.FIRE, ChatFormatting.YELLOW, 0xF2C21B, 0x9C6B00, false,
        "gilded"),
    BLACK_FROST(ModelFamily.ICE, ChatFormatting.DARK_GRAY, 0x1A2128, 0x9ED8E6, false,
        "black_frost"),
    MATRIX(ModelFamily.LIGHTNING, ChatFormatting.GREEN, 0x0B0F0B, 0x33FF66, true,
        "code", "amber", "cyan", "static"),
    STARFALL(ModelFamily.LIGHTNING, ChatFormatting.LIGHT_PURPLE, 0x1B1F4A, 0xC8D8FF, true,
        "nebula", "comet", "meteor", "eventide"),
    /** Two heads: one breathes fire, the other frost. */
    TWINFANG(ModelFamily.FIRE, ChatFormatting.RED, 0xB3261E, 0x5BC8F5, true,
        "solstice", "equinox", "ashrime", "aurora");

    public final ModelFamily family;
    public final ChatFormatting textColor;
    public final int primaryColor;
    public final int secondaryColor;
    /** Has eggs, can be bred and hatched. */
    public final boolean hatchable;
    private final String[] colors;

    DragonElement(ModelFamily family, ChatFormatting textColor, int primaryColor, int secondaryColor, boolean hatchable, String... colors) {
        this.family = family;
        this.textColor = textColor;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.hatchable = hatchable;
        this.colors = colors;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Entity registry name. */
    public String entityId() {
        return this == BLACK_FROST ? "black_frost" : this.id() + "_dragon";
    }

    public int colorCount() {
        return this.colors.length;
    }

    public String color(int variant) {
        return this.colors[Math.floorMod(variant, this.colors.length)];
    }

    public String[] colors() {
        return this.colors.clone();
    }

    /** Has a dragonsteel tier and an elemental forge. */
    public boolean hasDragonsteel() {
        return this.hatchable;
    }

    /** Has a scale armor set. */
    public boolean hasScaleArmor() {
        return this != BLACK_FROST;
    }

    public ResourceKey<DamageType> damageType() {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(IafExpansion.MODID, this.id() + "_breath"));
    }

    /** Elemental rival: wild dragons of this element attack the rival's dragons on sight. */
    public DragonElement rival() {
        return switch (this) {
            case BLOSSOM -> CINDER;
            case TIDE -> CINDER;
            case DUNE -> TIDE;
            case CINDER -> TEMPEST;
            case ECHO -> BLOSSOM;
            case TEMPEST -> CINDER;
            case ECLIPSE -> BLOSSOM;
            case AURUM -> AURUM;
            case BLACK_FROST -> BLOSSOM;
            case MATRIX -> ECHO;
            case STARFALL -> ECLIPSE;
            case TWINFANG -> TIDE;
        };
    }

    public static DragonElement byId(String id) {
        for (DragonElement e : values()) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return BLOSSOM;
    }
}
