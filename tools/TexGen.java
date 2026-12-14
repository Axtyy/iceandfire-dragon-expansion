import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Generates placeholder textures for the Dragon Expansion addon by recoloring Ice and Fire's textures.
 * Usage: java TexGen.java <iceandfire assets dir> <output assets/iafexpansion dir>
 */
public class TexGen {
    static Path IAF, OUT;

    // mode: "shift" rotates the dominant hue onto the target hue; "tint" recolors by luminance.
    record Tint(String mode, float hue, float sat, float bri) {}

    record ColorSpec(String color, String src, Tint tint) {}

    record ElementSpec(String id, String family, Tint primary, List<ColorSpec> colors) {}

    static Tint shift(float h, float s, float b) { return new Tint("shift", h, s, b); }
    static Tint tint(float h, float s, float b) { return new Tint("tint", h, s, b); }

    static final List<ElementSpec> ELEMENTS = List.of(
        new ElementSpec("blossom", "fire", tint(335, 0.55f, 1.35f), List.of(
            new ColorSpec("rose", "red", shift(335, 0.75f, 1.3f)),
            new ColorSpec("coral", "bronze", shift(12, 0.55f, 1.6f)),
            new ColorSpec("lilac", "gray", tint(285, 0.38f, 1.9f)),
            new ColorSpec("pearl", "gray", tint(330, 0.22f, 2.5f)))),
        new ElementSpec("tide", "ice", tint(200, 0.7f, 1.0f), List.of(
            new ColorSpec("abyssal", "sapphire", shift(218, 1.0f, 0.6f)),
            new ColorSpec("kelp", "blue", shift(150, 0.8f, 0.8f)),
            new ColorSpec("reef", "blue", shift(178, 0.65f, 0.9f)),
            new ColorSpec("brine", "silver", tint(195, 0.28f, 1.1f)))),
        new ElementSpec("dune", "fire", tint(40, 0.6f, 1.3f), List.of(
            new ColorSpec("ochre", "bronze", shift(38, 0.8f, 1.2f)),
            new ColorSpec("umber", "bronze", shift(25, 0.6f, 0.65f)),
            new ColorSpec("dunegold", "bronze", shift(48, 0.85f, 1.5f)),
            new ColorSpec("rust", "red", shift(16, 0.8f, 0.85f)))),
        new ElementSpec("cinder", "fire", tint(8, 0.9f, 0.9f), List.of(
            new ColorSpec("crimson", "red", shift(350, 1.1f, 0.7f)),
            new ColorSpec("warped", "green", shift(172, 1.0f, 0.85f)),
            new ColorSpec("basalt", "gray", tint(0, 0.0f, 0.75f)),
            new ColorSpec("obsidian", "gray", tint(268, 0.5f, 0.5f)))),
        new ElementSpec("echo", "lightning", tint(185, 0.7f, 0.8f), List.of(
            new ColorSpec("sculk", "electric", shift(185, 0.9f, 0.65f)),
            new ColorSpec("shrieker", "copper", tint(45, 0.28f, 2.3f)),
            new ColorSpec("hollow", "black", tint(205, 0.4f, 1.5f)),
            new ColorSpec("ash", "black", tint(0, 0.0f, 2.0f)))),
        new ElementSpec("tempest", "lightning", tint(205, 0.25f, 1.8f), List.of(
            new ColorSpec("slate", "black", tint(215, 0.22f, 1.9f)),
            new ColorSpec("dawn", "copper", shift(25, 0.6f, 1.45f)),
            new ColorSpec("dusk", "amythest", shift(250, 0.75f, 0.85f)),
            new ColorSpec("cloud", "electric", tint(210, 0.07f, 2.8f)))),
        new ElementSpec("eclipse", "lightning", tint(268, 0.5f, 0.75f), List.of(
            new ColorSpec("umbra", "black", tint(262, 0.38f, 1.0f)),
            new ColorSpec("moonlit", "electric", shift(222, 0.35f, 1.35f)),
            new ColorSpec("nightshade", "amythest", shift(288, 0.95f, 0.6f)),
            new ColorSpec("starless", "black", tint(0, 0.0f, 0.65f)))),
        new ElementSpec("aurum", "fire", tint(46, 0.9f, 1.6f), List.of(
            new ColorSpec("gilded", "bronze", shift(46, 1.05f, 1.55f))))
    );

    static final Tint BLACK_FROST = tint(195, 0.35f, 0.9f);

    public static void main(String[] args) throws Exception {
        IAF = Path.of(args[0]);
        OUT = Path.of(args[1]);
        int count = 0;
        for (ElementSpec e : ELEMENTS) {
            String fam = e.family;
            String famDir = "textures/models/" + fam + "dragon/";
            for (ColorSpec c : e.colors) {
                for (int stage = 1; stage <= 5; stage++) {
                    for (String suffix : new String[]{"", "_sleeping", "_eyes"}) {
                        count += recolor(famDir + c.src + "_" + stage + suffix + ".png",
                            "textures/models/dragon/" + e.id + "/" + c.color + "_" + stage + suffix + ".png", c.tint);
                    }
                }
                count += recolor(famDir + "male_" + c.src + ".png", "textures/models/dragon/" + e.id + "/male_" + c.color + ".png", c.tint);
                count += recolor(famDir + "egg_" + c.src + ".png", "textures/models/dragon/" + e.id + "/egg_" + c.color + ".png", c.tint);
                count += recolor("textures/item/dragonegg_" + c.src + ".png", "textures/item/" + c.color + "_dragon_egg.png", c.tint);
                count += recolor("textures/item/scales_" + c.src + ".png", "textures/item/" + c.color + "_dragon_scales.png", c.tint);
            }
            String famColor = switch (fam) { case "fire" -> "red"; case "ice" -> "blue"; default -> "electric"; };
            Tint p = e.primary;
            count += recolor("textures/item/" + fam + "_dragon_blood.png", "textures/item/" + e.id + "_dragon_blood.png", p);
            count += recolor("textures/item/" + fam + "_dragon_heart.png", "textures/item/" + e.id + "_dragon_heart.png", p);
            count += recolor("textures/item/" + fam + "_dragon_meat.png", "textures/item/" + e.id + "_dragon_flesh.png", p);
            for (String piece : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                count += recolor("textures/item/armor_" + famColor + "_" + piece + ".png", "textures/item/" + e.id + "_scale_" + piece + ".png", p);
            }
            count += recolor("textures/models/armor/armor_" + famColor + ".png", "textures/models/armor/" + e.id + "_scale.png", p);
            count += recolor("textures/models/armor/armor_" + famColor + "_legs.png", "textures/models/armor/" + e.id + "_scale_legs.png", p);
            if (!e.id.equals("aurum")) {
                for (String piece : new String[]{"ingot", "sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"}) {
                    count += recolor("textures/item/dragonsteel_" + fam + "_" + piece + ".png", "textures/item/" + e.id + "_dragonsteel_" + piece + ".png", p);
                }
                count += recolor("textures/models/armor/armor_dragonsteel_" + fam + ".png", "textures/models/armor/" + e.id + "_dragonsteel.png", p);
                count += recolor("textures/models/armor/armor_dragonsteel_" + fam + "_legs.png", "textures/models/armor/" + e.id + "_dragonsteel_legs.png", p);
                count += recolor("textures/block/dragonforge_" + fam + "_core.png", "textures/block/" + e.id + "_dragonforge_core.png", p);
                copy("textures/block/dragonforge_" + fam + "_core.png.mcmeta", "textures/block/" + e.id + "_dragonforge_core.png.mcmeta");
                count += recolor("textures/block/dragonforge_" + fam + "_core_disabled.png", "textures/block/" + e.id + "_dragonforge_core_disabled.png", p);
                count += recolor("textures/block/dragonforge_" + fam + "_brick.png", "textures/block/" + e.id + "_dragonforge_brick.png", p);
                count += recolor("textures/gui/dragonforge_" + fam + ".png", "textures/gui/" + e.id + "_dragonforge.png", p);
            }
        }
        // Black Frost and Dread items
        count += recolor("textures/item/ice_dragon_heart.png", "textures/item/black_frost_heart.png", BLACK_FROST);
        count += recolor("textures/item/dragonbone.png", "textures/item/gravebone.png", tint(200, 0.18f, 1.0f));
        count += recolor("textures/item/dread_sword.png", "textures/item/gravebone_blade.png", tint(195, 0.3f, 1.2f));
        count += recolor("textures/item/dragon_horn.png", "textures/item/dread_horn.png", tint(190, 0.45f, 0.8f));
        count += recolor("textures/item/scales_silver.png", "textures/item/black_frost_scales.png", BLACK_FROST);
        drawEffectIcons();
        System.out.println("Generated " + count + " textures into " + OUT);
    }

    static int recolor(String src, String dst, Tint t) throws IOException {
        Path in = IAF.resolve(src);
        if (!Files.exists(in)) {
            System.out.println("MISSING source " + src);
            return 0;
        }
        BufferedImage img = ImageIO.read(in.toFile());
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        float dominant = dominantHue(img);
        boolean doShift = t.mode.equals("shift") && dominant >= 0;
        float th = t.hue / 360f;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int a = argb >>> 24;
                if (a == 0) { out.setRGB(x, y, 0); continue; }
                int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
                float[] hsb = Color.RGBtoHSB(r, g, b, null);
                float nh, ns, nb;
                if (doShift) {
                    nh = hsb[0] + (th - dominant);
                    nh = nh - (float) Math.floor(nh);
                    ns = clamp(hsb[1] * t.sat);
                    nb = brighten(hsb[2], t.bri);
                } else {
                    float lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
                    nh = th;
                    ns = clamp(t.sat * (0.75f + 0.25f * hsb[1]));
                    nb = brighten(lum, t.bri);
                }
                int rgb = Color.HSBtoRGB(nh, ns, nb) & 0xFFFFFF;
                out.setRGB(x, y, (a << 24) | rgb);
            }
        }
        Path o = OUT.resolve(dst);
        Files.createDirectories(o.getParent());
        ImageIO.write(out, "png", o.toFile());
        return 1;
    }

    static void copy(String src, String dst) throws IOException {
        Path in = IAF.resolve(src);
        if (Files.exists(in)) {
            Path o = OUT.resolve(dst);
            Files.createDirectories(o.getParent());
            Files.copy(in, o, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Brightness: values above 1 brighten with a gamma curve (keeps highlights), below 1 darken linearly. */
    static float brighten(float v, float k) {
        if (k >= 1f) return clamp((float) Math.pow(v, 1.0 / k));
        return clamp(v * k);
    }

    static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    /** Weighted circular mean hue of reasonably saturated pixels; -1 if the image is mostly grey. */
    static float dominantHue(BufferedImage img) {
        double sx = 0, sy = 0, w = 0, total = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                float[] hsb = Color.RGBtoHSB((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, null);
                total++;
                if (hsb[1] < 0.15f || hsb[2] < 0.1f) continue;
                double weight = hsb[1] * hsb[2];
                sx += Math.cos(hsb[0] * 2 * Math.PI) * weight;
                sy += Math.sin(hsb[0] * 2 * Math.PI) * weight;
                w += weight;
            }
        }
        if (total == 0 || w / total < 0.05) return -1;
        double ang = Math.atan2(sy, sx) / (2 * Math.PI);
        return (float) (ang - Math.floor(ang));
    }

    static void drawEffectIcons() throws IOException {
        // Soaked: a water drop
        BufferedImage soaked = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = soaked.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        Path2D drop = new Path2D.Float();
        drop.moveTo(9, 1);
        drop.curveTo(9, 1, 3, 9, 3, 12);
        drop.curveTo(3, 15.5, 6, 17, 9, 17);
        drop.curveTo(12, 17, 15, 15.5, 15, 12);
        drop.curveTo(15, 9, 9, 1, 9, 1);
        g.setColor(new Color(0x1E5FD6));
        g.fill(drop);
        g.setColor(new Color(0x7FB8FF));
        g.fillRect(6, 10, 2, 4);
        g.dispose();
        write(soaked, "textures/mob_effect/soaked.png");
        // Charmed: a pink heart
        BufferedImage charmed = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        g = charmed.createGraphics();
        g.setColor(new Color(0xF06BB4));
        g.fillOval(2, 3, 8, 8);
        g.fillOval(8, 3, 8, 8);
        g.fillPolygon(new int[]{2, 16, 9}, new int[]{8, 8, 16}, 3);
        g.setColor(new Color(0xFFC4E4));
        g.fillRect(5, 5, 2, 2);
        g.dispose();
        write(charmed, "textures/mob_effect/charmed.png");
    }

    static void write(BufferedImage img, String dst) throws IOException {
        Path o = OUT.resolve(dst);
        Files.createDirectories(o.getParent());
        ImageIO.write(img, "png", o.toFile());
    }
}
