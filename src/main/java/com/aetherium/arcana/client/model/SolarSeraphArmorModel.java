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
 * 3D-броня «Солнечный Серафим» (Solar Seraph — 128x128 UV):
 * - Голова: открытая золотая диадема с височными крылышками + ПАРЯЩИЙ ВРАЩАЮЩИЙСЯ 3D-НИМБ за головой!
 * - Грудь: бело-золотая кираса с лазурным солнцем + ПАРА АНИМИРОВАННЫХ 3-ЯРУСНЫХ 3D-КРЫЛЬЕВ СВЕТА!
 * - Поножи: золотой пояс + рыцарский бело-лазурный табард спереди/сзади (качается при шаге!).
 * - Обувь: бело-золотые сабатоны с крылышками.
 */
public class SolarSeraphArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("solar_seraph_armor"), "main");

    private final ModelPart haloSpinner;
    private final ModelPart chestGroup;
    private final ModelPart legsBodyGroup;
    private final ModelPart wingLeft;
    private final ModelPart wingRight;
    private final ModelPart tabardFront;
    private final ModelPart tabardBack;
    private final ModelPart rightThigh;
    private final ModelPart leftThigh;
    private final ModelPart rightBoot;
    private final ModelPart leftBoot;

    public SolarSeraphArmorModel(ModelPart root) {
        super(root);
        this.haloSpinner = this.head.getChild("halo_spinner");
        this.chestGroup = this.body.getChild("chest_group");
        this.legsBodyGroup = this.body.getChild("legs_body_group");
        this.wingLeft = this.chestGroup.getChild("wing_left");
        this.wingRight = this.chestGroup.getChild("wing_right");
        this.tabardFront = this.legsBodyGroup.getChild("tabard_front");
        this.tabardBack = this.legsBodyGroup.getChild("tabard_back");
        this.rightThigh = this.rightLeg.getChild("right_thigh");
        this.leftThigh = this.leftLeg.getChild("left_thigh");
        this.rightBoot = this.rightLeg.getChild("right_boot");
        this.leftBoot = this.leftLeg.getChild("left_boot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // 1. HEAD: Золотая диадема + височные крылышки + ВРАЩАЮЩИЙСЯ 3D-НИМБ!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.2F, -4.5F, 9.0F, 2.5F, 9.0F, new CubeDeformation(0.24F))
                        .texOffs(30, 14).addBox(-1.5F, -8.8F, -5.2F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);

        head.addOrReplaceChild("temple_l", CubeListBuilder.create()
                        .texOffs(62, 0).addBox(0.0F, -2.5F, 0.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(4.6F, -6.2F, -1.0F, 0.25F, 0.35F, 0.0F));
        head.addOrReplaceChild("temple_r", CubeListBuilder.create()
                        .texOffs(62, 0).mirror().addBox(-1.0F, -2.5F, 0.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.6F, -6.2F, -1.0F, 0.25F, -0.35F, 0.0F));

        // Парящий вращающийся 3D-Нимб (4 золотые грани-дуги + 4 солнечных луча!)
        PartDefinition halo = head.addOrReplaceChild("halo_spinner", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-3.0F, -6.2F, -0.5F, 6.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(38, 0).addBox(-3.0F, 4.6F, -0.5F, 6.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(54, 0).addBox(-1.0F, -10.2F, -0.5F, 2.0F, 4.5F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(54, 0).addBox(-1.0F, 5.7F, -0.5F, 2.0F, 4.5F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -7.0F, 6.2F, 0.12F, 0.0F, 0.0F));

        halo.addOrReplaceChild("halo_sides", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-3.0F, -6.2F, -0.5F, 6.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(38, 0).addBox(-3.0F, 4.6F, -0.5F, 6.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(54, 0).addBox(-1.0F, -10.2F, -0.5F, 2.0F, 4.5F, 1.0F, new CubeDeformation(-0.1F))
                        .texOffs(54, 0).addBox(-1.0F, 5.7F, -0.5F, 2.0F, 4.5F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.rotation(0.0F, 0.0F, 1.5708F));

        // 2. BODY: Бело-золотая кираса + 3-ЯРУСНЫЕ КРЫЛЬЯ СВЕТА + табард для LEGS!
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.30F))
                        .texOffs(30, 14).addBox(-1.5F, 2.2F, -3.25F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.ZERO);

        // Левое и Правое 3-ярусные Крылья Света!
        PartDefinition wL = chest.addOrReplaceChild("wing_left", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(0.0F, -5.0F, 0.0F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.2F, 2.5F, 2.8F, 0.25F, 0.58F, 0.14F));
        wL.addOrReplaceChild("wL_mid", CubeListBuilder.create()
                        .texOffs(24, 34).addBox(0.0F, -1.5F, 0.0F, 1.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.2F, 0.8F, 1.2F, -0.18F, 0.08F, 0.0F));
        wL.addOrReplaceChild("wL_low", CubeListBuilder.create()
                        .texOffs(46, 34).addBox(0.0F, 1.2F, 0.0F, 1.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.4F, 2.2F, 2.0F, -0.52F, 0.12F, 0.0F));

        PartDefinition wR = chest.addOrReplaceChild("wing_right", CubeListBuilder.create()
                        .texOffs(0, 34).mirror().addBox(-1.0F, -5.0F, 0.0F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.2F, 2.5F, 2.8F, 0.25F, -0.58F, -0.14F));
        wR.addOrReplaceChild("wR_mid", CubeListBuilder.create()
                        .texOffs(24, 34).mirror().addBox(-1.0F, -1.5F, 0.0F, 1.0F, 4.0F, 9.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.2F, 0.8F, 1.2F, -0.18F, -0.08F, 0.0F));
        wR.addOrReplaceChild("wR_low", CubeListBuilder.create()
                        .texOffs(46, 34).mirror().addBox(-1.0F, 1.2F, 0.0F, 1.0F, 3.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-0.4F, 2.2F, 2.0F, -0.52F, -0.12F, 0.0F));

        // Рыцарский табард (для слота LEGS!)
        PartDefinition legsBody = body.addOrReplaceChild("legs_body_group", CubeListBuilder.create()
                        .texOffs(64, 34).addBox(-4.5F, 9.4F, -2.5F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.35F)),
                PartPose.ZERO);
        legsBody.addOrReplaceChild("tabard_front", CubeListBuilder.create()
                        .texOffs(94, 34).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 9.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.0F, 11.4F, -2.5F, -0.06F, 0.0F, 0.0F));
        legsBody.addOrReplaceChild("tabard_back", CubeListBuilder.create()
                        .texOffs(94, 34).addBox(-3.0F, 0.0F, -0.5F, 6.0F, 9.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.0F, 11.4F, 2.5F, 0.10F, 0.0F, 0.0F));

        // 3. ARMS: Крылатые бело-золотые наплечники + наручи
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(56, 14).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(30, 20).addBox(-4.2F, -2.8F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(56, 14).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(30, 20).mirror().addBox(-1.8F, -2.8F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // 4. LEGS & BOOTS
        PartDefinition rLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        rLeg.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        rLeg.addOrReplaceChild("right_boot", CubeListBuilder.create()
                        .texOffs(22, 52).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.28F))
                        .texOffs(44, 52).addBox(-3.2F, 7.6F, 0.4F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        PartDefinition lLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        lLeg.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        lLeg.addOrReplaceChild("left_boot", CubeListBuilder.create()
                        .texOffs(22, 52).mirror().addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.28F))
                        .texOffs(44, 52).mirror().addBox(2.2F, 7.6F, 0.4F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        this.chestGroup.visible = (slot == EquipmentSlot.CHEST);
        this.legsBodyGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rightThigh.visible = (slot == EquipmentSlot.LEGS);
        this.leftThigh.visible = (slot == EquipmentSlot.LEGS);
        this.rightBoot.visible = (slot == EquipmentSlot.FEET);
        this.leftBoot.visible = (slot == EquipmentSlot.FEET);

        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        if (slot == EquipmentSlot.HEAD) {
            this.haloSpinner.zRot = t * 0.95f;
        } else if (slot == EquipmentSlot.CHEST) {
            boolean air = !entity.onGround();
            float move = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.3f);
            float flap = air ? Mth.sin(t * 9.0f) * 0.36f : Mth.sin(t * 2.4f + entity.getId()) * (0.08f + move * 0.14f);
            float spread = (air ? 0.92f : (0.56f + move * 0.22f)) + flap;
            this.wingLeft.yRot = spread;
            this.wingRight.yRot = -spread;
            this.wingLeft.xRot = 0.25f + (air ? 0.18f : 0.0f);
            this.wingRight.xRot = 0.25f + (air ? 0.18f : 0.0f);
        } else if (slot == EquipmentSlot.LEGS) {
            float move = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.3f);
            this.tabardFront.xRot = -0.06f - move * 0.22f;
            this.tabardBack.xRot = 0.10f + move * 0.28f;
        }
    }
}
