package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ArcaneGolemEntity;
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
 * Настоящая 3D-модель Арканного Голема (128x128 UV, твёрдое ванильное освещение + светящийся EyesLayer!):
 * Автоматически переключает обвес для всех 5 вариантов големов:
 * - Боец: классический могучий голем со стальными кулаками и реактором
 * - Артиллерист: наплечная двуствольная плазменная пушка с отдачей
 * - Страж: огромный 3D башенный щит на левой руке + бронзовый боевой молот в правой
 * - Мини-Камикадзе: вращающийся золотой заводной ключ на спине!
 * - Титан-Колосс: гигантские рога древней короны!
 */
public class ArcaneGolemModel extends HierarchicalModel<ArcaneGolemEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("arcane_golem"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart colossusHorns;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart towerShield;
    private final ModelPart warhammer;
    private final ModelPart artilleryRig;
    private final ModelPart cannonLeft;
    private final ModelPart cannonRight;
    private final ModelPart windupKey;

    public ArcaneGolemModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.colossusHorns = this.head.getChild("colossus_horns");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");

        this.warhammer = this.rightArm.getChild("warhammer");
        this.towerShield = this.leftArm.getChild("tower_shield");
        this.artilleryRig = this.body.getChild("artillery_rig");
        this.cannonLeft = this.artilleryRig.getChild("cannon_left");
        this.cannonRight = this.artilleryRig.getChild("cannon_right");
        this.windupKey = this.body.getChild("windup_key");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. МАССИВНЫЙ ТОРС (по пропорциям Железного Голема: y = -13..+4 от центра, земля на y = 24)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        // Широкая грудная плита с циановым реактором (16x11x10)
                        .texOffs(0, 0).addBox(-8.0F, -10.0F, -5.0F, 16.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
                        // Бронированная талия и пояс с рунической пряжкой (10x6x7)
                        .texOffs(53, 0).addBox(-5.0F, 1.0F, -3.5F, 10.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 4.0F, 0.0F));

        // 2. АРТИЛЛЕРИЙСКАЯ ДВУСТВОЛЬНАЯ УСТАНОВКА НА ПЛЕЧАХ (для Голема-Артиллериста)
        PartDefinition artillery = body.addOrReplaceChild("artillery_rig", CubeListBuilder.create()
                        .texOffs(65, 42).addBox(-5.0F, -4.0F, -3.0F, 10.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -10.0F, 1.0F));
        artillery.addOrReplaceChild("cannon_left", CubeListBuilder.create()
                        .texOffs(98, 42).addBox(-1.5F, -1.5F, -10.0F, 3.0F, 3.0F, 12.0F, new CubeDeformation(0.0F)),
                PartPose.offset(5.5F, -2.5F, -1.0F));
        artillery.addOrReplaceChild("cannon_right", CubeListBuilder.create()
                        .texOffs(98, 42).mirror().addBox(-1.5F, -1.5F, -10.0F, 3.0F, 3.0F, 12.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-5.5F, -2.5F, -1.0F));

        // 3. ЗАВОДНОЙ КЛЮЧ НА СПИНЕ (для Мини-Голема-Камикадзе!)
        body.addOrReplaceChild("windup_key", CubeListBuilder.create()
                        .texOffs(0, 71).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
                        .texOffs(13, 71).addBox(-0.5F, -5.0F, 3.5F, 1.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(13, 71).addBox(-0.5F, 0.0F, 3.5F, 1.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -4.5F, 5.0F));

        // 4. ГОЛОВА КОНСТРУКТА + ГРЕБЕНЬ + РОГА КОЛОССА!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-4.0F, -9.0F, -4.5F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 22).addBox(-1.0F, -11.5F, -3.0F, 2.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -6.0F, -1.5F));

        head.addOrReplaceChild("colossus_horns", CubeListBuilder.create()
                        .texOffs(26, 71).addBox(-6.0F, -12.0F, -1.5F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.1F))
                        .texOffs(26, 71).mirror().addBox(4.0F, -12.0F, -1.5F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.22F, 0.0F, 0.0F));

        // 5. ПРАВАЯ РУКА + НАПЛЕЧНИК + КУЛАК-МОЛОТ + БОЕВОЙ МОЛОТ СТРАЖА
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(17, 22).addBox(-6.0F, -3.0F, -4.0F, 7.0F, 6.0F, 8.0F, new CubeDeformation(0.15F))
                        .texOffs(48, 22).addBox(-5.0F, 3.0F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(71, 22).addBox(-5.5F, 14.0F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.1F)),
                PartPose.offset(-8.0F, -4.0F, 0.0F));

        rightArm.addOrReplaceChild("warhammer", CubeListBuilder.create()
                        .texOffs(27, 42).addBox(-1.0F, -2.0F, -10.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(36, 42).addBox(-3.0F, -6.0F, -13.0F, 6.0F, 5.0F, 8.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-2.5F, 18.0F, 0.0F, 1.5708F, 0.0F, 0.0F));

        // 6. ЛЕВАЯ РУКА + НАПЛЕЧНИК + КУЛАК + ГИГАНТСКИЙ БАШЕННЫЙ ЩИТ СТРАЖА!
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(17, 22).mirror().addBox(-1.0F, -3.0F, -4.0F, 7.0F, 6.0F, 8.0F, new CubeDeformation(0.15F))
                        .texOffs(48, 22).mirror().addBox(0.0F, 3.0F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(71, 22).mirror().addBox(-0.5F, 14.0F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.1F)),
                PartPose.offset(8.0F, -4.0F, 0.0F));

        leftArm.addOrReplaceChild("tower_shield", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(5.2F, 4.0F, -5.5F, 2.0F, 17.0F, 11.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // 7. ТЯЖЁЛЫЕ БРОНИРОВАННЫЕ НОГИ (до земли y = 24)
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(98, 22).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.0F, 11.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(98, 22).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(4.0F, 11.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(ArcaneGolemEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        int variant = entity.getVariant();

        // Переключаем уникальный 3D-обвес для каждого из 5 вариантов големов!
        this.towerShield.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.warhammer.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.artilleryRig.visible = (variant == ArcaneGolemEntity.VARIANT_ARTILLERY);
        this.windupKey.visible = (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE);
        this.colossusHorns.visible = (variant == ArcaneGolemEntity.VARIANT_COLOSSUS || variant == ArcaneGolemEntity.VARIANT_BULWARK);

        // Поворот головы
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        // Тяжёлая походка Железного Голема!
        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = -1.1F * Mth.triangleWave(limbSwing, 13.0F) * walk;
        this.leftLeg.xRot = 1.1F * Mth.triangleWave(limbSwing, 13.0F) * walk;

        // Анимация рук: мощный апперкот при ударе (как у Железного Голема!) или плавный шаг
        int atkTick = entity.getAttackTick();
        if (atkTick > 0 && variant != ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float prog = Mth.triangleWave((float) atkTick, 10.0F);
            this.rightArm.xRot = -2.0F + 1.5F * prog;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK) ? -0.65F : (-2.0F + 1.5F * prog);
        } else {
            this.rightArm.xRot = (-0.2F + 1.2F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK)
                    ? -0.45F + 0.25F * Mth.sin(ageInTicks * 0.12F)
                    : (-0.2F - 1.2F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
        }

        // Отдача двуствольной пушки у Артиллериста!
        if (variant == ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float recoil = atkTick > 0 ? (atkTick / 8.0F) * 2.4F : 0.0F;
            this.cannonLeft.z = -1.0F + recoil;
            this.cannonRight.z = -1.0F + recoil;
        }

        // Быстро крутящийся золотой заводной ключ на спине Мини-Камикадзе!
        if (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE) {
            this.windupKey.zRot = ageInTicks * (entity.isOverdriven() ? 0.55F : 0.30F);
        }
    }
}
