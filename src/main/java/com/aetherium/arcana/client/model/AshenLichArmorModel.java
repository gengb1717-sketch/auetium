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
 * 3D-модель 2-частного комплекта «Повелитель Смерти» (Корона + Мантия, 128x128 UV):
 * - Корона Повелителя Смерти: величественная 5-зубцовая готическая обсидианово-костяная корона
 *   (открытое лицо!), сияющий пепельный кристалл во лбу и 2 качающиеся височные цепи по бокам!
 * - Мантия Повелителя Смерти: высокий распахнутый воротник, многослойные костяные наплечники,
 *   рёберная вышивка на груди с кристаллом души, 2 качающихся флакона душ на поясе,
 *   распашные полы и 2-сегментный рваный теневой плащ с живой физикой!
 */
public class AshenLichArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("ashen_lich_armor"), "main");

    private final ModelPart chainLeft;
    private final ModelPart chainRight;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart vialLeft;
    private final ModelPart vialRight;

    public AshenLichArmorModel(ModelPart root) {
        super(root);
        this.chainLeft = this.head.getChild("chain_left");
        this.chainRight = this.head.getChild("chain_right");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.vialLeft = this.body.getChild("vial_left");
        this.vialRight = this.body.getChild("vial_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. КОРОНА ПОВЕЛИТЕЛЯ СМЕРТИ (5 готических зубцов + сияющий кристалл + 2 качающиеся височные цепи!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Основной обсидианово-костяной обруч короны
                        .texOffs(60, 39).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 2.2F, 9.0F, new CubeDeformation(0.28F))
                        // Сияющий кристалл душ в центре лба
                        .texOffs(96, 14).addBox(-1.5F, -9.8F, -5.25F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);

        // 5 высоких точёных зубцов Короны Лича!
        head.addOrReplaceChild("spire_mid", CubeListBuilder.create()
                        .texOffs(106, 14).addBox(-1.0F, -5.6F, -0.8F, 2.0F, 5.6F, 1.6F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -8.8F, -4.4F, 0.14F, 0.0F, 0.0F));
        head.addOrReplaceChild("spire_fl", CubeListBuilder.create()
                        .texOffs(106, 14).addBox(-0.85F, -4.4F, -0.7F, 1.7F, 4.4F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(3.0F, -8.6F, -3.6F, 0.10F, 0.25F, 0.22F));
        head.addOrReplaceChild("spire_fr", CubeListBuilder.create()
                        .texOffs(106, 14).mirror().addBox(-0.85F, -4.4F, -0.7F, 1.7F, 4.4F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-3.0F, -8.6F, -3.6F, 0.10F, -0.25F, -0.22F));
        head.addOrReplaceChild("spire_bl", CubeListBuilder.create()
                        .texOffs(106, 14).addBox(-0.85F, -4.8F, -0.7F, 1.7F, 4.8F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(4.2F, -8.5F, 1.4F, -0.28F, 0.0F, 0.36F));
        head.addOrReplaceChild("spire_br", CubeListBuilder.create()
                        .texOffs(106, 14).mirror().addBox(-0.85F, -4.8F, -0.7F, 1.7F, 4.8F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-4.2F, -8.5F, 1.4F, -0.28F, 0.0F, -0.36F));

        // 2 изящные качающиеся височные цепи по бокам лица!
        head.addOrReplaceChild("chain_left", CubeListBuilder.create()
                        .texOffs(72, 20).addBox(-0.45F, 0.0F, -0.45F, 0.9F, 4.8F, 0.9F, new CubeDeformation(-0.10F))
                        .texOffs(96, 14).addBox(-0.75F, 4.4F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.20F)),
                PartPose.offset(4.65F, -6.8F, -1.6F));
        head.addOrReplaceChild("chain_right", CubeListBuilder.create()
                        .texOffs(72, 20).mirror().addBox(-0.45F, 0.0F, -0.45F, 0.9F, 4.8F, 0.9F, new CubeDeformation(-0.10F))
                        .texOffs(96, 14).addBox(-0.75F, 4.4F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.20F)),
                PartPose.offset(-4.65F, -6.8F, -1.6F));

        // 2. МАНТИЯ ПОВЕЛИТЕЛЯ СМЕРТИ (рёберная вышивка, высокий воротник, 2 качающихся флакона душ, 2-сегментный рваный плащ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.26F))
                        .texOffs(86, 20).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.15F, 4.0F, 2.4F, 1.4F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("vial_left", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(3.2F, 10.6F, -2.75F));
        body.addOrReplaceChild("vial_right", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(-3.2F, 10.6F, -2.75F));

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 20).addBox(-5.0F, -4.4F, 0.0F, 10.0F, 4.4F, 1.4F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.3F, -0.34F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-0.6F, -4.4F, -2.5F, 1.4F, 4.4F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.6F, 0.5F, 0.3F, -0.10F, 0.22F, 0.32F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(56, 20).mirror().addBox(-0.8F, -4.4F, -2.5F, 1.4F, 4.4F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.6F, 0.5F, 0.3F, -0.10F, -0.22F, -0.32F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(96, 22).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(96, 22).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(28, 39).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. МНОГОСЛОЙНЫЕ КОСТЯНЫЕ НАПЛЕЧНИКИ И ШИРОКИЕ РУКАВА
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.18F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(86, 39).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.10F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(60, 39).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.18F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(86, 39).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.10F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);
        float crouch = entity.isCrouching() ? 0.22f : 0.0f;

        if (slot == EquipmentSlot.HEAD) {
            float sway = Mth.sin(t * 3.8f + entity.getId()) * (0.08f + move * 0.16f);
            this.chainLeft.zRot = -0.06f + sway;
            this.chainRight.zRot = 0.06f + sway;
            this.chainLeft.xRot = move * 0.24f;
            this.chainRight.xRot = move * 0.24f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.7f + entity.getId()) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.8f - 1.1f + entity.getId()) * (0.06f + move * 0.09f);
            this.capeUpper.xRot = Mth.clamp(0.14f + crouch + move * 0.54f + fallLift * 0.55f + windA, 0.08f, 1.28f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.30f + fallLift * 0.28f + windB, -0.18f, 0.74f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);
            this.skirtLeft.zRot = -0.08f - move * 0.08f;
            this.skirtRight.zRot = 0.08f + move * 0.08f;

            float vialSw = Mth.sin(t * 4.2f + entity.getId()) * (0.06f + move * 0.18f);
            this.vialLeft.zRot = -vialSw;
            this.vialRight.zRot = vialSw;
            this.vialLeft.xRot = -0.08f - move * 0.14f;
            this.vialRight.xRot = -0.08f - move * 0.14f;
        }
    }
}
