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

public class SolarSeraphArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("solar_seraph_armor"), "main");

    private final ModelPart haloRing;
    private final ModelPart wingLeft;
    private final ModelPart wingRight;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart hipScroll;
    private final ModelPart tasselL;
    private final ModelPart tasselR;

    public SolarSeraphArmorModel(ModelPart root) {
        super(root);
        this.haloRing = this.head.getChild("halo_ring");
        this.wingLeft = this.body.getChild("wing_left");
        this.wingRight = this.body.getChild("wing_right");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.hipScroll = this.body.getChild("hip_scroll");
        this.tasselL = this.leftArm.getChild("tassel_l");
        this.tasselR = this.rightArm.getChild("tassel_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. ВЕНЕЦ СЕРАФИМА: золотая диадема + 2-пёрышковые височные крылья + ТОНКИЙ 12-СЕГМЕНТНЫЙ НИМБ!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.2F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.22F))
                        .texOffs(8, 13).addBox(-2.0F, -9.2F, -5.15F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.10F))
                        .texOffs(0, 13).addBox(-1.0F, -8.7F, -5.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        // Височные золотые крылышки (по 2 пёрышка с каждой стороны!)
        head.addOrReplaceChild("twing_l1", CubeListBuilder.create()
                        .texOffs(72, 56).addBox(0.0F, -2.0F, 0.0F, 0.8F, 2.0F, 4.4F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(4.55F, -6.8F, -1.2F, 0.34F, 0.34F, 0.0F));
        head.addOrReplaceChild("twing_l2", CubeListBuilder.create()
                        .texOffs(72, 56).addBox(0.0F, -1.5F, 0.0F, 0.8F, 1.6F, 3.4F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(4.55F, -5.6F, -0.4F, 0.05F, 0.28F, 0.0F));
        head.addOrReplaceChild("twing_r1", CubeListBuilder.create()
                        .texOffs(72, 56).mirror().addBox(-0.8F, -2.0F, 0.0F, 0.8F, 2.0F, 4.4F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-4.55F, -6.8F, -1.2F, 0.34F, -0.34F, 0.0F));
        head.addOrReplaceChild("twing_r2", CubeListBuilder.create()
                        .texOffs(72, 56).mirror().addBox(-0.8F, -1.5F, 0.0F, 0.8F, 1.6F, 3.4F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-4.55F, -5.6F, -0.4F, 0.05F, -0.28F, 0.0F));

        // Изящный тонкий 12-сегментный сомкнутый Золотой Нимб с чередующимися длинными/короткими лучами!
        PartDefinition halo = head.addOrReplaceChild("halo_ring", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -6.6F, 5.2F, 0.14F, 0.0F, 0.0F));
        float hr = 6.2F;
        for (int i = 0; i < 12; i++) {
            float ang = i * ((float) Math.PI / 6.0F);
            float sx = Mth.sin(ang) * hr;
            float sy = -Mth.cos(ang) * hr;
            halo.addOrReplaceChild("hs" + i, CubeListBuilder.create()
                            .texOffs(78, 21).addBox(-1.8F, -0.42F, -0.35F, 3.6F, 0.84F, 0.7F, new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(sx, sy, 0.0F, 0.0F, 0.0F, ang));
            if (i % 2 == 0) {
                float rayLen = (i % 4 == 0) ? 2.8F : 1.7F;
                halo.addOrReplaceChild("hray" + i, CubeListBuilder.create()
                                .texOffs(20, 13).addBox(-0.42F, -rayLen, -0.3F, 0.84F, rayLen, 0.6F, new CubeDeformation(-0.08F)),
                        PartPose.offsetAndRotation(sx * 1.05F, sy * 1.05F, 0.0F, 0.0F, 0.0F, ang));
            }
        }

        // 2. МАНТИЯ СЕРАФИМА + ЗОЛОТЫЕ ФЛАКОНЫ СВЕТА + СВИТОК + СКУЛЬПТУРНЫЕ 10-ПЕРЬЕВЫЕ КРЫЛЬЯ!
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.25F))
                        .texOffs(68, 21).addBox(-1.6F, 1.4F, -3.15F, 3.2F, 3.2F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(0, 13).addBox(-1.0F, 2.0F, -3.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.20F))
                        .texOffs(78, 21).addBox(-1.5F, 9.2F, -3.18F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.06F))
                        .texOffs(88, 21).addBox(-3.5F, 10.2F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F))
                        .texOffs(94, 21).addBox(-2.1F, 10.5F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hip_scroll", CubeListBuilder.create()
                        .texOffs(100, 21).addBox(-1.4F, 0.0F, -0.9F, 2.8F, 3.8F, 1.8F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.3F, 10.2F, -2.5F, 0.08F, -0.20F, -0.10F));

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 21).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.35F, -0.26F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(54, 21).addBox(-0.5F, -4.0F, -2.5F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.65F, 0.5F, 0.35F, -0.10F, 0.22F, 0.28F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(54, 21).mirror().addBox(-0.5F, -4.0F, -2.5F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.65F, 0.5F, 0.35F, -0.10F, -0.22F, -0.28F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(22, 40).addBox(-5.8F, 0.0F, 0.0F, 11.6F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.14F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(50, 40).addBox(-6.8F, 0.0F, 0.0F, 13.6F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // СКУЛЬПТУРНЫЕ 5-ПЕРЬЕВЫЕ КРЫЛЬЯ СВЕТА (золотая дуга-основа + 5 веерных сужающихся перьев на каждом крыле!)
        PartDefinition wL = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
                        .texOffs(78, 21).addBox(-0.3F, -1.2F, 0.0F, 0.9F, 1.8F, 4.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.0F, 2.4F, 3.0F, 0.14F, 0.54F, 0.12F));
        float[] fPitch = {0.42F, 0.18F, -0.08F, -0.34F, -0.60F};
        float[] fLen   = {10.5F, 9.6F, 8.4F, 6.8F, 5.2F};
        float[] fYOff  = {-1.6F, -0.2F, 1.1F, 2.3F, 3.4F};
        for (int i = 0; i < 5; i++) {
            boolean primary = i < 3;
            wL.addOrReplaceChild("wl_f" + i, CubeListBuilder.create()
                            .texOffs(primary ? 48 : 72, 56).addBox(0.0F, -1.2F, 0.0F, 0.85F, 2.4F, fLen[i], new CubeDeformation(-0.10F)),
                    PartPose.offsetAndRotation(0.12F * i, fYOff[i], 0.8F + i * 0.35F, fPitch[i], 0.04F * i, 0.0F));
        }

        PartDefinition wR = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
                        .texOffs(78, 21).mirror().addBox(-0.6F, -1.2F, 0.0F, 0.9F, 1.8F, 4.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.0F, 2.4F, 3.0F, 0.14F, -0.54F, -0.12F));
        for (int i = 0; i < 5; i++) {
            boolean primary = i < 3;
            wR.addOrReplaceChild("wr_f" + i, CubeListBuilder.create()
                            .texOffs(primary ? 48 : 72, 56).mirror().addBox(-0.85F, -1.2F, 0.0F, 0.85F, 2.4F, fLen[i], new CubeDeformation(-0.10F)),
                    PartPose.offsetAndRotation(-0.12F * i, fYOff[i], 0.8F + i * 0.35F, fPitch[i], -0.04F * i, 0.0F));
        }

        // 3. ЗОЛОТЫЕ НАПЛЕЧНИКИ С КАЧАЮЩИМИСЯ КИСТЯМИ И РУКАВА
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(82, 40).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(108, 40).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));
        rArm.addOrReplaceChild("tassel_r", CubeListBuilder.create()
                        .texOffs(30, 13).addBox(-0.6F, 0.0F, -0.4F, 1.2F, 3.4F, 0.8F, new CubeDeformation(-0.15F)),
                PartPose.offset(-3.8F, 1.6F, 0.0F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 56).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(82, 40).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(108, 40).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));
        lArm.addOrReplaceChild("tassel_l", CubeListBuilder.create()
                        .texOffs(30, 13).mirror().addBox(-0.6F, 0.0F, -0.4F, 1.2F, 3.4F, 0.8F, new CubeDeformation(-0.15F)),
                PartPose.offset(3.8F, 1.6F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        boolean air = !entity.onGround();

        if (slot == EquipmentSlot.HEAD) {
            this.haloRing.zRot = t * 0.65f;
        } else if (slot == EquipmentSlot.CHEST) {
            float flap = air ? Mth.sin(t * 8.5f) * 0.32f : Mth.sin(t * 2.2f + entity.getId()) * (0.06f + move * 0.12f);
            float spread = (air ? 0.88f : (0.54f + move * 0.18f)) + flap;
            this.wingLeft.yRot = spread;
            this.wingRight.yRot = -spread;

            float windA = Mth.sin(t * 2.5f + entity.getId()) * (0.04f + move * 0.05f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.45f + (air ? 0.40f : 0f) + windA, 0.08f, 1.15f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.25f, -0.15f, 0.65f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);

            float tSw = Mth.sin(t * 3.8f + entity.getId()) * (0.08f + move * 0.18f);
            this.tasselL.zRot = -0.10f + tSw;
            this.tasselR.zRot = 0.10f + tSw;
            this.hipScroll.zRot = -0.10f + tSw * 0.6f;
        }
    }
}
