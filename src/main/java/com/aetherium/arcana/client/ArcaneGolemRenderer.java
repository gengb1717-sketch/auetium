package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.ArcaneGolemModel;
import com.aetherium.arcana.entity.ArcaneGolemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Настоящий рендерер 3D-Голема:
 * - Твёрдая освещённая 3D-броня + тень на земле
 * - Светящийся в темноте EyesLayer для глаз, реактора в груди, дула пушки и рун на щите!
 */
public class ArcaneGolemRenderer extends MobRenderer<ArcaneGolemEntity, ArcaneGolemModel> {

    private static final ResourceLocation TEXTURE = AetheriumMod.id("textures/entity/arcane_golem.png");
    private static final RenderType GLOW_LAYER = RenderType.eyes(AetheriumMod.id("textures/entity/arcane_golem_glow.png"));

    public ArcaneGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new ArcaneGolemModel(context.bakeLayer(ArcaneGolemModel.LAYER_LOCATION)), 0.72f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW_LAYER;
            }
        });
    }

    @Override
    protected void scale(ArcaneGolemEntity entity, PoseStack poseStack, float partialTick) {
        float s = entity.getVisualScale();
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneGolemEntity entity) {
        return TEXTURE;
    }
}
