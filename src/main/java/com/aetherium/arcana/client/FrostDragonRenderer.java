package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.entity.FrostDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Рендерер полностью НЕВИДИМОГО существа Ледяного Дракона (v0.43.0):
 * - Никаких кубических ModelPart! Всё тело, крылья, голова, рога, ауры и дыхание
 *   рисуются исключительно процедурной 3D-геометрией и кастомными GLSL-шейдерами в VfxEngine.
 * - Сама сущность хранит хитбокс, посадку верхом (ПКМ), полёт и атаку дыханием.
 */
public class FrostDragonRenderer extends EntityRenderer<FrostDragonEntity> {

    private static final ResourceLocation DUMMY_TEX = AetheriumMod.id("textures/entity/frost_dragon.png");

    public FrostDragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0f;
    }

    @Override
    public boolean shouldRender(FrostDragonEntity entity, Frustum camera, double camX, double camY, double camZ) {
        // Не отсекаем огромного 20-блокового дракона фрустумом, пока он в пределах 170 блоков
        return entity.distanceToSqr(camX, camY, camZ) < 28900.0;
    }

    @Override
    public void render(FrostDragonEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        double x = Mth.lerp(partialTicks, entity.xo, entity.getX());
        double y = Mth.lerp(partialTicks, entity.yo, entity.getY());
        double z = Mth.lerp(partialTicks, entity.zo, entity.getZ());

        float yaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float pitch = Mth.rotLerp(partialTicks, entity.xRotO, entity.getXRot());
        float yawDelta = Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO);

        float age = entity.tickCount + partialTicks;
        float appear = Math.min(1.0f, age / 16.0f);
        float appearEase = 1.0f - (1.0f - appear) * (1.0f - appear) * (1.0f - appear);
        float lifeLeft = entity.getLifeTicks() - partialTicks;
        float fade = lifeLeft < 20.0f ? Math.max(0.0f, lifeLeft / 20.0f) : 1.0f;
        float env = appearEase * fade;

        float speed = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        int breathTicks = entity.getBreathTicks();
        Vec3 breathTarget = entity.getBreathTarget();

        VfxEngine.queueFrostDragon(entity.getId(), new Vec3(x, y, z), yaw, pitch, yawDelta,
                age, env, fade, speed, breathTicks, breathTarget);
    }

    @Override
    protected boolean shouldShowName(FrostDragonEntity entity) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(FrostDragonEntity entity) {
        return DUMMY_TEX;
    }
}
