package com.iafexpansion.client;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.DragonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/** Glowing eyes, using the recolored eye textures (the eye texture is transparent apart from the eyes). */
public class ElementEyesLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    private final DragonElement element;
    private final Map<String, ResourceLocation> cache = new HashMap<>();

    public ElementEyesLayer(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent, DragonElement element) {
        super(parent);
        this.element = element;
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light, EntityDragonBase dragon,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!dragon.shouldRenderEyes()) {
            return;
        }
        ResourceLocation texture;
        if (this.element == DragonElement.BLACK_FROST) {
            texture = new ResourceLocation(IafExpansion.MODID, "textures/models/dragon/black_frost/black_frost_eyes.png");
        } else {
            int stage = Math.max(1, Math.min(5, dragon.getDragonStage()));
            String color = this.element.color(dragon.getVariant());
            texture = this.cache.computeIfAbsent(color + stage, k -> new ResourceLocation(IafExpansion.MODID,
                "textures/models/dragon/" + this.element.id() + "/" + color + "_" + stage + "_eyes.png"));
        }
        this.getParentModel().renderToBuffer(pose, buffer.getBuffer(RenderType.eyes(texture)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
