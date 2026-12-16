package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.UndeadServantModel;
import com.aetherium.arcana.entity.UndeadServantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class UndeadServantRenderer extends MobRenderer<UndeadServantEntity, UndeadServantModel> {

    private static final ResourceLocation TEXTURE = AetheriumMod.id("textures/entity/undead_servant.png");
    private static final RenderType GLOW_LAYER = RenderType.eyes(AetheriumMod.id("textures/entity/undead_servant_glow.png"));

    public UndeadServantRenderer(EntityRendererProvider.Context context) {
        super(context, new UndeadServantModel(context.bakeLayer(UndeadServantModel.LAYER_LOCATION)), 0.52f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW_LAYER;
            }
        });
    }

    @Override
    protected void scale(UndeadServantEntity entity, PoseStack poseStack, float partialTick) {
        float s = entity.getVisualScale();
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(UndeadServantEntity entity) {
        return TEXTURE;
    }
}
