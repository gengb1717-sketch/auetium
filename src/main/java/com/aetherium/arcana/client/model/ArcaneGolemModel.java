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
 * 3D-модель Древнего Каменного Голема (128x128 UV, твёрдое ванильное освещение + светящиеся руны EyesLayer):
 * Полностью в фэнтези-RPG стиле — резной мшистый камень и сияющие рунические кристаллы (без механизмов!):
 * - 0 (Каменный Голем): могучий мшистый голем с массивными каменными кулаками и рунным сердцем
 * - 1 (Голем-Чародей): 2 парящих за плечами рунических обелиска с сияющими кристаллами
 * - 2 (Каменный Страж): огромный монолитный щит с рунами + тяжёлый каменный боевой молот
 * - 3 (Осколочный Голем): сияющий рунический кристалл, вросший в каменную спину
 * - 4 (Древний Колосс): 4.2-метровый храмовый титан с короной из каменных монолитов
 */
public class ArcaneGolemModel extends HierarchicalModel<ArcaneGolemEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("arcane_golem"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart colossusCrown;
    private final ModelPart body;
    private final ModelPart chestCrystal;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart monolithShield;
    private final ModelPart stoneMaul;
    private final ModelPart casterObelisks;
    private final ModelPart obeliskLeft;
    private final ModelPart obeliskRight;
    private final ModelPart backRuneShard;

    public ArcaneGolemModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chestCrystal = this.body.getChild("chest_crystal");
        this.head = root.getChild("head");
        this.colossusCrown = this.head.getChild("colossus_crown");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");

        this.stoneMaul = this.rightArm.getChild("stone_maul");
        this.monolithShield = this.leftArm.getChild("monolith_shield");
        this.casterObelisks = this.body.getChild("caster_obelisks");
        this.obeliskLeft = this.casterObelisks.getChild("obelisk_left");
        this.obeliskRight = this.casterObelisks.getChild("obelisk_right");
        this.backRuneShard = this.body.getChild("back_rune_shard");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. МАССИВНЫЙ КАМЕННЫЙ ТОРС + ПОЯС ИЗ МШИСТОГО ГРАНИТА
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -10.0F, -5.0F, 16.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(54, 0).addBox(-5.0F, 1.0F, -3.5F, 10.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 4.0F, 0.0F));

        // Сияющий рунический кристалл-сердце, слегка выступающий из груди голема
        body.addOrReplaceChild("chest_crystal", CubeListBuilder.create()
                        .texOffs(34, 70).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -4.5F, -4.85F, 0.0F, 0.0F, 0.7854F));

        // 2. ДВА ПАРЯЩИХ РУНИЧЕСКИХ ОБЕЛИСКА ЗА ПЛЕЧАМИ (для Голема-Чародея, вместо пушек!)
        PartDefinition obelisks = body.addOrReplaceChild("caster_obelisks", CubeListBuilder.create(),
                PartPose.offset(0.0F, -10.0F, 2.5F));

        obelisks.addOrReplaceChild("obelisk_left", CubeListBuilder.create()
                        .texOffs(70, 40).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(84, 40).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(9.2F, -2.0F, 0.5F, 0.14F, 0.0F, 0.18F));

        obelisks.addOrReplaceChild("obelisk_right", CubeListBuilder.create()
                        .texOffs(70, 40).mirror().addBox(-1.5F, -7.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(84, 40).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-9.2F, -2.0F, 0.5F, 0.14F, 0.0F, -0.18F));

        // 3. СИЯЮЩИЙ РУНИЧЕСКИЙ КРИСТАЛЛ В СПИНЕ (для Осколочного Голема, вместо заводного ключа!)
        body.addOrReplaceChild("back_rune_shard", CubeListBuilder.create()
                        .texOffs(0, 70).addBox(-2.0F, -7.5F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 5.2F, -0.45F, 0.0F, 0.0F));

        // 4. ГРУБО ВЫТЕСАННАЯ КАМЕННАЯ ГОЛОВА + НАВИСАЮЩАЯ БРОВЬ + ХРАМОВАЯ КОРОНА КОЛОССА!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.0F, -9.0F, -4.5F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 22).addBox(-4.5F, -7.8F, -5.3F, 9.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -6.0F, -1.2F));

        head.addOrReplaceChild("colossus_crown", CubeListBuilder.create()
                        .texOffs(18, 70).addBox(-5.6F, -13.5F, -2.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(18, 70).mirror().addBox(2.6F, -13.5F, -2.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(18, 70).addBox(-1.5F, -15.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.12F, 0.0F, 0.0F));

        // 5. ПРАВАЯ КАМЕННАЯ РУКА + ВАЛУН-НАПЛЕЧНИК + ТЯЖЁЛЫЙ КАМЕННЫЙ МОЛОТ СТРАЖА
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(24, 22).addBox(-6.0F, -3.2F, -4.0F, 7.0F, 6.0F, 8.0F, new CubeDeformation(0.20F))
                        .texOffs(56, 22).addBox(-5.0F, 2.8F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(80, 22).addBox(-5.5F, 13.8F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.15F)),
                PartPose.offset(-8.0F, -4.0F, 0.0F));

        rightArm.addOrReplaceChild("stone_maul", CubeListBuilder.create()
                        .texOffs(28, 40).addBox(-1.0F, -2.0F, -10.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(38, 40).addBox(-3.0F, -6.5F, -13.5F, 6.0F, 6.0F, 9.0F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-2.5F, 18.0F, 0.0F, 1.5708F, 0.0F, 0.0F));

        // 6. ЛЕВАЯ КАМЕННАЯ РУКА + ГИГАНТСКИЙ МОНОЛИТНЫЙ ЩИТ С РУНАМИ
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(24, 22).mirror().addBox(-1.0F, -3.2F, -4.0F, 7.0F, 6.0F, 8.0F, new CubeDeformation(0.20F))
                        .texOffs(56, 22).mirror().addBox(0.0F, 2.8F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(80, 22).mirror().addBox(-0.5F, 13.8F, -3.5F, 6.0F, 7.0F, 7.0F, new CubeDeformation(0.15F)),
                PartPose.offset(8.0F, -4.0F, 0.0F));

        leftArm.addOrReplaceChild("monolith_shield", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(5.2F, 4.0F, -5.5F, 2.0F, 17.0F, 11.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // 7. ТЯЖЁЛЫЕ КАМЕННЫЕ НОГИ-СТОЛБЫ
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(98, 38).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-4.0F, 11.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(98, 38).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F)),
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

        this.monolithShield.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.stoneMaul.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.casterObelisks.visible = (variant == ArcaneGolemEntity.VARIANT_ARTILLERY);
        this.backRuneShard.visible = (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE);
        this.colossusCrown.visible = (variant == ArcaneGolemEntity.VARIANT_COLOSSUS || variant == ArcaneGolemEntity.VARIANT_BULWARK);

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        // Лёгкое живое дыхание рунного кристалла в груди
        float pulse = 0.7854F + Mth.sin(ageInTicks * (entity.isOverdriven() ? 0.35F : 0.14F)) * 0.12F;
        this.chestCrystal.zRot = pulse;

        // Тяжёлая поступь древнего каменного голема
        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = -1.05F * Mth.triangleWave(limbSwing, 13.0F) * walk;
        this.leftLeg.xRot = 1.05F * Mth.triangleWave(limbSwing, 13.0F) * walk;

        int atkTick = entity.getAttackTick();
        if (atkTick > 0 && variant != ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float prog = Mth.triangleWave((float) atkTick, 10.0F);
            this.rightArm.xRot = -2.0F + 1.5F * prog;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK) ? -0.65F : (-2.0F + 1.5F * prog);
        } else {
            this.rightArm.xRot = (-0.2F + 1.15F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK)
                    ? -0.45F + 0.20F * Mth.sin(ageInTicks * 0.10F)
                    : (-0.2F - 1.15F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
        }

        // Парящее покачивание и вспышка при выстреле у рунических обелисков Голема-Чародея!
        if (variant == ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float bobL = Mth.sin(ageInTicks * 0.16F) * 1.1F;
            float bobR = Mth.sin(ageInTicks * 0.16F + 2.4F) * 1.1F;
            float tiltAttack = atkTick > 0 ? (atkTick / 8.0F) * 0.45F : 0.0F;
            this.obeliskLeft.y = -2.0F + bobL;
            this.obeliskRight.y = -2.0F + bobR;
            this.obeliskLeft.xRot = 0.14F + tiltAttack;
            this.obeliskRight.xRot = 0.14F + tiltAttack;
        }

        // Вибрация нестабильного рунного осколка в спине Осколочного Голема!
        if (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE) {
            this.backRuneShard.xRot = -0.45F + Mth.sin(ageInTicks * 0.45F) * 0.10F;
            this.backRuneShard.yRot = Mth.cos(ageInTicks * 0.35F) * 0.08F;
        }
    }
}
