package com.iafexpansion.client;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

/**
 * Twinfang's two heads. The renderer hides the model's single neck while the body renders; this layer then draws the
 * neck (with the head, jaw and horns on it) twice, spread apart and angled outward: the fire head with the normal skin
 * and the frost head with the frost skin. Both copies follow the neck's animation, so they bite, roar and breathe together.
 */
public class TwinHeadsLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    /** Sideways offset of each neck from the middle, in model pixels. */
    static final float SPREAD = 2.3F;
    /** Outward yaw of each neck, in radians. */
    static final float SPLAY = 0.30F;

    private final ElementDragonRenderer renderer;

    public TwinHeadsLayer(ElementDragonRenderer renderer) {
        super(renderer);
        this.renderer = renderer;
    }

    static AdvancedModelBox neck(AdvancedEntityModel<?> model) {
        return model instanceof TabulaModel tabula ? tabula.getCube("Neck1") : null;
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light, EntityDragonBase dragon,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        AdvancedEntityModel<EntityDragonBase> model = this.getParentModel();
        if (!(model instanceof TabulaModel tabula) || dragon.isInvisible()) {
            return;
        }
        AdvancedModelBox body = tabula.getCube("BodyUpper");
        AdvancedModelBox neck = tabula.getCube("Neck1");
        if (body == null || neck == null) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(dragon, 0.0F);
        ResourceLocation armor = armorTexture(dragon);
        float baseX = neck.rotationPointX;
        float baseYaw = neck.rotateAngleY;
        neck.showModel = true;
        try {
            for (int side = -1; side <= 1; side += 2) {
                boolean frost = side > 0;
                neck.rotationPointX = baseX + side * SPREAD;
                neck.rotateAngleY = baseYaw - side * SPLAY;
                pose.pushPose();
                body.translateAndRotate(pose);
                ResourceLocation skin = frost ? this.renderer.getFrostTexture(dragon) : this.renderer.getTextureLocation(dragon);
                neck.render(pose, buffer.getBuffer(model.renderType(skin)), light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
                if (dragon.shouldRenderEyes()) {
                    neck.render(pose, buffer.getBuffer(RenderType.eyes(this.renderer.getEyesTexture(dragon, frost))), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                }
                if (armor != null) {
                    neck.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(armor)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                }
                pose.popPose();
            }
        } finally {
            neck.rotationPointX = baseX;
            neck.rotateAngleY = baseYaw;
            neck.showModel = false; // the renderer shows it again once the whole dragon is drawn
        }
    }

    /** The layered armor texture Ice and Fire's armor layer registered for this dragon this frame, if it wears any. */
    private static ResourceLocation armorTexture(EntityDragonBase dragon) {
        String key = dragon.dragonType.getName() + "_" + dragon.getArmorOrdinal(dragon.getItemBySlot(EquipmentSlot.HEAD)) + "_"
            + dragon.getArmorOrdinal(dragon.getItemBySlot(EquipmentSlot.CHEST)) + "_" + dragon.getArmorOrdinal(dragon.getItemBySlot(EquipmentSlot.LEGS))
            + "_" + dragon.getArmorOrdinal(dragon.getItemBySlot(EquipmentSlot.FEET));
        if (key.equals(dragon.dragonType.getName() + "_0_0_0_0")) {
            return null;
        }
        ResourceLocation location = new ResourceLocation("iceandfiredragon_armor_" + key);
        return Minecraft.getInstance().getTextureManager().getTexture(location, null) != null ? location : null;
    }
}
