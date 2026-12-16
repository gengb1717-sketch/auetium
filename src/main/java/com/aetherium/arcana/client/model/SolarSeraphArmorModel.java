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
 * 3D-модель 2-частного комплекта «Солнечный Серафим» (Венец + Мантия с Крыльями, 128x128 UV):
 * - Венец: золотая диадема с лазурным солнцем и ЦЕЛЬНЫЙ сомкнутый 8-гранный золотой Нимб за головой!
 * - Мантия: бело-золотое одеяние с высоким воротником, золотыми наплечниками, широкими рукавами,
 *   распашными полами, шёлковым плащом и парой изящных анимированных 3D-Крыльев Света!
 */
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
    private final ModelPart charmLeft;
    private final ModelPart charmRight;

    public SolarSeraphArmorModel(ModelPart root) {
        super(root);
        this.haloRing = this.head.getChild("halo_ring");
        this.wingLeft = this.body.getChild("wing_left");
        this.wingRight = this.body.getChild("wing_right");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.charmLeft = this.body.getChild("charm_left");
        this.charmRight = this.body.getChild("charm_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. ВЕНЕЦ СОЛНЕЧНОГО СЕРАФИМА + ЦЕЛЬНЫЙ 8-ГРАННЫЙ ЗОЛОТОЙ НИМБ!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-4.5F, -8.1F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.22F))
                        .texOffs(96, 14).addBox(-1.5F, -9.2F, -5.2F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);

        // Цельный замкнутый 8-гранный золотой нимб за головой (все 8 сегментов идеально стыкуются в кольцо!)
        PartDefinition halo = head.addOrReplaceChild("halo_ring", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -6.4F, 5.4F, 0.14F, 0.0F, 0.0F));
        float r = 6.2F;
        for (int i = 0; i < 8; i++) {
            float ang = i * ((float) Math.PI / 4.0F);
            float sx = Mth.sin(ang) * r;
            float sy = -Mth.cos(ang) * r;
            halo.addOrReplaceChild("halo_s" + i, CubeListBuilder.create()
                            .texOffs(72, 20).addBox(-2.8F, -0.65F, -0.5F, 5.6F, 1.3F, 1.0F, new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(sx, sy, 0.0F, 0.0F, 0.0F, ang));
            if (i % 2 == 0) {
                halo.addOrReplaceChild("halo_ray" + i, CubeListBuilder.create()
                                .texOffs(106, 14).addBox(-0.65F, -3.2F, -0.4F, 1.3F, 2.8F, 0.8F, new CubeDeformation(-0.1F)),
                        PartPose.offsetAndRotation(sx * 1.08F, sy * 1.08F, 0.0F, 0.0F, 0.0F, ang));
            }
        }

        // 2. МАНТИЯ СЕРАФИМА + ШЁЛКОВЫЙ ПЛАЩ + 3D-КРЫЛЬЯ СВЕТА!
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.26F))
                        .texOffs(86, 20).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.15F, 4.0F, 2.6F, 1.4F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("charm_left", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.0F, 1.6F, new CubeDeformation(-0.08F)),
                PartPose.offset(3.2F, 10.6F, -2.75F));
        body.addOrReplaceChild("charm_right", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.0F, 1.6F, new CubeDeformation(-0.08F)),
                PartPose.offset(-3.2F, 10.6F, -2.75F));

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 20).addBox(-5.0F, -3.8F, 0.0F, 10.0F, 3.8F, 1.4F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.3F, -0.26F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-0.6F, -3.8F, -2.5F, 1.4F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.6F, 0.5F, 0.3F, -0.10F, 0.22F, 0.28F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(56, 20).mirror().addBox(-0.8F, -3.8F, -2.5F, 1.4F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.6F, 0.5F, 0.3F, -0.10F, -0.22F, -0.28F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(96, 22).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(96, 22).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        // Плавные 2-сегментные шёлковые полы плаща + пара изящных крыльев поверх них!
        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-5.5F, 0.0F, 0.0F, 11.0F, 9.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.14F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(28, 39).addBox(-6.5F, 0.0F, 0.0F, 13.0F, 9.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // Изящные слоистые перьевые Крылья Света (веер из 3 постепенно сужающихся перьев с каждой стороны!)
        PartDefinition wL = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
                        .texOffs(48, 52).addBox(0.0F, -4.5F, 0.0F, 1.0F, 5.0F, 11.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(2.2F, 2.2F, 3.0F, 0.28F, 0.56F, 0.16F));
        wL.addOrReplaceChild("wL_2", CubeListBuilder.create()
                        .texOffs(74, 52).addBox(0.15F, -1.0F, 0.8F, 1.0F, 4.0F, 8.5F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.5F, -0.22F, 0.08F, 0.0F));
        wL.addOrReplaceChild("wL_3", CubeListBuilder.create()
                        .texOffs(74, 52).addBox(0.25F, 1.0F, 1.0F, 1.0F, 3.0F, 6.2F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.4F, 1.0F, -0.58F, 0.14F, 0.0F));

        PartDefinition wR = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
                        .texOffs(48, 52).mirror().addBox(-1.0F, -4.5F, 0.0F, 1.0F, 5.0F, 11.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-2.2F, 2.2F, 3.0F, 0.28F, -0.56F, -0.16F));
        wR.addOrReplaceChild("wR_2", CubeListBuilder.create()
                        .texOffs(74, 52).mirror().addBox(-1.15F, -1.0F, 0.8F, 1.0F, 4.0F, 8.5F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.5F, -0.22F, -0.08F, 0.0F));
        wR.addOrReplaceChild("wR_3", CubeListBuilder.create()
                        .texOffs(74, 52).mirror().addBox(-1.25F, 1.0F, 1.0F, 1.0F, 3.0F, 6.2F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 2.4F, 1.0F, -0.58F, -0.14F, 0.0F));

        // 3. ЗОЛОТЫЕ НАПЛЕЧНИКИ И ШИРОКИЕ БЕЛЫЕ РУКАВА
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(86, 39).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(60, 39).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(86, 39).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));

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
            float cSw = Mth.sin(t * 4.0f + entity.getId()) * (0.06f + move * 0.18f);
            this.charmLeft.zRot = -cSw;
            this.charmRight.zRot = cSw;
        }
    }
}
