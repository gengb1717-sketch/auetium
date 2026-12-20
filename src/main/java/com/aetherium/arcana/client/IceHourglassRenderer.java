package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.entity.IceHourglassEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class IceHourglassRenderer extends EntityRenderer<IceHourglassEntity> {

    private static final ResourceLocation DUMMY_TEX = AetheriumMod.id("textures/item/frost_heart_relic.png");

    public IceHourglassRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(IceHourglassEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        double x = Mth.lerp(partialTick, entity.xo, entity.getX());
        double y = Mth.lerp(partialTick, entity.yo, entity.getY());
        double z = Mth.lerp(partialTick, entity.zo, entity.getZ());
        float hpFrac = Mth.clamp(entity.getHealth() / IceHourglassEntity.HOURGLASS_MAX_HP, 0.0f, 1.0f);
        float timeFrac = Mth.clamp((float) entity.getLifeTicks() / (float) entity.getMaxLife(), 0.0f, 1.0f);
        float shake = Math.min(1.0f, entity.getHitFlash() / 8.0f);
        VfxEngine.queueIceHourglass(new Vec3(x, y, z), hpFrac, timeFrac, shake, 1.55f, 4.45f);
    }

    @Override
    protected boolean shouldShowName(IceHourglassEntity entity) {
        return entity.hasCustomName();
    }

    @Override
    public ResourceLocation getTextureLocation(IceHourglassEntity entity) {
        return DUMMY_TEX;
    }
}
