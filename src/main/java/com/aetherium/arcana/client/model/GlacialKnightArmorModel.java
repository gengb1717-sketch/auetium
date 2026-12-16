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
 * 3D-броня «Ледниковый Рыцарь» (Glacial Knight — 128x128 UV):
 * - Голова: закрытый рыцарский шлем с V-образным сияющим ледяным визором + асимметричный гребень из кристаллов льда!
 * - Грудь: тяжёлый сапфировый панцирь, пышный белый меховой воротник, асимметричные наплечники с ледяными шипами
 *   и 3 ПАРЯЩИХ ЛЕДЯНЫХ КЛИНКА за спиной вместо обычного плаща!
 * - Поножи: латные набедренники с острыми ледяными наколенниками.
 * - Обувь: тяжёлые меховые ботфорты с кристальными шипами.
 */
public class GlacialKnightArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("glacial_knight_armor"), "main");

    private final ModelPart chestGroup;
    private final ModelPart legsBodyGroup;
    private final ModelPart shardMid;
    private final ModelPart shardLeft;
    private final ModelPart shardRight;
    private final ModelPart rightThigh;
    private final ModelPart leftThigh;
    private final ModelPart rightBoot;
    private final ModelPart leftBoot;

    public GlacialKnightArmorModel(ModelPart root) {
        super(root);
        this.chestGroup = this.body.getChild("chest_group");
        this.legsBodyGroup = this.body.getChild("legs_body_group");
        this.shardMid = this.chestGroup.getChild("shard_mid");
        this.shardLeft = this.chestGroup.getChild("shard_left");
        this.shardRight = this.chestGroup.getChild("shard_right");
        this.rightThigh = this.rightLeg.getChild("right_thigh");
        this.leftThigh = this.leftLeg.getChild("left_thigh");
        this.rightBoot = this.rightLeg.getChild("right_boot");
        this.leftBoot = this.leftLeg.getChild("left_boot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // 1. HEAD: Закрытый угловатый шлем с V-образным ледяным визором + 3 кристалльных гребня назад!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.32F)),
                PartPose.ZERO);

        head.addOrReplaceChild("crest_mid", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.0F, -6.2F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -8.2F, 0.2F, -0.58F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest_l", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.0F, -5.2F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(3.4F, -7.8F, 0.8F, -0.52F, 0.15F, 0.36F));
        head.addOrReplaceChild("crest_r", CubeListBuilder.create()
                        .texOffs(38, 0).mirror().addBox(-1.0F, -5.2F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(-3.4F, -7.8F, 0.8F, -0.52F, -0.15F, -0.36F));

        // 2. BODY: Тяжёлый панцирь + ПЫШНЫЙ МЕХОВОЙ ВОРОТНИК + 3 ПАРЯЩИХ КЛИНКА ЛЬДА ЗА СПИНОЙ!
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.35F))
                        .texOffs(48, 0).addBox(-5.5F, -1.4F, -3.4F, 11.0F, 3.0F, 7.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);

        chest.addOrReplaceChild("shard_mid", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-1.0F, -5.5F, -1.5F, 2.0F, 11.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 2.2F, 5.6F, 0.18F, 0.0F, 0.0F));
        chest.addOrReplaceChild("shard_left", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-1.0F, -5.5F, -1.5F, 2.0F, 11.0F, 3.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(4.4F, 4.0F, 4.8F, 0.15F, -0.20F, 0.34F));
        chest.addOrReplaceChild("shard_right", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-1.0F, -5.5F, -1.5F, 2.0F, 11.0F, 3.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-4.4F, 4.0F, 4.8F, 0.15F, 0.20F, -0.34F));

        body.addOrReplaceChild("legs_body_group", CubeListBuilder.create()
                        .texOffs(12, 40).addBox(-4.5F, 9.4F, -2.5F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.38F)),
                PartPose.ZERO);

        // 3. ARMS: Асимметричные кристальные наплечники (левый с 2 ледяными шипами, правый массивный!)
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(82, 20).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.24F))
                        .texOffs(56, 20).addBox(-4.5F, -3.2F, -3.2F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.25F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(82, 20).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(0.24F))
                        .texOffs(30, 20).addBox(-1.5F, -3.2F, -3.2F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.25F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("ice_p1", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.0F, -5.5F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(3.4F, -2.6F, -0.5F, -0.15F, 0.0F, 0.42F));
        lArm.addOrReplaceChild("ice_p2", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(1.6F, -3.0F, 1.4F, -0.35F, 0.0F, 0.20F));

        // 4. LEGS (с острыми ледяными наколенниками!) & BOOTS (с белой меховой отвороткой!)
        PartDefinition rLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        rLeg.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(42, 40).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.25F))
                        .texOffs(64, 40).addBox(-2.0F, 3.8F, -3.4F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        rLeg.addOrReplaceChild("right_boot", CubeListBuilder.create()
                        .texOffs(78, 40).addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.30F))
                        .texOffs(100, 40).addBox(-3.0F, 5.4F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.08F)),
                PartPose.ZERO);

        PartDefinition lLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        lLeg.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(42, 40).mirror().addBox(-2.5F, 0.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.25F))
                        .texOffs(64, 40).mirror().addBox(-2.0F, 3.8F, -3.4F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.ZERO);
        lLeg.addOrReplaceChild("left_boot", CubeListBuilder.create()
                        .texOffs(78, 40).mirror().addBox(-2.5F, 6.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.30F))
                        .texOffs(100, 40).mirror().addBox(-3.0F, 5.4F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.08F)),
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
            this.shardMid.y = 2.2f + Mth.sin(t * 2.5f + entity.getId()) * 0.9f;
            this.shardLeft.y = 4.0f + Mth.sin(t * 2.5f + 2.1f + entity.getId()) * 0.9f;
            this.shardRight.y = 4.0f + Mth.sin(t * 2.5f + 4.2f + entity.getId()) * 0.9f;
        }
    }
}
