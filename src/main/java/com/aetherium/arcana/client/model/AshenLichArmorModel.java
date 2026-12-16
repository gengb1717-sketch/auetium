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
 * 3D-модель 2-частного комплекта «Владыка Пепла» (Капюшон + Саван, 128x128 UV):
 * - Капюшон: глубокий остроконечный готический капюшон с открытым лицом, загнутым хвостом-конусом,
 *   силуэтной брошью пепла на лбу и парой изящно загнутых назад серебряно-костяных рогов.
 * - Саван: высокий тёмный воротник, многослойные наплечники, широкие рукава-манжеты,
 *   пояс с пряжкой, распашные полы мантии и 2-сегментный рваный плащ с живой физикой!
 */
public class AshenLichArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("ashen_lich_armor"), "main");

    private final ModelPart hoodTail;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;

    public AshenLichArmorModel(ModelPart root) {
        super(root);
        this.hoodTail = this.head.getChild("hood_tail");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. ГОТИЧЕСКИЙ КАПЮШОН ВЛАДЫКИ ПЕПЛА (лицо красиво обрамлено, НЕ закрывает глаза!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Верхняя и задняя стенки капюшона (аккуратная глубина, лицо свободно!)
                        .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 2.6F, 9.0F, new CubeDeformation(0.32F))
                        // Задняя драпировка капюшона
                        .texOffs(0, 0).addBox(-4.5F, -6.5F, 1.5F, 9.0F, 6.8F, 3.4F, new CubeDeformation(0.28F))
                        // Боковые створки капюшона (обрамляют лицо тенью!)
                        .texOffs(56, 20).addBox(3.4F, -6.6F, -4.2F, 1.5F, 6.6F, 6.2F, new CubeDeformation(0.18F))
                        .texOffs(56, 20).mirror().addBox(-4.9F, -6.6F, -4.2F, 1.5F, 6.6F, 6.2F, new CubeDeformation(0.18F))
                        // Сияющий кристалл пепла на лбу капюшона
                        .texOffs(96, 14).addBox(-1.5F, -9.2F, -5.25F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.18F)),
                PartPose.ZERO);

        // Остроконечный мягкий хвост капюшона, свисающий назад
        head.addOrReplaceChild("hood_tail", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 5.0F, 5.5F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -6.8F, 4.0F, -0.32F, 0.0F, 0.0F));

        // Пара изящных загнутых назад рогов (аккуратно выходят из боков капюшона!)
        head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                        .texOffs(106, 14).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(4.4F, -8.2F, -1.2F, -0.58F, 0.16F, 0.44F));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                        .texOffs(106, 14).mirror().addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-4.4F, -8.2F, -1.2F, -0.58F, -0.16F, -0.44F));

        // 2. САВАН И ПЛАЩ ВЛАДЫКИ ПЕПЛА (body + arms, полностью как у Плаща Архимага!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.26F))
                        .texOffs(86, 20).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.15F, 4.0F, 2.6F, 1.4F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 20).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 4.0F, 1.4F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.3F, -0.32F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-0.6F, -4.0F, -2.5F, 1.4F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.6F, 0.5F, 0.3F, -0.10F, 0.20F, 0.30F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(56, 20).mirror().addBox(-0.8F, -4.0F, -2.5F, 1.4F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.6F, 0.5F, 0.3F, -0.10F, -0.20F, -0.30F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(96, 22).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(96, 22).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(28, 39).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. МНОГОСЛОЙНЫЕ ТЁМНЫЕ НАПЛЕЧНИКИ И ШИРОКИЕ РУКАВА
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.18F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(86, 39).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.10F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 52).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(60, 39).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.18F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(86, 39).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.10F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);
        float crouch = entity.isCrouching() ? 0.22f : 0.0f;

        if (slot == EquipmentSlot.HEAD) {
            this.hoodTail.xRot = -0.32f - move * 0.25f + Mth.sin(t * 2.5f + entity.getId()) * 0.04f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.7f + entity.getId()) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.8f - 1.1f + entity.getId()) * (0.06f + move * 0.09f);
            this.capeUpper.xRot = Mth.clamp(0.14f + crouch + move * 0.52f + fallLift * 0.55f + windA, 0.08f, 1.28f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.28f + fallLift * 0.28f + windB, -0.18f, 0.72f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);
            this.skirtLeft.zRot = -0.08f - move * 0.08f;
            this.skirtRight.zRot = 0.08f + move * 0.08f;
        }
    }
}
