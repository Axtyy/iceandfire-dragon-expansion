package com.iafexpansion.client;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.iceandfire.client.render.entity.RenderDragonBase;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonEyes;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonRider;
import com.github.alexthe666.iceandfire.client.texture.ArrayLayeredTexture;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.iafexpansion.entity.ElementDragonHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ice and Fire's dragon renderer with the expansion's textures, eyes, and element visual quirks. */
public class ElementDragonRenderer extends RenderDragonBase {
    private final DragonElement element;
    private final Map<String, ResourceLocation> textureCache = new HashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    public ElementDragonRenderer(EntityRendererProvider.Context context, AdvancedEntityModel model, DragonElement element) {
        super(context, model, element.family.ordinal());
        this.element = element;
        this.layers.removeIf(layer -> layer instanceof LayerDragonEyes || layer instanceof LayerDragonRider);
        this.addLayer(new ElementEyesLayer(this, element));
        // The Dread Queen rides Black Frost instead of being carried as prey.
        this.addLayer(new LayerDragonRider(this, element == DragonElement.BLACK_FROST));
        if (element == DragonElement.TWINFANG) {
            this.addLayer(new TwinHeadsLayer(this));
        }
        this.addLayer(new DragonPartsLayer(this, element));
    }

    public static String familyFolder(DragonElement element) {
        return switch (element.family) {
            case FIRE -> "firedragon/fire";
            case ICE -> "icedragon/ice";
            case LIGHTNING -> "lightningdragon/lightning";
        };
    }

    @NotNull
    @Override
    public ResourceLocation getTextureLocation(EntityDragonBase dragon) {
        return this.texture(dragon, false);
    }

    /** Twinfang's frost head skin. */
    public ResourceLocation getFrostTexture(EntityDragonBase dragon) {
        return this.texture(dragon, true);
    }

    /** The glowing-eyes texture (Twinfang's frost head has its own). */
    public ResourceLocation getEyesTexture(EntityDragonBase dragon, boolean frost) {
        int stage = Math.max(1, Math.min(5, dragon.getDragonStage()));
        String color = this.element.color(dragon.getVariant());
        return this.textureCache.computeIfAbsent("eyes" + color + stage + frost, k -> new ResourceLocation(IafExpansion.MODID,
            "textures/models/dragon/" + this.element.id() + "/" + color + "_" + stage + "_eyes" + (frost ? "_frost" : "") + ".png"));
    }

    private ResourceLocation texture(EntityDragonBase dragon, boolean frost) {
        int stage = Math.max(1, Math.min(5, dragon.getDragonStage()));
        boolean skeleton = dragon.isModelDead() && dragon.getDeathStage() >= dragon.getAgeInDays() / 5 / 2;
        boolean sleepy = dragon.isModelDead() || dragon.isSleeping() || dragon.isBlinking();
        String color = this.element.color(dragon.getVariant());
        String key = color + stage + skeleton + sleepy + dragon.isMale() + (frost ? "frost" : "");
        ResourceLocation cached = this.textureCache.get(key);
        if (cached != null) {
            return cached;
        }
        String base;
        if (skeleton) {
            base = "iceandfire:textures/models/" + familyFolder(this.element) + "_skeleton_" + stage + ".png";
        } else if (this.element == DragonElement.BLACK_FROST) {
            base = IafExpansion.MODID + ":textures/models/dragon/black_frost/black_frost.png";
        } else {
            base = IafExpansion.MODID + ":textures/models/dragon/" + this.element.id() + "/" + color + "_" + stage + (sleepy ? "_sleeping" : "") + (frost ? "_frost" : "") + ".png";
        }
        List<String> layers = new ArrayList<>();
        layers.add(base);
        if (dragon.isMale() && !skeleton && this.element != DragonElement.BLACK_FROST) {
            layers.add(IafExpansion.MODID + ":textures/models/dragon/" + this.element.id() + "/male_" + color + (frost ? "_frost" : "") + ".png");
        }
        ResourceLocation location = new ResourceLocation(IafExpansion.MODID, "dragon_texture/" + this.element.id() + "/" + key.toLowerCase());
        Minecraft.getInstance().getTextureManager().register(location, new ArrayLayeredTexture(layers));
        this.textureCache.put(key, location);
        return location;
    }

    /** Eclipse dragons fade to a translucent shadow in the dark (their eyes still glow). */
    @Override
    protected boolean isBodyVisible(@NotNull EntityDragonBase dragon) {
        if (this.element == DragonElement.ECLIPSE && !dragon.isModelDead()
            && dragon.level().getMaxLocalRawBrightness(dragon.blockPosition().above()) <= 5) {
            return false;
        }
        return super.isBodyVisible(dragon);
    }

    @Override
    public void render(@NotNull EntityDragonBase dragon, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light) {
        // Sleeping Dune dragons lie half buried in the sand.
        boolean buried = this.element == DragonElement.DUNE && dragon.isSleeping() && !dragon.isTame() && ElementDragonHelper.isOnSand(dragon);
        if (buried) {
            pose.pushPose();
            pose.translate(0.0, -dragon.getRenderSize() * 0.12, 0.0);
        }
        // Twinfang: hide the single neck while the body renders; TwinHeadsLayer draws two.
        com.github.alexthe666.citadel.client.model.AdvancedModelBox neck = this.element == DragonElement.TWINFANG ? TwinHeadsLayer.neck(this.getModel()) : null;
        if (neck != null) {
            neck.showModel = false;
        }
        try {
            super.render(dragon, yaw, partialTicks, pose, buffer, light);
        } finally {
            if (neck != null) {
                neck.showModel = true; // the model is shared with every other fire dragon
            }
        }
        if (buried) {
            pose.popPose();
        }
    }
}
