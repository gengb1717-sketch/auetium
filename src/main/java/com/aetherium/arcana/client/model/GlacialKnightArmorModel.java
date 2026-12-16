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

public class GlacialKnightArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("glacial_knight_armor"), "main");

    private final ModelPart hoodTail;
    private final ModelPart iceMid;
    private final ModelPart iceL1;
    private final ModelPart iceR1;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart hipLantern;

    public GlacialKnightArmorModel(ModelPart root) {
        super(root);
        this.hoodTail = this.head.getChild("hood_tail");
        this.iceMid = this.head.getChild("ice_mid");
        this.iceL1 = this.head.getChild("ice_l1");
        this.iceR1 = this.head.getChild("ice_r1");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.hipLantern = this.body.getChild("hip_lantern");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. КАПЮШОН ВЕЧНОЙ ЗИМЫ (открытое лицо! Пышная белая меховая опушка + свисающий хвост + 5 кристаллов льда!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Бархатный сапфировый капюшон (верх + затылок + бока)
                        .texOffs(96, 4).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 2.4F, 9.0F, new CubeDeformation(0.28F))
                        .texOffs(96, 4).addBox(-4.5F, -6.6F, 1.4F, 9.0F, 6.8F, 3.5F, new CubeDeformation(0.24F))
                        // Пышная белая меховая опушка вокруг лица!
                        .texOffs(30, 21).addBox(-4.8F, -8.9F, -5.0F, 9.6F, 1.8F, 1.5F, new CubeDeformation(0.14F))
                        .texOffs(54, 21).addBox(3.6F, -7.2F, -4.6F, 1.5F, 7.0F, 6.4F, new CubeDeformation(0.18F))
                        .texOffs(54, 21).mirror().addBox(-5.1F, -7.2F, -4.6F, 1.5F, 7.0F, 6.4F, new CubeDeformation(0.18F))
                        // Серебряная оправа тиары на лбу
                        .texOffs(8, 13).addBox(-2.0F, -9.4F, -5.2F, 4.0F, 2.4F, 1.0F, new CubeDeformation(-0.10F)),
                PartPose.ZERO);

        head.addOrReplaceChild("hood_tail", CubeListBuilder.create()
                        .texOffs(96, 4).addBox(-2.8F, -2.5F, 0.0F, 5.6F, 4.8F, 5.0F, new CubeDeformation(-0.10F))
                        .texOffs(90, 56).addBox(-1.6F, -0.5F, 4.2F, 3.2F, 2.8F, 2.2F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -6.8F, 4.2F, -0.34F, 0.0F, 0.0F));

        // 5 тонких гранёных парящих кристаллов ледникового льда над тиарой!
        head.addOrReplaceChild("ice_mid", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.85F, -4.4F, -0.6F, 1.7F, 4.4F, 1.2F, new CubeDeformation(-0.12F))
                        .texOffs(0, 13).addBox(-0.55F, -5.8F, -0.45F, 1.1F, 1.8F, 0.9F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -9.2F, -4.9F, 0.10F, 0.0F, 0.0F));
        head.addOrReplaceChild("ice_l1", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.7F, -3.5F, -0.55F, 1.4F, 3.5F, 1.1F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(2.6F, -8.8F, -4.4F, 0.08F, 0.20F, 0.24F));
        head.addOrReplaceChild("ice_r1", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.7F, -3.5F, -0.55F, 1.4F, 3.5F, 1.1F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(-2.6F, -8.8F, -4.4F, 0.08F, -0.20F, -0.24F));
        head.addOrReplaceChild("ice_l2", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.6F, -2.8F, -0.5F, 1.2F, 2.8F, 1.0F, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(4.4F, -8.5F, -2.4F, -0.10F, 0.10F, 0.40F));
        head.addOrReplaceChild("ice_r2", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.6F, -2.8F, -0.5F, 1.2F, 2.8F, 1.0F, new CubeDeformation(-0.16F)),
                PartPose.offsetAndRotation(-4.4F, -8.5F, -2.4F, -0.10F, -0.10F, -0.40F));

        // 2. ШУБА-МАНТИЯ ЛЕДНИКОВОГО АРХИМАГА (пышная многослойная меховая накидка, брошь-снежинка, флаконы, зимний плащ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.28F))
                        // Пышная меховая горжетка-накидка поверх плеч и спины!
                        .texOffs(90, 56).addBox(-5.4F, -1.6F, -3.4F, 10.8F, 3.0F, 6.8F, new CubeDeformation(0.22F))
                        .texOffs(68, 21).addBox(-1.6F, 1.8F, -3.22F, 3.2F, 3.2F, 1.0F, new CubeDeformation(0.04F))
                        .texOffs(0, 13).addBox(-1.0F, 2.4F, -3.62F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.20F))
                        .texOffs(78, 21).addBox(-1.5F, 9.2F, -3.22F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.06F))
                        .texOffs(88, 21).addBox(-3.5F, 10.2F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
                        .texOffs(94, 21).addBox(-2.1F, 10.5F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hip_lantern", CubeListBuilder.create()
                        .texOffs(100, 21).addBox(-1.4F, 0.0F, -0.9F, 2.8F, 3.8F, 1.8F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.3F, 10.2F, -2.5F, 0.08F, -0.20F, -0.10F));

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 21).addBox(-5.0F, -3.8F, 0.0F, 10.0F, 3.8F, 1.4F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, 0.3F, 2.4F, -0.26F, 0.0F, 0.0F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(22, 40).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(50, 40).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. ЗИМНИЕ РУКАВА С ПЫШНЫМИ МЕХОВЫМИ МАНЖЕТАМИ + КРИСТАЛЬНЫМИ ГРЕБНЯМИ НА ПЛЕЧАХ!
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 7.8F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 56).addBox(-4.0F, 5.8F, -3.0F, 6.0F, 3.2F, 6.0F, new CubeDeformation(0.10F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(82, 40).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));
        rArm.addOrReplaceChild("p_r_ice", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.6F, -3.4F, -0.6F, 1.2F, 3.4F, 1.2F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(-3.5F, -2.2F, 0.0F, 0.0F, 0.0F, -0.45F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 56).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 7.8F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 56).mirror().addBox(-2.0F, 5.8F, -3.0F, 6.0F, 3.2F, 6.0F, new CubeDeformation(0.10F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(82, 40).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));
        lArm.addOrReplaceChild("p_l_ice", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.6F, -3.4F, -0.6F, 1.2F, 3.4F, 1.2F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(3.5F, -2.2F, 0.0F, 0.0F, 0.0F, 0.45F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);

        if (slot == EquipmentSlot.HEAD) {
            this.hoodTail.xRot = -0.34f - move * 0.22f + Mth.sin(t * 2.4f) * 0.04f;
            this.iceMid.y = -9.2f + Mth.sin(t * 2.8f + entity.getId()) * 0.35f;
            this.iceL1.y = -8.8f + Mth.sin(t * 2.8f + 1.8f + entity.getId()) * 0.35f;
            this.iceR1.y = -8.8f + Mth.sin(t * 2.8f + 3.6f + entity.getId()) * 0.35f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.4f + entity.getId()) * (0.04f + move * 0.05f);
            float windB = Mth.sin(t * 3.4f - 1.0f + entity.getId()) * (0.055f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.48f + fallLift * 0.50f + windA, 0.08f, 1.22f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.26f + windB, -0.16f, 0.68f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);

            this.hipLantern.zRot = -0.10f + Mth.sin(t * 3.6f + entity.getId()) * (0.06f + move * 0.16f);
        }
    }
}
