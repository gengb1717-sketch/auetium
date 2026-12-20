package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.FrostDragonModel;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.entity.FrostDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class FrostDragonRenderer extends MobRenderer<FrostDragonEntity, FrostDragonModel> {

    private static final ResourceLocation TEX = AetheriumMod.id("textures/entity/frost_dragon.png");
    private static final ResourceLocation GLOW_TEX = AetheriumMod.id("textures/entity/frost_dragon_glow.png");

    public FrostDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new FrostDragonModel(context.bakeLayer(FrostDragonModel.LAYER_LOCATION)), 2.2f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return RenderType.eyes(GLOW_TEX);
            }
        });
    }

    @Override
    protected void scale(FrostDragonEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(1.85f, 1.85f, 1.85f);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(FrostDragonEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(TEX);
    }

    @Override
    public void render(FrostDragonEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        if (entity.isBreathing()) {
            Vec3 mouth = entity.getMouthPosition(partialTicks);
            Vec3 target = entity.getBreathTarget();
            float fade = Math.min(1.0f, entity.getBreathTicks() / 8.0f);
            VfxEngine.queueFrostDragonBreath(mouth, target, fade);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FrostDragonEntity entity) {
        return TEX;
    }
}
