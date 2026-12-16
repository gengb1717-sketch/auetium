package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.UndeadServantEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 3D-модель Армии Некроманта (128x128 UV + EyesLayer):
 * - Вариант 0 (Костяной Воин): рогатый тёмный шлем, наплечники, рваный плащ, обсидиановый двуручный меч
 * - Вариант 1 (Пепельный Стрелок): глубокий тёмный капюшон, рваный плащ, посох с сияющим пепельным кристаллом
 * - Вариант 2 (Костяной Крушитель): широкая броневая грудная клетка, рогатый шлем, башенный щит-череп и тяжёлая секира!
 */
public class UndeadServantModel extends HierarchicalModel<UndeadServantEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("undead_servant"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart hoodOuter;
    private final ModelPart helmGroup;
    private final ModelPart jugChest;
    private final ModelPart cloakBack;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart knightSword;
    private final ModelPart archerStaff;
    private final ModelPart jugAxe;
    private final ModelPart jugShield;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public UndeadServantModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.hoodOuter = this.head.getChild("hood_outer");
        this.helmGroup = this.head.getChild("helm_group");
        this.jugChest = this.body.getChild("jug_chest");
        this.cloakBack = this.body.getChild("cloak_back");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.knightSword = this.rightArm.getChild("knight_sword");
        this.archerStaff = this.rightArm.getChild("archer_staff");
        this.jugAxe = this.rightArm.getChild("jug_axe");
        this.jugShield = this.leftArm.getChild("jug_shield");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. ТОРС (костяная грудная клетка + таз + сияющее пепельное сердце)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-4.0F, -11.0F, -2.5F, 8.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(62, 0).addBox(-4.0F, -1.0F, -2.0F, 8.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
                        .texOffs(98, 64).addBox(-2.0F, -8.5F, -2.8F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 11.0F, 0.0F));

        // Массивный нагрудник Костяного Крушителя
        body.addOrReplaceChild("jug_chest", CubeListBuilder.create()
                        .texOffs(58, 64).addBox(-6.0F, -11.5F, -3.5F, 12.0F, 10.0F, 7.0F, new CubeDeformation(0.2F)),
                PartPose.ZERO);

        // Рваный чёрный плащ за спиной
        body.addOrReplaceChild("cloak_back", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-4.5F, 0.0F, -1.0F, 9.0F, 17.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.5F, 3.0F, 0.16F, 0.0F, 0.0F));

        // 2. ЧЕРЕП + КАПЮШОН (Стрелок) / РОГАТЫЙ ШЛЕМ (Воин & Крушитель)
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -11.5F, 0.0F));

        head.addOrReplaceChild("hood_outer", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        PartDefinition helm = head.addOrReplaceChild("helm_group", CubeListBuilder.create()
                        .texOffs(38, 18).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 5.0F, 9.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        helm.addOrReplaceChild("horn_l", CubeListBuilder.create()
                        .texOffs(76, 18).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(4.4F, -7.2F, -0.5F, 0.25F, 0.0F, 0.45F));
        helm.addOrReplaceChild("horn_r", CubeListBuilder.create()
                        .texOffs(76, 18).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.4F, -7.2F, -0.5F, 0.25F, 0.0F, -0.45F));

        // 3. ПРАВАЯ РУКА + НАПЛЕЧНИК + ОРУЖИЕ (Меч / Посох / Секира)
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(86, 22).addBox(-4.2F, -2.2F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 38).addBox(-2.5F, 1.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-5.0F, -9.5F, 0.0F));

        // Двуручный обсидиановый меч Костяного Воина
        rightArm.addOrReplaceChild("knight_sword", CubeListBuilder.create()
                        .texOffs(58, 38).addBox(-3.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(46, 38).addBox(-1.0F, -18.5F, -1.5F, 2.0F, 18.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(-1.0F, 11.0F, -1.5F, 1.38F, 0.0F, 0.0F));

        // Посох с сияющим пепельным кристаллом Пепельного Стрелка
        rightArm.addOrReplaceChild("archer_staff", CubeListBuilder.create()
                        .texOffs(76, 38).addBox(-1.0F, -14.0F, -1.0F, 2.0F, 22.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(86, 38).addBox(-1.5F, -18.2F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-1.0F, 11.0F, -1.5F, 1.25F, 0.0F, 0.0F));

        // Тяжёлая секира Костяного Крушителя
        rightArm.addOrReplaceChild("jug_axe", CubeListBuilder.create()
                        .texOffs(26, 64).addBox(-1.0F, -15.0F, -1.0F, 2.0F, 20.0F, 2.0F, new CubeDeformation(0.1F))
                        .texOffs(36, 64).addBox(-1.0F, -17.5F, -6.5F, 2.0F, 9.0F, 8.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-1.0F, 11.5F, -1.5F, 1.42F, 0.0F, 0.0F));

        // 4. ЛЕВАЯ РУКА + НАПЛЕЧНИК + БАШЕННЫЙ ЩИТ-ЧЕРЕП КРУШИТЕЛЯ
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(86, 22).mirror().addBox(-1.8F, -2.2F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 38).mirror().addBox(-0.5F, 1.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offset(5.0F, -9.5F, 0.0F));

        leftArm.addOrReplaceChild("jug_shield", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(2.2F, 0.5F, -5.0F, 2.0F, 17.0F, 10.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // 5. КОСТЯНЫЕ НОГИ В ТЁМНЫХ ПОНОЖАХ
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(14, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(28, 38).addBox(-2.0F, 5.2F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-2.4F, 12.0F, 0.0F));

        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(14, 38).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(28, 38).mirror().addBox(-2.0F, 5.2F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.05F)),
                PartPose.offset(2.4F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(UndeadServantEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        int v = entity.getVariant();
        boolean isJug = (v == UndeadServantEntity.VARIANT_JUGGERNAUT);
        boolean isArcher = (v == UndeadServantEntity.VARIANT_ARCHER);

        this.hoodOuter.visible = isArcher;
        this.helmGroup.visible = !isArcher;
        this.jugChest.visible = isJug;
        this.knightSword.visible = (v == UndeadServantEntity.VARIANT_KNIGHT);
        this.archerStaff.visible = isArcher;
        this.jugAxe.visible = isJug;
        this.jugShield.visible = isJug;

        // Позиция рук для широкого Крушителя vs Воина/Стрелка
        this.rightArm.x = isJug ? -6.6F : -5.0F;
        this.leftArm.x = isJug ? 6.6F : 5.0F;

        // Плавное вылезание скелета прямо из-под земли в первые 12 тиков после призыва!
        int rise = entity.getRiseTick();
        float riseDrop = (rise / 12.0F) * 24.0F;
        this.root.y = riseDrop;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.1F * walk;
        this.leftLeg.xRot = -Mth.cos(limbSwing * 0.6662F) * 1.1F * walk;
        this.cloakBack.xRot = 0.16F + walk * 0.35F + Mth.sin(ageInTicks * 0.14F) * 0.05F;
        this.body.xRot = isJug ? 0.14F : 0.04F;

        int atk = entity.getAttackTick();
        if (atk > 0) {
            float p = 1.0F - (atk / 10.0F);
            if (isArcher) {
                this.rightArm.xRot = -1.35F - Mth.sin(p * (float) Math.PI) * 0.35F;
            } else {
                this.rightArm.xRot = -2.15F + p * 2.45F;
            }
        } else {
            this.rightArm.xRot = isArcher ? -0.65F : (-0.25F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.85F * walk);
        }
        this.leftArm.xRot = isJug ? -0.48F : (Mth.cos(limbSwing * 0.6662F) * 0.85F * walk);
    }
}
