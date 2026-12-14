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
            new ColorSpec("gilded", "bronze", shift(46, 1.05f, 1.55f)))),
        new ElementSpec("matrix", "lightning", tint(135, 0.75f, 0.95f), List.of(
            new ColorSpec("code", "black", tint(130, 0.45f, 0.45f)),
            new ColorSpec("amber", "black", tint(28, 0.45f, 0.45f)),
            new ColorSpec("cyan", "black", tint(195, 0.45f, 0.45f)),
            new ColorSpec("static", "black", tint(0, 0.0f, 0.5f)))),
        new ElementSpec("starfall", "lightning", tint(232, 0.55f, 0.7f), List.of(
            new ColorSpec("nebula", "amythest", shift(272, 0.85f, 0.75f)),
            new ColorSpec("comet", "electric", tint(205, 0.18f, 2.2f)),
            new ColorSpec("meteor", "copper", shift(18, 0.75f, 0.75f)),
            new ColorSpec("eventide", "black", tint(232, 0.6f, 0.9f)))),
        new ElementSpec("twinfang", "fire", tint(8, 0.85f, 1.0f), List.of(
            new ColorSpec("solstice", "red", shift(355, 0.95f, 0.95f)),
            new ColorSpec("equinox", "red", shift(22, 1.0f, 1.3f)),
            new ColorSpec("ashrime", "gray", tint(12, 0.22f, 0.6f)),
            new ColorSpec("aurora", "bronze", shift(45, 0.9f, 1.4f))))
    );

    /** Elements whose skins get a scattering of star sparkles. */
    static final Set<String> STARRY = Set.of("starfall");

    /** Digital-rain overlay colors for the Matrix dragon (0 = TV static noise instead of rain). */
    static final java.util.Map<String, Integer> RAIN = java.util.Map.of("code", 0x33FF66, "amber", 0xFFB000, "cyan", 0x22E6FF, "static", 0);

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
                        String dst = "textures/models/dragon/" + e.id + "/" + c.color + "_" + stage + suffix + ".png";
                        Tint t = c.tint;
                        if (RAIN.containsKey(c.color) && suffix.equals("_eyes")) {
                            int rc = RAIN.get(c.color);
                            float[] hsb = Color.RGBtoHSB((rc >> 16) & 255, (rc >> 8) & 255, rc & 255, null);
                            t = rc == 0 ? tint(0, 0f, 2.5f) : tint(hsb[0] * 360f, 0.95f, 2.5f);
                        }
                        count += recolor(famDir + c.src + "_" + stage + suffix + ".png", dst, t);
                        if (RAIN.containsKey(c.color) && !suffix.equals("_eyes")) {
                            rain(dst, RAIN.get(c.color), (c.color + stage + suffix).hashCode());
                        }
                    }
                }
                count += recolor(famDir + "male_" + c.src + ".png", "textures/models/dragon/" + e.id + "/male_" + c.color + ".png", c.tint);
                count += recolor(famDir + "egg_" + c.src + ".png", "textures/models/dragon/" + e.id + "/egg_" + c.color + ".png", c.tint);
                if (RAIN.containsKey(c.color)) {
                    rain("textures/models/dragon/" + e.id + "/egg_" + c.color + ".png", RAIN.get(c.color), c.color.hashCode());
                    rain("textures/item/" + c.color + "_dragon_egg.png", RAIN.get(c.color), c.color.hashCode() + 1);
                }
                count += recolor("textures/item/dragonegg_" + c.src + ".png", "textures/item/" + c.color + "_dragon_egg.png", c.tint);
                if (STARRY.contains(e.id)) {
                    stars("textures/models/dragon/" + e.id + "/egg_" + c.color + ".png", c.color.hashCode());
                    stars("textures/item/" + c.color + "_dragon_egg.png", c.color.hashCode() + 1);
                }
                count += recolor("textures/item/scales_" + c.src + ".png", "textures/item/" + c.color + "_dragon_scales.png", c.tint);
                if (e.id.equals("twinfang")) {
                    count += twinfang(e, c);
                } else if (PATTERNED.contains(e.id)) {
                    patternColor(e, c);
                }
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
        count += recolor("textures/item/dread_key.png", "textures/item/dread_sigil.png", tint(190, 0.6f, 1.3f));
        count += recolor("textures/item/amphithere_feather.png", "textures/item/sky_feather.png", tint(195, 0.45f, 1.6f));
        count += blackFrost();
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

    /** Paints falling "code rain" streaks (or TV static) over the visible pixels of an already generated texture. */
    static void rain(String dst, int color, long seed) throws IOException {
        Path p = OUT.resolve(dst);
        if (!Files.exists(p)) {
            return;
        }
        BufferedImage img = ImageIO.read(p.toFile());
        Random random = new Random(seed);
        int cr = (color >> 16) & 255, cg = (color >> 8) & 255, cb = color & 255;
        if (color == 0) {
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int argb = img.getRGB(x, y);
                    if ((argb >>> 24) == 0 || random.nextInt(7) != 0) continue;
                    int v = 90 + random.nextInt(166);
                    img.setRGB(x, y, (argb & 0xFF000000) | (v << 16) | (v << 8) | v);
                }
            }
        } else {
            for (int x = 0; x < img.getWidth(); x++) {
                int streaks = random.nextInt(100) < 85 ? 2 + random.nextInt(3) : 0;
                for (int s = 0; s < streaks; s++) {
                    int len = 3 + random.nextInt(9);
                    int start = random.nextInt(Math.max(1, img.getHeight()));
                    for (int k = 0; k < len; k++) {
                        int y = start + k;
                        if (y >= img.getHeight()) break;
                        int argb = img.getRGB(x, y);
                        if ((argb >>> 24) == 0) continue;
                        float f = k == len - 1 ? 1.15f : 0.35f + 0.65f * k / len;
                        float mix = 0.95f;
                        int r = (int) (((argb >> 16) & 255) * (1 - mix) + cr * f * mix);
                        int g = (int) (((argb >> 8) & 255) * (1 - mix) + cg * f * mix);
                        int b = (int) ((argb & 255) * (1 - mix) + cb * f * mix);
                        img.setRGB(x, y, (argb & 0xFF000000) | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b));
                    }
                }
            }
        }
        ImageIO.write(img, "png", p.toFile());
    }

    /** Scatters little white and pale-blue star sparkles (some with a plus-shaped glint) over a generated texture. */
    static void stars(String dst, long seed) throws IOException {
        Path p = OUT.resolve(dst);
        if (!Files.exists(p)) {
            return;
        }
        BufferedImage img = ImageIO.read(p.toFile());
        Random random = new Random(seed);
        int w = img.getWidth(), h = img.getHeight();
        int n = Math.max(3, w * h / 70);
        int[] palette = {0xFFFFFF, 0xDDE8FF, 0xC8D8FF, 0xFFF4D0};
        for (int i = 0; i < n; i++) {
            int x = random.nextInt(w), y = random.nextInt(h);
            if ((img.getRGB(x, y) >>> 24) == 0) continue;
            int c = palette[random.nextInt(palette.length)];
            img.setRGB(x, y, (img.getRGB(x, y) & 0xFF000000) | c);
            if (random.nextInt(6) == 0) {
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int a = img.getRGB(nx, ny);
                    if ((a >>> 24) == 0) continue;
                    int r = (((a >> 16) & 255) + 200) / 2, g = (((a >> 8) & 255) + 215) / 2, b = ((a & 255) + 255) / 2;
                    img.setRGB(nx, ny, (a & 0xFF000000) | (r << 16) | (g << 8) | b);
                }
            }
        }
        ImageIO.write(img, "png", p.toFile());
    }

    // ============================================================================================== patterned skins
    // Ice and Fire's dragon skins follow the model's box UV layout. tools/dragon_uv/<family>.txt (from tools/uvdump.js)
    // lists every cube's texture box, so patterns can be painted per body part and per face: spine (top), belly
    // (bottom), flanks (sides), head, legs and wing membranes. Glowing marks go into the _eyes texture, which the
    // game renders emissive, so they shine in the dark.

    enum Face { TOP, BOTTOM, WEST, FRONT, EAST, BACK }

    /** One face of one body part, in texture pixels. "Along" runs head-to-tail, "across" runs spine-to-belly (sides) or side-to-side (top/bottom). */
    record FR(String part, String group, Face face, int x, int y, int w, int h) {
        boolean upright() { return this.face != Face.TOP && this.face != Face.BOTTOM; }
        int along() { return this.upright() ? this.w : this.h; }
        int across() { return this.upright() ? this.h : this.w; }
        int px(int a, int c) { return this.upright() ? this.x + a : this.x + c; }
        int py(int a, int c) { return this.upright() ? this.y + c : this.y + a; }
        boolean contains(int px, int py) { return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h; }
    }

    static final Map<String, List<FR>> FACES = new HashMap<>();

    static String group(String n) {
        if (n.matches("BodyUpper|BodyLower")) return "trunk";
        if (n.matches("Neck\\d.*")) return "neck";
        if (n.matches("Tail\\d.*|Club|TailFin.*")) return "tail";
        if (n.matches("Head|HeadFront|Jaw")) return "head";
        if (n.matches("Thigh.*|Leg[LR].*|arm[LR]\\d.*")) return "limb";
        if (n.startsWith("membrane")) return "membrane";
        if (n.startsWith("finger")) return "finger";
        return null;
    }

    /** Faces of the patterned body parts for a model family, scaled to a texture of the given width. */
    static List<FR> faces(String family, int texWidth) throws IOException {
        String key = family + texWidth;
        if (FACES.containsKey(key)) return FACES.get(key);
        List<FR> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int s = texWidth / 256;
        for (String line : Files.readAllLines(Path.of("tools", "dragon_uv", family + ".txt"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            String[] p = line.split(" ");
            String g = group(p[0]);
            if (g == null) continue;
            int u = Integer.parseInt(p[2]) * s, v = Integer.parseInt(p[3]) * s;
            int w = Integer.parseInt(p[4]) * s, h = Integer.parseInt(p[5]) * s, d = Integer.parseInt(p[6]) * s;
            if (!seen.add(u + "," + v + "," + w + "," + h + "," + d)) continue; // left/right parts share texels
            out.add(new FR(p[0], g, Face.TOP, u + d, v, w, d));
            out.add(new FR(p[0], g, Face.BOTTOM, u + d + w, v, w, d));
            out.add(new FR(p[0], g, Face.WEST, u, v + d, d, h));
            out.add(new FR(p[0], g, Face.FRONT, u + d, v + d, w, h));
            out.add(new FR(p[0], g, Face.EAST, u + d + w, v + d, d, h));
            out.add(new FR(p[0], g, Face.BACK, u + d + w + d, v + d, w, h));
        }
        FACES.put(key, out);
        return out;
    }

    /** Drawing surface: the skin, its glow (eyes) texture, and an eye mask that patterns never paint over. */
    static final class Canvas {
        final BufferedImage img;
        final BufferedImage glow;
        final boolean[] protect;
        final Random rnd;
        final int w, h;

        Canvas(BufferedImage img, BufferedImage glow, BufferedImage eyes, long seed) {
            this.img = img;
            this.glow = glow;
            this.w = img.getWidth();
            this.h = img.getHeight();
            this.rnd = new Random(seed);
            this.protect = new boolean[this.w * this.h];
            if (eyes != null) {
                for (int y = 0; y < this.h; y++) {
                    for (int x = 0; x < this.w; x++) {
                        if (x < eyes.getWidth() && y < eyes.getHeight() && (eyes.getRGB(x, y) >>> 24) > 0) {
                            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                                int nx = x + dx, ny = y + dy;
                                if (nx >= 0 && ny >= 0 && nx < this.w && ny < this.h) this.protect[ny * this.w + nx] = true;
                            }
                        }
                    }
                }
            }
        }

        boolean ok(int x, int y) {
            return x >= 0 && y >= 0 && x < this.w && y < this.h && (this.img.getRGB(x, y) >>> 24) > 0 && !this.protect[y * this.w + x];
        }

        int get(int x, int y) { return this.img.getRGB(x, y) & 0xFFFFFF; }

        void mix(int x, int y, int rgb, float t) {
            if (!this.ok(x, y)) return;
            int a = this.img.getRGB(x, y) & 0xFF000000;
            this.img.setRGB(x, y, a | lerp(this.img.getRGB(x, y) & 0xFFFFFF, rgb, t));
        }

        void scale(int x, int y, float k) {
            if (!this.ok(x, y)) return;
            int a = this.img.getRGB(x, y) & 0xFF000000;
            this.img.setRGB(x, y, a | mul(this.img.getRGB(x, y) & 0xFFFFFF, k));
        }

        void glow(int x, int y, int rgb) {
            if (this.glow != null && this.ok(x, y)) this.glow.setRGB(x, y, 0xFF000000 | rgb);
        }

        void cut(int x, int y) {
            if (this.ok(x, y)) this.img.setRGB(x, y, 0);
        }
    }

    static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static int mul(int c, float k) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * k)), g = Math.min(255, (int) (((c >> 8) & 255) * k)), b = Math.min(255, (int) ((c & 255) * k));
        return (r << 16) | (g << 8) | b;
    }

    static int average(Canvas cv, List<FR> faces, String group, Face face) {
        long r = 0, g = 0, b = 0, n = 0;
        for (FR f : faces) {
            if (!f.group.equals(group) || f.face != face) continue;
            for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) {
                if (x >= cv.w || y >= cv.h || (cv.img.getRGB(x, y) >>> 24) == 0) continue;
                int c = cv.get(x, y);
                r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255; n++;
            }
        }
        return n == 0 ? 0x808080 : (int) ((r / n) << 16 | (g / n) << 8 | (b / n));
    }

    static boolean body(FR f) { return f.group.equals("trunk") || f.group.equals("neck") || f.group.equals("tail"); }
    static boolean flank(FR f) { return f.face == Face.WEST || f.face == Face.EAST; }

    /** A wandering line (cracks, veins, lightning), clipped to its face. */
    static void walk(Canvas cv, FR f, int len, double angle, double jitter, java.util.function.BiConsumer<Integer, Integer> paint) {
        double x = f.x + cv.rnd.nextInt(Math.max(1, f.w)), y = f.y + cv.rnd.nextInt(Math.max(1, f.h));
        for (int i = 0; i < len; i++) {
            int ix = (int) x, iy = (int) y;
            if (!f.contains(ix, iy)) return;
            paint.accept(ix, iy);
            angle += (cv.rnd.nextDouble() - 0.5) * jitter;
            x += Math.cos(angle);
            y += Math.sin(angle);
        }
    }

    static void dot(Canvas cv, FR f, int cx, int cy, double r, java.util.function.BiConsumer<Integer, Integer> paint) {
        int ir = (int) Math.ceil(r);
        for (int dy = -ir; dy <= ir; dy++) for (int dx = -ir; dx <= ir; dx++) {
            if (dx * dx + dy * dy <= r * r && f.contains(cx + dx, cy + dy)) paint.accept(cx + dx, cy + dy);
        }
    }

    static int area(FR f) { return f.w * f.h; }

    static int rx(Random r, FR f) { return f.x + r.nextInt(Math.max(1, f.w)); }
    static int ry(Random r, FR f) { return f.y + r.nextInt(Math.max(1, f.h)); }

    /** Paints one element's pattern onto a skin (and its glow texture). */
    static void paintPattern(String id, Canvas cv, List<FR> faces) {
        int dorsal = average(cv, faces, "trunk", Face.TOP);
        int belly = average(cv, faces, "trunk", Face.BOTTOM);
        Random r = cv.rnd;
        for (FR f : faces) {
            boolean b = body(f), side = flank(f), top = f.face == Face.TOP, under = f.face == Face.BOTTOM, mem = f.group.equals("membrane");
            boolean limb = f.group.equals("limb"), head = f.group.equals("head");
            int L = f.along(), C = f.across();
            if (L <= 0 || C <= 0) continue;
            // Belly plates for every patterned dragon: lighter segments with thin seams.
            if (b && under) {
                for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                    if (a % 6 == 5) cv.scale(f.px(a, c), f.py(a, c), 0.82f);
                    else if (a % 6 == 0) cv.scale(f.px(a, c), f.py(a, c), 1.08f);
                }
            }
            switch (id) {
                case "blossom" -> {
                    if (((b || limb) && (side || top)) || mem) {
                        int n = area(f) / (mem ? 60 : 45);
                        int petal = lerp(belly, 0xFFD1E6, 0.7f);
                        for (int i = 0; i < n; i++) {
                            int x = rx(r, f), y = ry(r, f);
                            if (!mem && side && (y - f.y) > f.h * 0.75) continue;
                            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (f.contains(x + d[0], y + d[1])) cv.mix(x + d[0], y + d[1], petal, 0.8f);
                            cv.mix(x, y, 0xFFF3D6, 0.9f);
                        }
                    }
                }
                case "tide" -> {
                    if (b && side) {
                        int light = lerp(belly, 0xCFFFF6, 0.55f);
                        double period = 10 + r.nextInt(5), phase = r.nextDouble() * 6.3;
                        for (int band = 0; band < 2; band++) {
                            double mid = C * (0.3 + band * 0.25);
                            for (int a = 0; a < L; a++) {
                                int c = (int) Math.round(mid + Math.sin((a + band * 4) * 2 * Math.PI / period + phase) * C * 0.1);
                                for (int t = 0; t < 2; t++) if (c + t >= 0 && c + t < C) cv.mix(f.px(a, c + t), f.py(a, c + t), light, 0.6f);
                            }
                        }
                    }
                    if (b && top) {
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            int v = (int) Math.abs(c - C / 2);
                            if ((a + v) % 8 == 0) cv.mix(f.px(a, c), f.py(a, c), mul(dorsal, 0.55f), 0.6f);
                        }
                    }
                    if (mem) {
                        for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) {
                            if ((x + y) % 7 == 0) cv.scale(x, y, 0.8f);
                        }
                    }
                }
                case "dune" -> {
                    if ((b || limb) && (side || top)) {
                        int light = lerp(belly, 0xFFF0C8, 0.35f);
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            int phase = a % 10;
                            if (phase < 3 && (!side || c < C * 0.8)) cv.mix(f.px(a, c), f.py(a, c), 0x3B2410, 0.5f);
                            if (top && phase >= 4 && phase <= 8 && Math.abs(c - C / 2.0) + Math.abs(phase - 6) <= C / 3.0) {
                                cv.mix(f.px(a, c), f.py(a, c), light, 0.45f);
                            }
                        }
                    }
                    if (mem) {
                        for (int i = 0; i < area(f) / 220; i++) dot(cv, f, rx(r, f), ry(r, f), 1.5 + r.nextDouble() * 2, (x, y) -> cv.mix(x, y, 0x3B2410, 0.4f));
                    }
                }
                case "cinder" -> {
                    if (((b || limb || head) && (side || top)) || mem) {
                        int n = Math.max(1, area(f) / (mem ? 260 : 70));
                        for (int i = 0; i < n; i++) {
                            walk(cv, f, 5 + r.nextInt(12), r.nextDouble() * 6.3, 1.4, (x, y) -> {
                                cv.mix(x, y, 0xFF8A1E, 0.9f);
                                cv.glow(x, y, 0xFF5A00);
                            });
                        }
                    }
                }
                case "echo" -> {
                    if ((b && (side || top)) || mem) {
                        int n = Math.max(1, area(f) / (mem ? 420 : 140));
                        for (int i = 0; i < n; i++) {
                            int cx = rx(r, f), cy = ry(r, f);
                            double rad = 1.5 + r.nextDouble() * 1.8;
                            dot(cv, f, cx, cy, rad, (x, y) -> {
                                if (Math.hypot(x - cx, y - cy) >= rad - 1.0) {
                                    cv.mix(x, y, 0x2BE3EF, 0.9f);
                                    cv.glow(x, y, 0x18C8D6);
                                } else {
                                    cv.mix(x, y, 0x062428, 0.8f);
                                }
                            });
                        }
                    }
                    if (b && top) {
                        for (int a = 1; a < L; a += 4) {
                            cv.mix(f.px(a, C / 2), f.py(a, C / 2), 0x2BE3EF, 0.9f);
                            cv.glow(f.px(a, C / 2), f.py(a, C / 2), 0x18C8D6);
                        }
                    }
                }
                case "tempest" -> {
                    if (b && side && L >= 6) {
                        int c = (int) (C * 0.3) + r.nextInt(Math.max(1, C / 3));
                        int a = 0;
                        while (a < L) {
                            int step = 2 + r.nextInt(4);
                            int nc = Math.max(1, Math.min(C - 2, c + (r.nextBoolean() ? 1 : -1) * (1 + r.nextInt(3))));
                            for (int k = 0; k <= step && a + k < L; k++) {
                                int cc = c + (nc - c) * k / Math.max(1, step);
                                cv.mix(f.px(a + k, cc), f.py(a + k, cc), 0xF4F8FF, 0.9f);
                                cv.glow(f.px(a + k, cc), f.py(a + k, cc), 0x5E7FC0);
                            }
                            a += step;
                            c = nc;
                        }
                    }
                    if (mem) {
                        for (int i = 0; i < 2; i++) walk(cv, f, 30 + r.nextInt(30), r.nextDouble() * 6.3, 2.2, (x, y) -> cv.mix(x, y, 0xF4F8FF, 0.7f));
                    }
                }
                case "eclipse" -> {
                    if (b && top) {
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            if (Math.abs(c - C / 2.0) < C / 5.0) cv.scale(f.px(a, c), f.py(a, c), 0.55f);
                        }
                    }
                    if ((b && (side || top)) || mem || limb) {
                        int n = area(f) / (mem ? 45 : 80);
                        for (int i = 0; i < n; i++) {
                            int x = rx(r, f), y = ry(r, f);
                            cv.mix(x, y, 0xD8D4F0, 0.95f);
                            if (r.nextInt(3) == 0) cv.glow(x, y, 0x5A4A8A);
                        }
                    }
                }
                case "aurum" -> {
                    if ((b || limb || head) && (side || top)) {
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            int row = a / 4;
                            int cc = (c + (row % 2) * 2) % 4;
                            int ca = a % 4;
                            int x = f.px(a, c), y = f.py(a, c);
                            if (ca == 0 && cc > 0) cv.mix(x, y, 0xFFF0A0, 0.35f);
                            else if (ca == 3 || cc == 0) cv.scale(x, y, 0.78f);
                        }
                        for (int i = 0; i < area(f) / 90; i++) cv.mix(rx(r, f), ry(r, f), 0xFFF8D8, 0.9f);
                    }
                }
                case "starfall" -> {
                    if ((b && (side || top)) || mem || limb || head) {
                        if (b && side) {
                            for (int i = 0; i < Math.max(1, area(f) / 300); i++) {
                                int cx = rx(r, f), cy = ry(r, f);
                                double rad = 2 + r.nextDouble() * 3;
                                int neb = r.nextBoolean() ? 0x9A7BFF : 0x6FA8FF;
                                dot(cv, f, cx, cy, rad, (x, y) -> cv.mix(x, y, neb, 0.28f * (float) (1 - Math.hypot(x - cx, y - cy) / (rad + 0.5))));
                            }
                        }
                        int n = area(f) / (mem ? 40 : 60);
                        int[] stars = {0xFFFFFF, 0xDDE8FF, 0xC8D8FF, 0xFFF4D0};
                        for (int i = 0; i < n; i++) {
                            int x = rx(r, f), y = ry(r, f);
                            int s = stars[r.nextInt(stars.length)];
                            cv.mix(x, y, s, 1f);
                            cv.glow(x, y, mul(s, 0.75f));
                            if (r.nextInt(6) == 0) {
                                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                    if (f.contains(x + d[0], y + d[1])) {
                                        cv.mix(x + d[0], y + d[1], s, 0.5f);
                                        cv.glow(x + d[0], y + d[1], mul(s, 0.3f));
                                    }
                                }
                            }
                        }
                    }
                }
                case "twin_fire" -> {
                    if ((b || head) && side) {
                        // Flame tongues rising from the belly line.
                        for (int a = 0; a < L; a += 3 + r.nextInt(3)) {
                            int height = (int) (C * (0.35 + r.nextDouble() * 0.4));
                            for (int k = 0; k < height; k++) {
                                int c = C - 1 - k;
                                int aa = Math.min(L - 1, Math.max(0, a + (int) Math.round(Math.sin(k * 0.9 + a) * 0.8)));
                                float t = (float) k / Math.max(1, height);
                                cv.mix(f.px(aa, c), f.py(aa, c), lerp(0xFFD34A, 0xFF5A14, t), 0.75f * (1 - t * 0.5f));
                                if (k < height / 2) cv.glow(f.px(aa, c), f.py(aa, c), 0x7A2600);
                            }
                        }
                    }
                    if (b && top) {
                        for (int a = 0; a < L; a++) cv.mix(f.px(a, C / 2), f.py(a, C / 2), 0xFF7A1E, 0.7f);
                    }
                }
                case "twin_frost" -> {
                    if (((b || head) && (side || top)) || mem) {
                        int n = Math.max(1, area(f) / (mem ? 160 : 60));
                        for (int i = 0; i < n; i++) {
                            int x = rx(r, f), y = ry(r, f);
                            boolean diag = r.nextBoolean();
                            for (int k = -1; k <= 1; k++) {
                                int px = x + k, py = diag ? y + k : y;
                                int qx = diag ? x + k : x, qy = diag ? y - k : y + k;
                                if (f.contains(px, py)) { cv.mix(px, py, 0xE6FBFF, 0.85f); cv.glow(px, py, 0x2A6A80); }
                                if (f.contains(qx, qy)) { cv.mix(qx, qy, 0xE6FBFF, 0.85f); cv.glow(qx, qy, 0x2A6A80); }
                            }
                        }
                    }
                    if (b && side) {
                        for (int a = 0; a < L; a++) cv.mix(f.px(a, 0), f.py(a, 0), 0xDDF6FF, 0.6f); // rime along the spine edge
                    }
                }
                default -> {
                }
            }
        }
    }

    /** Elements with patterned skins (Matrix keeps its code rain). */
    static final Set<String> PATTERNED = Set.of("blossom", "tide", "dune", "cinder", "echo", "tempest", "eclipse", "aurum", "starfall");

    /** Paints the plain recolors (base, sleeping, eyes) of one color in place, for every stage. */
    static void patternColor(ElementSpec e, ColorSpec c) throws IOException {
        String famDir = "textures/models/" + e.family + "dragon/";
        for (int stage = 1; stage <= 5; stage++) {
            String base = "textures/models/dragon/" + e.id + "/" + c.color + "_" + stage;
            BufferedImage eyesSrc = readIaf(famDir + c.src + "_" + stage + "_eyes.png");
            BufferedImage glow = readOut(base + "_eyes.png");
            for (String suffix : new String[]{"", "_sleeping"}) {
                BufferedImage img = readOut(base + suffix + ".png");
                Canvas cv = new Canvas(img, suffix.isEmpty() ? glow : null, eyesSrc, (e.id + c.color).hashCode());
                paintPattern(e.id, cv, faces(e.family, img.getWidth()));
                write(img, base + suffix + ".png");
            }
            write(glow, base + "_eyes.png");
        }
    }

    static BufferedImage argb(BufferedImage in) {
        BufferedImage copy = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        copy.getGraphics().drawImage(in, 0, 0, null);
        return copy;
    }

    static BufferedImage readOut(String rel) throws IOException {
        return argb(ImageIO.read(OUT.resolve(rel).toFile()));
    }

    static BufferedImage readIaf(String rel) throws IOException {
        return argb(ImageIO.read(IAF.resolve(rel).toFile()));
    }

    // ---------------------------------------------------------------------------------------------- Black Frost
    /** Black Frost, the undead dragon: rotting hide over exposed ribs and spine, a bare skull, torn wings and glowing frost cracks. */
    static int blackFrost() throws IOException {
        BufferedImage img = readIaf("textures/models/dread/black_frost.png");
        BufferedImage eyes = readIaf("textures/models/dread/black_frost_eyes.png");
        BufferedImage glow = readIaf("textures/models/dread/black_frost_eyes.png");
        Canvas cv = new Canvas(img, glow, eyes, 0xB1ACF205L);
        Random r = cv.rnd;
        List<FR> faces = faces("ice", img.getWidth());
        int bone = 0xD9D3C1, boneShade = 0x9C9584, rot = 0x161B1F, socket = 0x07090B;
        Set<Integer> torn = new HashSet<>();
        Set<String> holed = new HashSet<>();
        for (FR f : faces) {
            int L = f.along(), C = f.across();
            if (L <= 0 || C <= 0) continue;
            boolean side = flank(f);
            switch (f.group) {
                case "trunk" -> {
                    if (side) {
                        // Exposed ribs over dark, rotting hide.
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            int x = f.px(a, c), y = f.py(a, c);
                            cv.mix(x, y, rot, 0.55f);
                            double bend = Math.sin((double) c / C * Math.PI) * 1.2;
                            int ph = (int) Math.floor(a + bend) % 5;
                            if (c > C * 0.12 && c < C * 0.88 && ph < 2) {
                                float edge = (float) Math.abs(c - C / 2.0) / (C / 2f);
                                cv.mix(x, y, lerp(bone, boneShade, edge * 0.8f + (ph == 1 ? 0.25f : 0f)), 0.92f);
                            }
                        }
                        // Frost glowing between the ribs.
                        for (int i = 0; i < Math.max(2, area(f) / 90); i++) {
                            walk(cv, f, 4 + r.nextInt(8), Math.PI / 2 + (r.nextDouble() - 0.5), 0.9, (x, y) -> {
                                if ((cv.get(x, y) & 0xFF) < 0x70) {
                                    cv.mix(x, y, 0x9FE6F5, 0.85f);
                                    cv.glow(x, y, 0x3FA8C8);
                                }
                            });
                        }
                    } else if (f.face == Face.TOP || f.face == Face.BOTTOM) {
                        spine(cv, f, bone, boneShade, rot, f.face == Face.BOTTOM);
                    }
                }
                case "neck", "tail" -> {
                    if (f.face == Face.TOP || f.face == Face.BOTTOM) {
                        spine(cv, f, bone, boneShade, rot, f.face == Face.BOTTOM);
                    } else if (side) {
                        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
                            int x = f.px(a, c), y = f.py(a, c);
                            cv.mix(x, y, rot, 0.45f);
                            if (c == C / 2 || c == C / 2 - 1) cv.mix(x, y, a % 4 == 3 ? boneShade : bone, 0.85f);
                        }
                        for (int i = 0; i < Math.max(1, area(f) / 120); i++) {
                            walk(cv, f, 3 + r.nextInt(6), r.nextDouble() * 6.3, 1.2, (x, y) -> {
                                cv.mix(x, y, 0x9FE6F5, 0.8f);
                                cv.glow(x, y, 0x3FA8C8);
                            });
                        }
                    }
                }
                case "head" -> {
                    // A bare skull: bone over the original shading, cracked.
                    for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) {
                        if (!cv.ok(x, y)) continue;
                        int c = cv.get(x, y);
                        float l = (((c >> 16) & 255) * 0.3f + ((c >> 8) & 255) * 0.59f + (c & 255) * 0.11f) / 255f;
                        cv.mix(x, y, mul(bone, 0.7f + l * 0.6f), 0.85f);
                    }
                    for (int i = 0; i < Math.max(1, area(f) / 70); i++) walk(cv, f, 3 + r.nextInt(5), r.nextDouble() * 6.3, 1.5, (x, y) -> cv.mix(x, y, 0x3A3530, 0.8f));
                }
                case "limb" -> {
                    for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) cv.mix(x, y, rot, 0.4f);
                    if (side || f.face == Face.FRONT) {
                        for (int a = 0; a < L; a++) cv.mix(f.px(a, C / 2), f.py(a, C / 2), bone, 0.7f);
                    }
                }
                case "finger" -> {
                    for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) cv.mix(x, y, bone, 0.6f);
                }
                case "membrane" -> {
                    // Dead, grey-blue skin with dark veins, torn through with holes and ragged edges.
                    // (Several membranes share texels: each pixel is treated once.)
                    for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) {
                        if (!cv.ok(x, y) || !torn.add(y * cv.w + x)) continue;
                        int c = cv.get(x, y);
                        float l = (((c >> 16) & 255) * 0.3f + ((c >> 8) & 255) * 0.59f + (c & 255) * 0.11f) / 255f;
                        cv.img.setRGB(x, y, (cv.img.getRGB(x, y) & 0xFF000000) | mul(0x56646C, 0.6f + l * 0.6f));
                    }
                    for (int i = 0; i < Math.max(2, area(f) / 500); i++) walk(cv, f, 20 + r.nextInt(30), r.nextDouble() * 6.3, 0.5, (x, y) -> cv.mix(x, y, 0x1C2328, 0.7f));
                    if (!holed.add(f.x + "," + f.w + "," + f.face)) break;
                    for (int i = 0; i < Math.max(1, area(f) / 3000); i++) {
                        dot(cv, f, rx(r, f), ry(r, f), 1.5 + r.nextDouble() * 2.5, cv::cut);
                    }
                    for (int pass = 0; pass < 1; pass++) {
                        List<int[]> tear = new ArrayList<>();
                        for (int y = f.y; y < f.y + f.h; y++) for (int x = f.x; x < f.x + f.w; x++) {
                            if (!cv.ok(x, y)) continue;
                            boolean edge = false;
                            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                int nx = x + d[0], ny = y + d[1];
                                if (f.contains(nx, ny) && nx < cv.w && ny < cv.h && (cv.img.getRGB(nx, ny) >>> 24) == 0) edge = true;
                            }
                            if (edge && r.nextInt(5) == 0) tear.add(new int[]{x, y});
                        }
                        for (int[] t : tear) cv.cut(t[0], t[1]);
                    }
                }
                default -> {
                }
            }
        }
        // Dark sockets right around each eye.
        for (int y = 0; y < cv.h; y++) for (int x = 0; x < cv.w; x++) {
            if (!cv.protect[y * cv.w + x] || (eyes.getRGB(x, y) >>> 24) > 0) continue;
            if ((img.getRGB(x, y) >>> 24) > 0) img.setRGB(x, y, (img.getRGB(x, y) & 0xFF000000) | socket);
        }
        write(img, "textures/models/dragon/black_frost/black_frost.png");
        write(glow, "textures/models/dragon/black_frost/black_frost_eyes.png");
        return 2;
    }

    static void spine(Canvas cv, FR f, int bone, int shade, int rot, boolean sternum) {
        int L = f.along(), C = f.across();
        int half = Math.max(1, C / (sternum ? 4 : 3));
        for (int a = 0; a < L; a++) for (int c = 0; c < C; c++) {
            int x = f.px(a, c), y = f.py(a, c);
            cv.mix(x, y, rot, 0.5f);
            if (Math.abs(c - C / 2.0) <= half) {
                int ph = a % 4;
                if (ph != 3) cv.mix(x, y, ph == 0 ? bone : lerp(bone, shade, 0.35f), 0.9f);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------- Twinfang
    /** Frost-side tints for Twinfang's colors (the fire side is the color's own tint). */
    static final Map<String, Tint> TWIN_FROST = Map.of(
        "solstice", tint(212, 0.75f, 1.15f), "equinox", tint(182, 0.6f, 1.45f),
        "ashrime", tint(200, 0.12f, 2.3f), "aurora", tint(272, 0.55f, 1.25f));
    static final Tint TWIN_FIRE_EYES = tint(28, 1.0f, 1.6f);
    static final Tint TWIN_FROST_EYES = tint(190, 0.9f, 1.8f);

    /** Recolors an Ice and Fire texture in memory. */
    static BufferedImage recolorImage(String src, Tint t) throws IOException {
        Path tmpDir = Files.createTempDirectory("texgen");
        Path keep = OUT;
        try {
            OUT = tmpDir;
            recolor(src, "t.png", t);
            return readOut("t.png");
        } finally {
            OUT = keep;
            Files.deleteIfExists(tmpDir.resolve("t.png"));
            Files.deleteIfExists(tmpDir);
        }
    }

    /**
     * Twinfang skins: the body is split down the middle, fire on its left half and frost on its right; each of the two
     * heads gets a whole skin (fire in the main texture, frost in the _frost texture); the wings fade from fire at the
     * shoulder to frost at the tip.
     */
    static int twinfang(ElementSpec e, ColorSpec c) throws IOException {
        String famDir = "textures/models/" + e.family + "dragon/";
        String dir = "textures/models/dragon/" + e.id + "/";
        Tint frostTint = TWIN_FROST.get(c.color);
        int count = 0;
        for (int stage = 1; stage <= 5; stage++) {
            BufferedImage eyesSrc = readIaf(famDir + c.src + "_" + stage + "_eyes.png");
            BufferedImage fireGlow = recolorImage(famDir + c.src + "_" + stage + "_eyes.png", TWIN_FIRE_EYES);
            BufferedImage frostGlow = recolorImage(famDir + c.src + "_" + stage + "_eyes.png", TWIN_FROST_EYES);
            for (String suffix : new String[]{"", "_sleeping"}) {
                BufferedImage fire = recolorImage(famDir + c.src + "_" + stage + suffix + ".png", c.tint);
                BufferedImage frost = recolorImage(famDir + c.src + "_" + stage + suffix + ".png", frostTint);
                List<FR> faces = faces(e.family, fire.getWidth());
                long seed = (e.id + c.color).hashCode();
                paintPattern("twin_fire", new Canvas(fire, suffix.isEmpty() ? fireGlow : null, eyesSrc, seed), faces);
                paintPattern("twin_frost", new Canvas(frost, suffix.isEmpty() ? frostGlow : null, eyesSrc, seed + 1), faces);
                BufferedImage body = argb(fire);
                for (FR f : faces) {
                    boolean split = f.group.equals("trunk") || f.group.equals("tail");
                    for (int y = f.y; y < f.y + f.h && y < body.getHeight(); y++) for (int x = f.x; x < f.x + f.w && x < body.getWidth(); x++) {
                        boolean frostHalf = split && switch (f.face) {
                            case EAST -> true;
                            case TOP, BOTTOM, FRONT -> x - f.x >= f.w / 2;
                            case BACK -> x - f.x < f.w / 2;
                            default -> false;
                        };
                        if (frostHalf) {
                            body.setRGB(x, y, frost.getRGB(x, y));
                        } else if (f.group.equals("membrane") && (fire.getRGB(x, y) >>> 24) > 0) {
                            float t = (float) (x - f.x) / Math.max(1, f.w);
                            body.setRGB(x, y, (fire.getRGB(x, y) & 0xFF000000) | lerp(fire.getRGB(x, y) & 0xFFFFFF, frost.getRGB(x, y) & 0xFFFFFF, t));
                        }
                    }
                }
                write(body, dir + c.color + "_" + stage + suffix + ".png");
                write(frost, dir + c.color + "_" + stage + suffix + "_frost.png");
                count += 2;
            }
            write(fireGlow, dir + c.color + "_" + stage + "_eyes.png");
            write(frostGlow, dir + c.color + "_" + stage + "_eyes_frost.png");
            count += 2;
        }
        // The male overlay for the frost head, and two-tone eggs.
        count += recolor(famDir + "male_" + c.src + ".png", dir + "male_" + c.color + "_frost.png", frostTint);
        for (String[] egg : new String[][]{{famDir + "egg_" + c.src + ".png", dir + "egg_" + c.color + ".png"},
            {"textures/item/dragonegg_" + c.src + ".png", "textures/item/" + c.color + "_dragon_egg.png"}}) {
            BufferedImage fire = recolorImage(egg[0], c.tint);
            BufferedImage frost = recolorImage(egg[0], frostTint);
            for (int y = 0; y < fire.getHeight(); y++) for (int x = fire.getWidth() / 2; x < fire.getWidth(); x++) fire.setRGB(x, y, frost.getRGB(x, y));
            write(fire, egg[1]);
        }
        return count;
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
        // Glitched: green pixel noise in a black square
        BufferedImage glitched = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        g = glitched.createGraphics();
        g.setColor(new Color(0x101410));
        g.fillRect(2, 2, 14, 14);
        Random noise = new Random(7);
        for (int i = 0; i < 40; i++) {
            g.setColor(noise.nextBoolean() ? new Color(0x33FF66) : new Color(0x0E8A3A));
            g.fillRect(2 + noise.nextInt(13), 2 + noise.nextInt(13), 2, 1);
        }
        g.dispose();
        write(glitched, "textures/mob_effect/glitched.png");
    }

    static void write(BufferedImage img, String dst) throws IOException {
        Path o = OUT.resolve(dst);
        Files.createDirectories(o.getParent());
        ImageIO.write(img, "png", o.toFile());
    }
}
