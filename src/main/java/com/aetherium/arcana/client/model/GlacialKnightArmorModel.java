package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * 3D-модель 2-частного комплекта «Ледниковый Архимаг» (Капюшон Вечной Зимы + Шуба-Мантия, 128x128 UV):
 * - Капюшон: тёплый зимний капюшон с открытым лицом, пышной белой меховой опушкой по краю
 *   и короной из 3 гранёных кристаллов ледникового льда на лбу!
 * - Шуба-Мантия: массивный пышный белый меховой воротник-накидка, ледяные наплечники,
 *   меховые манжеты, тяжёлые распашные зимние полы и 2-сегментный зимний плащ с ледяным блеском!
 */
public class GlacialKnightArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("glacial_knight_armor"), "main");

    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart iceGemL;
    private final ModelPart iceGemR;
    private final ModelPart frostVialL;
    private final ModelPart frostVialR;

    public GlacialKnightArmorModel(ModelPart root) {
        super(root);
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.iceGemL = this.head.getChild("ice_gem_l");
        this.iceGemR = this.head.getChild("ice_gem_r");
        this.frostVialL = this.body.getChild("frost_vial_l");
        this.frostVialR = this.body.getChild("frost_vial_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. КАПЮШОН ВЕЧНОЙ ЗИМЫ (открытое лицо! Белая меховая опушка + 3 изящных кристалла льда на лбу!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 2.4F, 9.0F, new CubeDeformation(0.32F))
                        .texOffs(0, 0).addBox(-4.5F, -6.5F, 1.5F, 9.0F, 6.8F, 3.4F, new CubeDeformation(0.28F))
                        // Пышная белая меховая опушка, обрамляющая лицо!
                        .texOffs(22, 52).addBox(-4.8F, -8.8F, -5.0F, 9.6F, 1.8F, 1.6F, new CubeDeformation(0.12F))
                        .texOffs(56, 20).addBox(3.5F, -7.0F, -4.5F, 1.6F, 6.8F, 6.4F, new CubeDeformation(0.18F))
                        .texOffs(56, 20).mirror().addBox(-5.1F, -7.0F, -4.5F, 1.6F, 6.8F, 6.4F, new CubeDeformation(0.18F))
                        // Центральный ледяной кристалл-тиара
                        .texOffs(96, 14).addBox(-1.5F, -10.8F, -5.2F, 3.0F, 3.2F, 1.2F, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        head.addOrReplaceChild("ice_gem_l", CubeListBuilder.create()
                        .texOffs(106, 14).addBox(-1.0F, -3.6F, -0.6F, 2.0F, 3.6F, 1.2F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(3.0F, -8.5F, -4.8F, 0.10F, 0.0F, 0.28F));
        head.addOrReplaceChild("ice_gem_r", CubeListBuilder.create()
                        .texOffs(106, 14).mirror().addBox(-1.0F, -3.6F, -0.6F, 2.0F, 3.6F, 1.2F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-3.0F, -8.5F, -4.8F, 0.10F, 0.0F, -0.28F));

        // 2. ШУБА-МАНТИЯ ЛЕДНИКОВОГО АРХИМАГА (пышный белый меховой воротник + зимний плащ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.30F))
                        .texOffs(86, 20).addBox(-1.5F, 1.6F, -3.20F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.05F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.20F, 4.0F, 2.6F, 1.4F, new CubeDeformation(-0.08F))
                        // Пышный белый меховой воротник-накидка поверх плеч!
                        .texOffs(30, 20).addBox(-5.4F, -1.6F, -3.4F, 10.8F, 3.2F, 6.8F, new CubeDeformation(0.24F)),
                PartPose.ZERO);

        body.addOrReplaceChild("frost_vial_l", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(3.2F, 10.6F, -2.75F));
        body.addOrReplaceChild("frost_vial_r", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(-3.2F, 10.6F, -2.75F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(96, 22).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.20F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(96, 22).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.20F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(28, 39).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. ЗИМНИЕ РУКАВА С ПЫШНЫМИ БЕЛЫМИ МЕХОВЫМИ МАНЖЕТАМИ И НАПЛЕЧНИКАМИ
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 52).addBox(-4.0F, 5.8F, -3.0F, 6.0F, 3.2F, 6.0F, new CubeDeformation(0.10F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 52).mirror().addBox(-2.0F, 5.8F, -3.0F, 6.0F, 3.2F, 6.0F, new CubeDeformation(0.10F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(60, 39).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float gt = (System.currentTimeMillis() % 120000L) / 1000.0f;
        if (slot == EquipmentSlot.HEAD) {
            this.iceGemL.y = -8.5f + Mth.sin(gt * 3.0f + entity.getId()) * 0.45f;
            this.iceGemR.y = -8.5f + Mth.sin(gt * 3.0f + 2.2f + entity.getId()) * 0.45f;
        } else if (slot == EquipmentSlot.CHEST) {
            float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
            float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
            float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
            float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
            float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);

            float windA = Mth.sin(t * 2.4f + entity.getId()) * (0.04f + move * 0.05f);
            float windB = Mth.sin(t * 3.4f - 1.0f + entity.getId()) * (0.055f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.48f + fallLift * 0.50f + windA, 0.08f, 1.22f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.26f + windB, -0.16f, 0.68f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);
            float fSw = Mth.sin(gt * 3.8f + entity.getId()) * (0.06f + move * 0.16f);
            this.frostVialL.zRot = -fSw;
            this.frostVialR.zRot = fSw;
        }
    }
}
