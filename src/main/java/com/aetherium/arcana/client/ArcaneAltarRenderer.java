package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.MagicSchool;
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

public class ArcaneAltarRenderer implements BlockEntityRenderer<ArcaneAltarBlockEntity> {

    public ArcaneAltarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ArcaneAltarBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack grimoire = be.getGrimoire();
        boolean hasGrimoire = !grimoire.isEmpty();

        MagicSchool school = hasGrimoire ? GrimoireItem.getData(grimoire).getSchool() : MagicSchool.NONE;
        // Планируем шейдерный рунический круг Алтаря в безопасный проход AFTER_PARTICLES
        VfxEngine.queueAltarAura(be.getBlockPos(), hasGrimoire, school.getR(), school.getG(), school.getB());

        if (!hasGrimoire) return;

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = gameTime + partialTick;
        float bob = (float) Math.sin(t * 0.08f) * 0.10f;

        poseStack.pushPose();
        poseStack.translate(0.5, 1.18 + bob, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(t * 2.2f));
        poseStack.mulPose(Axis.XP.rotationDegrees(18.0f));
        poseStack.scale(0.82f, 0.82f, 0.82f);

        Minecraft.getInstance().getItemRenderer().renderStatic(
                grimoire,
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
