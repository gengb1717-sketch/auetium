package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.ShadowReaperModel;
import com.aetherium.arcana.entity.ShadowReaperEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class ShadowReaperRenderer extends MobRenderer<ShadowReaperEntity, ShadowReaperModel> {

    private static final ResourceLocation TEXTURE = AetheriumMod.id("textures/entity/shadow_reaper.png");
    private static final RenderType GLOW_LAYER = RenderType.eyes(AetheriumMod.id("textures/entity/shadow_reaper_glow.png"));

    public ShadowReaperRenderer(EntityRendererProvider.Context context) {
        super(context, new ShadowReaperModel(context.bakeLayer(ShadowReaperModel.LAYER_LOCATION)), 0.72f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW_LAYER;
            }
        });
    }

    @Override
    protected void scale(ShadowReaperEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.28f, 1.28f, 1.28f);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadowReaperEntity entity) {
        return TEXTURE;
    }
}
