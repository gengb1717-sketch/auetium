package com.aetherium.arcana.client;

import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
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

public class AwakeningAltarRenderer implements BlockEntityRenderer<AwakeningAltarBlockEntity> {
    public AwakeningAltarRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(AwakeningAltarBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack grimoire = be.getGrimoire();
        ItemStack relic = be.getRelic();
        boolean hasGrim = !grimoire.isEmpty();
        boolean hasRelic = !relic.isEmpty();
        MagicSchool sch = hasGrim ? GrimoireItem.getData(grimoire).getSchool() : MagicSchool.NONE;
        boolean isIceMode = (sch == MagicSchool.ICE || sch == MagicSchool.ICE_AWAKENED || relic.is(com.aetherium.arcana.registry.ModItems.FROST_HEART_RELIC.get()));
        boolean isFireMode = (sch == MagicSchool.FIRE || sch == MagicSchool.FIRE_AWAKENED || relic.is(com.aetherium.arcana.registry.ModItems.PHOENIX_FEATHER_RELIC.get()));
        boolean isGravMode = (sch == MagicSchool.GRAVITY || sch == MagicSchool.GRAVITY_AWAKENED || relic.is(com.aetherium.arcana.registry.ModItems.SINGULARITY_CORE_RELIC.get()));
        boolean goldenReady = (hasRelic || sch.isAwakenedForm()) && !isIceMode && !isFireMode && !isGravMode;
        VfxEngine.queueAltarAura(be.getBlockPos(), hasGrim || hasRelic,
                isIceMode ? 0.42f : (isFireMode ? 1.00f : (isGravMode ? 0.78f : (goldenReady ? 1.00f : 0.68f))),
                isIceMode ? 0.94f : (isFireMode ? 0.36f : (isGravMode ? 0.34f : (goldenReady ? 0.88f : 0.86f))),
                isIceMode ? 1.00f : (isFireMode ? 0.08f : (isGravMode ? 1.00f : (goldenReady ? 0.36f : 1.00f))));

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = gameTime + partialTick;

        if (hasGrim) {
            float bob = (float) Math.sin(t * 0.08f) * 0.11f;
            poseStack.pushPose();
            poseStack.translate(0.5, 1.32 + bob, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * 2.5f));
            poseStack.mulPose(Axis.XP.rotationDegrees(16.0f));
            poseStack.scale(0.86f, 0.86f, 0.86f);
            Minecraft.getInstance().getItemRenderer().renderStatic(grimoire, ItemDisplayContext.GROUND,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, be.getLevel(), 0);
            poseStack.popPose();
        }
        if (hasRelic) {
            double ang = t * 0.065;
            double ox = hasGrim ? Math.cos(ang) * 0.48 : 0.0;
            double oz = hasGrim ? Math.sin(ang) * 0.48 : 0.0;
            float bobR = (float) Math.sin(t * 0.11f + 1.5f) * 0.09f;
            poseStack.pushPose();
            poseStack.translate(0.5 + ox, 1.56 + bobR, 0.5 + oz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-t * 3.8f));
            poseStack.scale(0.68f, 0.68f, 0.68f);
            Minecraft.getInstance().getItemRenderer().renderStatic(relic, ItemDisplayContext.GROUND,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, be.getLevel(), 0);
            poseStack.popPose();
        }
    }
}
