package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneForgeBlockEntity;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class ArcaneForgeRenderer implements BlockEntityRenderer<ArcaneForgeBlockEntity> {

    public ArcaneForgeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ArcaneForgeBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        // Тёплая золотисто-аметистовая шейдерная печать Арканной Кузни
        VfxEngine.queueAltarAura(be.getBlockPos(), true, 1.00f, 0.78f, 0.28f);

        ItemStack showcase = be.getDisplayArtifact();
        if (showcase.isEmpty()) return;

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = gameTime + partialTick;
        float bob = (float) Math.sin(t * 0.085f) * 0.09f;

        poseStack.pushPose();
        poseStack.translate(0.5, 1.24 + bob, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 2.4f));
        poseStack.scale(0.88f, 0.88f, 0.88f);

        // ItemDisplayContext.GROUND использует 3D-модель из separate_transforms!
        Minecraft.getInstance().getItemRenderer().renderStatic(
                showcase,
                ItemDisplayContext.GROUND,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                be.getLevel(),
                0
        );
        poseStack.popPose();
    }
}
