package com.iafexpansion.client;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.iceandfire.client.model.ICustomStatueModel;
import com.github.alexthe666.iceandfire.client.model.ModelDragonEgg;
import com.github.alexthe666.iceandfire.client.model.ModelDreadQueen;
import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerGenericGlowing;
import com.github.alexthe666.iceandfire.entity.EntityDreadQueen;
import com.iafexpansion.IafExpansion;
import com.iafexpansion.element.ElementBreath;
import com.iafexpansion.entity.ElementCharge;
import com.iafexpansion.entity.ElementEgg;
import com.iafexpansion.entity.GoldStatue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/** Small renderers: eggs, breath projectiles, gold statues and the Dread Queen. */
public final class SimpleRenderers {
    private SimpleRenderers() {
    }

    /** Ice and Fire's egg model, wobbling while the hatching conditions are met. */
    public static class EggModel extends ModelDragonEgg<ElementEgg> {
        @Override
        public void setupAnim(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            this.resetToDefaultPose();
            this.Egg1.setPos(0.0F, 19.6F, 0.0F);
            this.Egg4.setPos(0.0F, -0.9F, 0.0F);
            if (entity instanceof ElementEgg egg && egg.isWarm()) {
                this.walk(this.Egg1, 0.3F, 0.3F, true, 1.0F, 0.0F, ageInTicks, 1.0F);
                this.flap(this.Egg1, 0.3F, 0.3F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
            }
        }
    }

    public static class EggRenderer extends net.minecraft.client.renderer.entity.LivingEntityRenderer<ElementEgg, EggModel> {
        public EggRenderer(EntityRendererProvider.Context context) {
            super(context, new EggModel(), 0.3F);
        }

        @Override
        protected boolean shouldShowName(@NotNull ElementEgg entity) {
            return entity.shouldShowName() && entity.hasCustomName();
        }

        @NotNull
        @Override
        public ResourceLocation getTextureLocation(ElementEgg egg) {
            return new ResourceLocation(IafExpansion.MODID, "textures/models/dragon/" + egg.getElement().id() + "/egg_" + egg.getElement().color(egg.getVariant()) + ".png");
        }
    }

    /** Renders the breath charge as a spinning block, like Ice and Fire's fire charge. */
    public static class ChargeRenderer extends EntityRenderer<ElementCharge> {
        public ChargeRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @NotNull
        @Override
        public ResourceLocation getTextureLocation(@NotNull ElementCharge entity) {
            return TextureAtlas.LOCATION_BLOCKS;
        }

        @Override
        public void render(@NotNull ElementCharge entity, float yaw, float partialTicks, PoseStack pose, @NotNull MultiBufferSource buffer, int light) {
            pose.pushPose();
            pose.translate(0.0, 0.5, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTicks) * 12.0F));
            pose.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ElementBreath.chargeBlock(entity.getElement()), pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Draws the trapped creature's model with a gold texture (simplified from Ice and Fire's stone statue renderer). */
    public static class GoldStatueRenderer extends EntityRenderer<GoldStatue> {
        private static final ResourceLocation GOLD = new ResourceLocation("minecraft", "textures/block/gold_block.png");
        private final Map<String, EntityModel<?>> models = new HashMap<>();
        private final Map<String, Entity> fakes = new HashMap<>();

        public GoldStatueRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @NotNull
        @Override
        public ResourceLocation getTextureLocation(@NotNull GoldStatue entity) {
            return GOLD;
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        @Override
        public void render(@NotNull GoldStatue statue, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffer, int light) {
            String key = statue.getTrappedEntityTypeString();
            EntityModel model = this.models.computeIfAbsent(key, k -> {
                EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(statue.getTrappedEntityType());
                return renderer instanceof RenderLayerParent<?, ?> parent ? parent.getModel() : null;
            });
            if (model == null) {
                return;
            }
            Entity fake = this.fakes.computeIfAbsent(key, k -> {
                Entity built = statue.getTrappedEntityType().create(Minecraft.getInstance().level);
                if (built != null) {
                    try {
                        built.load(statue.getTrappedTag());
                    } catch (Exception ignored) {
                        // Render with defaults when the saved data does not load.
                    }
                }
                return built;
            });
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(GOLD));
            pose.pushPose();
            float scale = statue.getTrappedScale() < 0.01F ? 1.0F : statue.getTrappedScale();
            pose.scale(scale, scale, scale);
            pose.translate(0.0F, 1.5F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.mulPose(Axis.YP.rotationDegrees(statue.getYRot()));
            model.young = statue.isBaby();
            if (model instanceof AdvancedEntityModel advanced) {
                advanced.resetToDefaultPose();
            } else if (fake != null) {
                model.setupAnim(fake, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F);
            }
            if (model instanceof ICustomStatueModel custom && fake != null) {
                custom.renderStatue(pose, consumer, light, fake);
            } else {
                model.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 0.95F, 0.6F, 1.0F);
            }
            pose.popPose();
        }
    }

    /** Ice and Fire has the Dread Queen's model and textures but no renderer; this is a straightforward one. */
    public static class DreadQueenRenderer extends MobRenderer<EntityDreadQueen, ModelDreadQueen> {
        private static final ResourceLocation TEXTURE = new ResourceLocation("iceandfire", "textures/models/dread/dread_queen.png");
        private static final ResourceLocation EYES = new ResourceLocation("iceandfire", "textures/models/dread/dread_queen_eyes.png");

        public DreadQueenRenderer(EntityRendererProvider.Context context) {
            super(context, new ModelDreadQueen(0.0F), 0.6F);
            this.addLayer(new LayerGenericGlowing<>(this, EYES));
            this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        }

        @NotNull
        @Override
        public ResourceLocation getTextureLocation(@NotNull EntityDreadQueen entity) {
            return TEXTURE;
        }
    }
}
