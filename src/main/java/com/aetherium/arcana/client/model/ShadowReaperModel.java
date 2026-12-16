package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ShadowReaperEntity;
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
 * 3D-модель Теневого Жнеца (128x128 UV + EyesLayer для призрачных глаз, сердечника и лезвия Косы):
 * - Парящая в воздухе рваная обсидиановая мантия без ног
 * - Глубокий остроконечный капюшон с короной из 3 костяных шипов и двумя холодными серебристыми глазами
 * - Рельефная грудная клетка с сияющим пепельным ядром, наплечники и развевающийся плащ
 * - Огромная изогнутая 3D-Коса в правой руке с плавной анимацией размаха!
 */
public class ShadowReaperModel extends HierarchicalModel<ShadowReaperEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("shadow_reaper"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart robeLower;
    private final ModelPart robeTail;
    private final ModelPart cloakBack;
    private final ModelPart soulCore;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;

    public ShadowReaperModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.robeLower = this.body.getChild("robe_lower");
        this.robeTail = this.robeLower.getChild("robe_tail");
        this.cloakBack = this.body.getChild("cloak_back");
        this.soulCore = this.body.getChild("soul_core");
        this.head = this.body.getChild("head");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. ПАРЯЩИЙ КОРПУС ЖНЕЦА + КОСТЯНЫЕ РЁБРА НА ГРУДИ + ПРИЗРАЧНОЕ ЯДРО
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -12.0F, -3.5F, 12.0F, 12.0F, 7.0F, new CubeDeformation(0.0F))
                        // 3 выступающих рельефных ребра-пластины на груди!
                        .texOffs(96, 52).addBox(-4.2F, -10.2F, -4.3F, 8.4F, 1.8F, 1.8F, new CubeDeformation(0.0F))
                        .texOffs(96, 52).addBox(-3.6F, -7.2F, -4.3F, 7.2F, 1.8F, 1.8F, new CubeDeformation(0.0F))
                        .texOffs(96, 52).addBox(-3.0F, -4.2F, -4.2F, 6.0F, 1.6F, 1.6F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        body.addOrReplaceChild("soul_core", CubeListBuilder.create()
                        .texOffs(10, 80).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -7.2F, -3.8F, 0.0F, 0.0F, 0.7854F));

        // 2. РВАНЫЙ ПАРЯЩИЙ ПОДОЛ МАНТИИ (плавно колышется в воздухе!)
        PartDefinition robeLower = body.addOrReplaceChild("robe_lower", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 11.0F, 6.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.14F, 0.0F, 0.0F));

        robeLower.addOrReplaceChild("robe_tail", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 9.5F, 0.6F, 0.22F, 0.0F, 0.0F));

        // 3. ШИРОКИЙ РАЗВЕВАЮЩИЙСЯ ПЛАЩ ЗА СПИНОЙ
        body.addOrReplaceChild("cloak_back", CubeListBuilder.create()
                        .texOffs(66, 42).addBox(-6.0F, 0.0F, -1.0F, 12.0F, 22.0F, 2.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -11.5F, 4.0F, 0.22F, 0.0F, 0.0F));

        // 4. ГЛУБОКИЙ ОСТРОКОНЕЧНЫЙ КАПЮШОН + ПУСТОТНОЕ ЛИЦО С 2 ХОЛОДНЫМИ ГЛАЗАМИ + КОРОНА ПЕПЛА
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        // Глубокий внешний капюшон
                        .texOffs(0, 22).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.25F))
                        // Тёмная бездна внутри капюшона с сияющими глазами
                        .texOffs(38, 22).addBox(-3.5F, -7.8F, -4.0F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -12.0F, -0.5F));

        head.addOrReplaceChild("hood_tip", CubeListBuilder.create()
                        .texOffs(68, 22).addBox(-2.5F, -3.5F, -1.5F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -7.2F, 3.8F, -0.35F, 0.0F, 0.0F));

        // 3 шипа Короны Пепла поверх капюшона
        head.addOrReplaceChild("crown_mid", CubeListBuilder.create()
                        .texOffs(96, 42).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -8.8F, -3.2F, 0.18F, 0.0F, 0.0F));
        head.addOrReplaceChild("crown_l", CubeListBuilder.create()
                        .texOffs(96, 42).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(3.4F, -8.6F, -2.0F, 0.14F, 0.0F, 0.34F));
        head.addOrReplaceChild("crown_r", CubeListBuilder.create()
                        .texOffs(96, 42).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-3.4F, -8.6F, -2.0F, 0.14F, 0.0F, -0.34F));

        // 5. ПРАВАЯ РУКА + НАПЛЕЧНИК + ОГРОМНАЯ ИЗОГНУТАЯ 3D-КОСА СМЕРТИ!
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-5.2F, -2.5F, -3.5F, 6.0F, 5.0F, 7.0F, new CubeDeformation(0.2F))
                        .texOffs(28, 42).addBox(-4.2F, 2.0F, -2.5F, 4.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(48, 42).addBox(-4.2F, 12.5F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.6F, -10.0F, 0.0F, -0.38F, 0.0F, 0.12F));

        // Скульптурная 3D-Коса из 3 изогнутых сегментов лезвия (чёрный обух + сияющая серебряная кромка!)
        PartDefinition scythe = rightArm.addOrReplaceChild("scythe", CubeListBuilder.create()
                        .texOffs(0, 68).addBox(-1.0F, -22.0F, -1.0F, 2.0F, 34.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(10, 68).addBox(-1.5F, -24.5F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-2.2F, 14.5F, -1.5F, 1.35F, 0.0F, 0.0F));

        PartDefinition b1 = scythe.addOrReplaceChild("scythe_b1", CubeListBuilder.create()
                        .texOffs(26, 68).addBox(-1.0F, -2.5F, -10.0F, 2.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -22.5F, -0.5F, -0.18F, 0.0F, 0.0F));

        PartDefinition b2 = b1.addOrReplaceChild("scythe_b2", CubeListBuilder.create()
                        .texOffs(52, 68).addBox(-1.0F, -2.0F, -9.0F, 2.0F, 4.0F, 9.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, -9.2F, 0.36F, 0.0F, 0.0F));

        b2.addOrReplaceChild("scythe_b3", CubeListBuilder.create()
                        .texOffs(76, 68).addBox(-1.0F, -1.5F, -7.0F, 2.0F, 3.0F, 7.0F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0.0F, 0.3F, -8.2F, 0.44F, 0.0F, 0.0F));

        // 6. ЛЕВАЯ РУКА + НАПЛЕЧНИК (вытянута в повелевающем жесте!)
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 42).mirror().addBox(-0.8F, -2.5F, -3.5F, 6.0F, 5.0F, 7.0F, new CubeDeformation(0.2F))
                        .texOffs(28, 42).mirror().addBox(0.2F, 2.0F, -2.5F, 4.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(48, 42).mirror().addBox(0.2F, 12.5F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.6F, -10.0F, 0.0F, -0.22F, 0.0F, -0.16F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(ShadowReaperEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // Плавная призрачная левитация всего корпуса и колыхание рваной мантии!
        float hover = Mth.sin(ageInTicks * 0.14F) * 1.4F;
        this.body.y = 4.2F + hover;
        this.body.xRot = 0.08F + Mth.clamp(limbSwingAmount, 0.0F, 1.0F) * 0.16F;

        this.robeLower.xRot = 0.14F + Mth.sin(ageInTicks * 0.18F) * 0.08F + limbSwingAmount * 0.20F;
        this.robeTail.xRot = 0.22F + Mth.sin(ageInTicks * 0.22F - 0.8F) * 0.12F;
        this.cloakBack.xRot = 0.24F + Mth.sin(ageInTicks * 0.16F) * 0.10F + limbSwingAmount * 0.35F;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F) * 0.7F;
        this.soulCore.zRot = 0.7854F + Mth.sin(ageInTicks * 0.20F) * 0.16F;

        int atk = entity.getAttackTick();
        if (atk > 0) {
            // Плавный широкий рубящий взмах Косой!
            float p = 1.0F - (atk / 12.0F);
            this.rightArm.xRot = -1.95F + p * 2.55F;
            this.rightArm.yRot = -0.75F + p * 1.65F;
            this.leftArm.xRot = -0.65F - Mth.sin(p * (float) Math.PI) * 0.45F;
        } else {
            this.rightArm.xRot = -0.38F + Mth.sin(ageInTicks * 0.12F) * 0.08F;
            this.rightArm.yRot = 0.0F;
            this.leftArm.xRot = -0.22F - Mth.sin(ageInTicks * 0.12F) * 0.08F;
        }
    }
}
