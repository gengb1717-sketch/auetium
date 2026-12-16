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
 * Полностью переработанная 3D-модель Армии Смерти в едином тёмно-фэнтезийном стиле с Теневым Жнецом (v0.29.0):
 * - Вариант 0 (Теневой Рыцарь): полноценный пропорциональный латный рыцарь в готическом капюшоне-шлеме
 *   с сияющими холодными глазами в тени, рваным плащом и длинным обсидиановым двуручным мечом!
 * - Вариант 1 (Пепельный Жрец): парящий безногий теневой дух в глубоком капюшоне (как мини-Жнец!)
 *   с посохом, увенчанным сияющей сферой пепла!
 * - Вариант 2 (Страж Пепла): могучий широкоплечий теневой дредноут с шипастой короной,
 *   готическим башенным щитом и тяжёлой алебардой!
 */
public class UndeadServantModel extends HierarchicalModel<UndeadServantEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("undead_servant"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart crownGroup;
    private final ModelPart jugTorso;
    private final ModelPart cloakBack;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart floatRobe;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart knightSword;
    private final ModelPart acolyteStaff;
    private final ModelPart jugHalberd;
    private final ModelPart jugShield;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public UndeadServantModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.crownGroup = this.head.getChild("crown_group");
        this.jugTorso = this.body.getChild("jug_torso");
        this.cloakBack = this.body.getChild("cloak_back");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.floatRobe = this.body.getChild("float_robe");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.knightSword = this.rightArm.getChild("knight_sword");
        this.acolyteStaff = this.rightArm.getChild("acolyte_staff");
        this.jugHalberd = this.rightArm.getChild("jug_halberd");
        this.jugShield = this.leftArm.getChild("jug_shield");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. ОСНОВНОЙ ТОРС + СИЯЮЩЕЕ ПЕПЕЛЬНОЕ СЕРДЦЕ + ПЛАЩ + ПОЛЫ
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -11.5F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(30, 20).addBox(-2.0F, -8.5F, -2.9F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F)),
                PartPose.offset(0.0F, 11.5F, 0.0F));

        body.addOrReplaceChild("jug_torso", CubeListBuilder.create()
                        .texOffs(66, 40).addBox(-6.0F, -12.0F, -3.5F, 12.0F, 11.0F, 7.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);

        body.addOrReplaceChild("cloak_back", CubeListBuilder.create()
                        .texOffs(70, 20).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 18.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -11.0F, 2.8F, 0.20F, 0.0F, 0.0F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(94, 20).addBox(-0.2F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(0.2F, 0.2F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(94, 20).mirror().addBox(-4.8F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(-0.2F, 0.2F, 0.0F, 0.05F, 0.0F, 0.08F));

        // Парящий рваный подол для Пепельного Жреца (без ног, как мини-Жнец!)
        body.addOrReplaceChild("float_robe", CubeListBuilder.create()
                        .texOffs(36, 40).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.12F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 0.0F, 0.16F, 0.0F, 0.0F));

        // 2. ГОТИЧЕСКИЙ КАПЮШОН-ШЛЕМ С ЧЁРНОЙ БЕЗДНОЙ И ХОЛОДНЫМИ СИЯЮЩИМИ ГЛАЗАМИ!
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.22F))
                        .texOffs(38, 0).addBox(-3.5F, -7.8F, -4.1F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -11.8F, 0.0F));

        head.addOrReplaceChild("plume_tail", CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-2.5F, -3.5F, 0.0F, 5.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -7.2F, 3.6F, -0.34F, 0.0F, 0.0F));

        PartDefinition crown = head.addOrReplaceChild("crown_group", CubeListBuilder.create()
                        .texOffs(92, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -8.8F, -2.5F, 0.15F, 0.0F, 0.0F));
        crown.addOrReplaceChild("cr_l", CubeListBuilder.create()
                        .texOffs(92, 0).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 4.5F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(3.4F, 0.4F, 0.8F, 0.10F, 0.0F, 0.35F));
        crown.addOrReplaceChild("cr_r", CubeListBuilder.create()
                        .texOffs(92, 0).mirror().addBox(-1.0F, -4.5F, -1.0F, 2.0F, 4.5F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-3.4F, 0.4F, 0.8F, 0.10F, 0.0F, -0.35F));

        // 3. ПРОПОРЦИОНАЛЬНЫЕ БРОНИРОВАННЫЕ РУКИ + НАПЛЕЧНИКИ + ОРУЖИЕ
        PartDefinition rArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(44, 20).addBox(-4.2F, -2.4F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F))
                        .texOffs(0, 40).addBox(-3.0F, 0.5F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(-5.4F, -9.8F, 0.0F));

        rArm.addOrReplaceChild("knight_sword", CubeListBuilder.create()
                        .texOffs(12, 60).addBox(-3.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 60).addBox(-1.0F, -18.5F, -1.5F, 2.0F, 18.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(-1.0F, 11.2F, -1.5F, 1.38F, 0.0F, 0.0F));

        rArm.addOrReplaceChild("acolyte_staff", CubeListBuilder.create()
                        .texOffs(12, 66).addBox(-1.0F, -14.0F, -1.0F, 2.0F, 22.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(22, 66).addBox(-2.0F, -18.4F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-1.0F, 11.0F, -1.5F, 1.25F, 0.0F, 0.0F));

        rArm.addOrReplaceChild("jug_halberd", CubeListBuilder.create()
                        .texOffs(12, 66).addBox(-1.0F, -15.5F, -1.0F, 2.0F, 22.0F, 2.0F, new CubeDeformation(0.1F))
                        .texOffs(66, 60).addBox(-1.0F, -18.0F, -6.5F, 2.0F, 10.0F, 8.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-1.0F, 11.5F, -1.5F, 1.40F, 0.0F, 0.0F));

        PartDefinition lArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(44, 20).mirror().addBox(-1.8F, -2.4F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.18F))
                        .texOffs(0, 40).mirror().addBox(-1.0F, 0.5F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offset(5.4F, -9.8F, 0.0F));

        lArm.addOrReplaceChild("jug_shield", CubeListBuilder.create()
                        .texOffs(40, 60).addBox(2.4F, 0.5F, -5.0F, 2.0F, 17.0F, 10.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // 4. ПОЛНОЦЕННЫЕ ЛАТНЫЕ НОГИ (для Рыцаря и Стража Пепла)
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(18, 40).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(-2.2F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(18, 40).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(2.2F, 12.0F, 0.0F));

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
        boolean isAcolyte = (v == UndeadServantEntity.VARIANT_ARCHER);

        this.crownGroup.visible = isJug;
        this.jugTorso.visible = isJug;
        this.knightSword.visible = (v == UndeadServantEntity.VARIANT_KNIGHT);
        this.acolyteStaff.visible = isAcolyte;
        this.jugHalberd.visible = isJug;
        this.jugShield.visible = isJug;

        // Пепельный Жрец парит в воздухе без ног (как мини-Жнец!), Рыцарь и Страж шагают в латах!
        this.floatRobe.visible = isAcolyte;
        this.rightLeg.visible = !isAcolyte;
        this.leftLeg.visible = !isAcolyte;
        this.skirtLeft.visible = !isAcolyte;
        this.skirtRight.visible = !isAcolyte;

        this.rightArm.x = isJug ? -6.8F : -5.4F;
        this.leftArm.x = isJug ? 6.8F : 5.4F;

        int rise = entity.getRiseTick();
        float riseDrop = (rise / 12.0F) * 24.0F;
        float hover = isAcolyte ? (-1.8F + Mth.sin(ageInTicks * 0.16F) * 1.1F) : 0.0F;
        this.root.y = riseDrop + hover;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.05F * walk;
        this.leftLeg.xRot = -Mth.cos(limbSwing * 0.6662F) * 1.05F * walk;
        this.cloakBack.xRot = 0.20F + walk * 0.36F + Mth.sin(ageInTicks * 0.15F) * 0.06F;
        this.floatRobe.xRot = 0.16F + walk * 0.24F + Mth.sin(ageInTicks * 0.18F) * 0.08F;

        int atk = entity.getAttackTick();
        if (atk > 0) {
            float p = 1.0F - (atk / 10.0F);
            if (isAcolyte) {
                this.rightArm.xRot = -1.35F - Mth.sin(p * (float) Math.PI) * 0.32F;
            } else {
                this.rightArm.xRot = -2.10F + p * 2.40F;
            }
        } else {
            this.rightArm.xRot = isAcolyte ? -0.62F : (-0.24F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.82F * walk);
        }
        this.leftArm.xRot = isJug ? -0.46F : (Mth.cos(limbSwing * 0.6662F) * 0.82F * walk);
    }
}
