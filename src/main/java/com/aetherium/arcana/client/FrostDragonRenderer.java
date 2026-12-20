package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.FrostDragonModel;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.entity.FrostDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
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
    private int lastSparkTick = -1;

    public FrostDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new FrostDragonModel(context.bakeLayer(FrostDragonModel.LAYER_LOCATION)), 2.6f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return RenderType.eyes(GLOW_TEX);
            }
        });
    }

    @Override
    protected void scale(FrostDragonEntity entity, PoseStack poseStack, float partialTickTime) {
        float age = entity.tickCount + partialTickTime;
        float appear = Math.min(1.0f, age / 14.0f);
        float ease = 1.0f - (1.0f - appear) * (1.0f - appear);
        float sc = 2.05f * (0.25f + 0.75f * ease);
        poseStack.scale(sc, sc, sc);
    }

    @Nullable
    @Override
    protected RenderType getRenderType(FrostDragonEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(TEX);
    }

    @Override
    public void render(FrostDragonEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        // Держим светлый кристальный блеск даже снизу и ночью (брюхо больше не темнеет в грязно-серый!)
        int brightLight = LightTexture.pack(
                Math.max(13, LightTexture.block(packedLight)),
                Math.max(13, LightTexture.sky(packedLight))
        );
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, brightLight);

        // Нежные морозные искры, осыпающиеся с огромных крыльев дракона
        if (entity.isAlive() && entity.tickCount % 3 == 0 && entity.tickCount != this.lastSparkTick) {
            this.lastSparkTick = entity.tickCount;
            float yawRad = (float) Math.toRadians(entity.yBodyRot);
            double rx = Math.cos(yawRad);
            double rz = Math.sin(yawRad);
            double sgn = (entity.tickCount % 6 == 0) ? 1.0 : -1.0;
            double span = 2.8 + (entity.tickCount % 5) * 0.9;
            Vec3 wp = entity.position().add(rx * sgn * span, 2.2 + Math.sin(entity.tickCount * 0.18) * 1.1, rz * sgn * span);
            VfxEngine.spawnEmber(wp, new Vec3(0, -0.05, 0), 0.14f, 22, 0.88f, 0.98f, 1.00f);
        }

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
