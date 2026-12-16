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
 * 3D-броня «Владыка Пепла» (Ashen Lich — 128x128 UV):
 * - Голова: открытая рогатая костяная корона + нижняя костяная полумаска-челюсть (лицо и глаза открыты!)
 * - Грудь: обсидиановый саван с рельефными рёбрами, пепельным сердцем, шипастыми плечами и 3 рваными хвостами-лентами за спиной!
 * - Поножи: костяной пояс с пряжкой-черепом, боковые тассеты и набедренники.
 * - Обувь: тяжёлые обсидиановые сапоги со шпорами на пятках.
 */
public class AshenLichArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("ashen_lich_armor"), "main");

    private final ModelPart chestGroup;
    private final ModelPart legsBodyGroup;
    private final ModelPart tailMid;
    private final ModelPart tailLeft;
    private final ModelPart tailRight;
    private final ModelPart rightThigh;
    private final ModelPart leftThigh;
    private final ModelPart rightBoot;
    private final ModelPart leftBoot;

    public AshenLichArmorModel(ModelPart root) {
        super(root);
        this.chestGroup = this.body.getChild("chest_group");
        this.legsBodyGroup = this.body.getChild("legs_body_group");
        this.tailMid = this.chestGroup.getChild("tail_mid");
        this.tailLeft = this.chestGroup.getChild("tail_left");
        this.tailRight = this.chestGroup.getChild("tail_right");
        this.rightThigh = this.rightLeg.getChild("right_thigh");
        this.leftThigh = this.leftLeg.getChild("left_thigh");
        this.rightBoot = this.rightLeg.getChild("right_boot");
        this.leftBoot = this.leftLeg.getChild("left_boot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // 1. HEAD: Открытая рогатая костяная корона + нижняя костяная челюсть-маска!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.28F))
                        // Нижняя костяная полумаска (прикрывает подбородок, оставляя глаза открытыми!)
                        .texOffs(48, 0).addBox(-4.5F, -2.5F, -4.8F, 9.0F, 3.0F, 4.0F, new CubeDeformation(0.10F)),
                PartPose.ZERO);

        // Два изогнутых костяных рога короны назад-вверх + центральный костяной зубец
        head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(4.5F, -7.8F, -1.2F, -0.45F, 0.20F, 0.42F));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                        .texOffs(38, 0).mirror().addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(-4.5F, -7.8F, -1.2F, -0.45F, -0.20F, -0.42F));
        head.addOrReplaceChild("crown_center", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -8.2F, -4.3F, 0.18F, 0.0F, 0.0F));

        // 2. BODY: chest_group (CHEST) + legs_body_group (LEGS)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.28F))
                        // 3 пары рельефных костяных рёбер на груди + пепельное сердце!
                        .texOffs(30, 14).addBox(-4.0F, 1.5F, -3.2F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F))
                        .texOffs(30, 14).addBox(-3.6F, 4.4F, -3.2F, 7.2F, 2.0F, 2.0F, new CubeDeformation(-0.20F))
                        .texOffs(30, 14).addBox(-3.0F, 7.2F, -3.1F, 6.0F, 1.8F, 2.0F, new CubeDeformation(-0.25F))
                        .texOffs(52, 14).addBox(-1.5F, 3.2F, -3.45F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        // 3 ОТДЕЛЬНЫХ РВАНЫХ ПРИЗРАЧНЫХ ХВОСТА-ЛЕНТЫ ЗА СПИНОЙ!
        chest.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 16.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.8F, 0.18F, 0.0F, 0.0F));
        chest.addOrReplaceChild("tail_left", CubeListBuilder.create()
                        .texOffs(14, 34).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 14.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(3.4F, 0.8F, 2.6F, 0.20F, 0.14F, -0.10F));
        chest.addOrReplaceChild("tail_right", CubeListBuilder.create()
                        .texOffs(14, 34).mirror().addBox(-2.0F, 0.0F, 0.0F, 4.0F, 14.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-3.4F, 0.8F, 2.6F, 0.20F, -0.14F, 0.10F));

        // Пояс с черепом и боковыми костяными тассетами (для слота LEGS!)
        PartDefinition legsBody = body.addOrReplaceChild("legs_body_group", CubeListBuilder.create()
                        .texOffs(26, 34).addBox(-4.5F, 9.4F, -2.5F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.36F)),
                PartPose.ZERO);
        legsBody.addOrReplaceChild("tasset_l", CubeListBuilder.create()
                        .texOffs(56, 34).addBox(0.0F, 0.0F, -2.5F, 3.0F, 7.0F, 5.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(3.6F, 11.2F, 0.0F, 0.0F, 0.0F, -0.20F));
        legsBody.addOrReplaceChild("tasset_r", CubeListBuilder.create()
                        .texOffs(56, 34).mirror().addBox(-3.0F, 0.0F, -2.5F, 3.0F, 7.0F, 5.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-3.6F, 11.2F, 0.0F, 0.0F, 0.0F, 0.20F));

        // 3. ARMS: Шипастые костяные наплечники + тёмные рукава
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(66, 14).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(30, 20).addBox(-4.2F, -3.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("r_spike", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.4F, -2.2F, 0.0F, 0.0F, 0.0F, -0.52F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(66, 14).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(30, 20).mirror().addBox(-1.8F, -3.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("l_spike", CubeListBuilder.create()
                        .texOffs(56, 20).mirror().addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.4F, -2.2F, 0.0F, 0.0F, 0.0F, 0.52F));

        // 4. LEGS & BOOTS (строго разделены на sub-группы!)
        PartDefinition rLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        rLeg.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(74, 34).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        rLeg.addOrReplaceChild("right_boot", CubeListBuilder.create()
                        .texOffs(96, 34).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.28F))
                        .texOffs(96, 48).addBox(-1.0F, 9.6F, 2.4F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);

        PartDefinition lLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        lLeg.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(74, 34).mirror().addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        lLeg.addOrReplaceChild("left_boot", CubeListBuilder.create()
                        .texOffs(96, 34).mirror().addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.28F))
                        .texOffs(96, 48).mirror().addBox(-1.0F, 9.6F, 2.4F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)),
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

        if (slot == EquipmentSlot.CHEST) {
            float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
            float move = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.3f);
            float baseLift = 0.16f + move * 0.48f + (entity.onGround() ? 0f : 0.35f);
            this.tailMid.xRot = baseLift + Mth.sin(t * 3.1f + entity.getId()) * 0.08f;
            this.tailLeft.xRot = baseLift + Mth.sin(t * 3.6f + 1.4f + entity.getId()) * 0.11f;
            this.tailRight.xRot = baseLift + Mth.sin(t * 3.4f - 1.2f + entity.getId()) * 0.11f;
        }
    }
}
