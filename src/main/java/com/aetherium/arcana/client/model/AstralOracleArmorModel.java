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
 * 3D-модель 2-частного комплекта «Звёздный Оракул» (Шляпа + Звёздное Кимоно, 128x128 UV):
 * - Шляпа: широкие звёздные поля с мягкой волной, приземистый загнутый колпак с аметистовой пряжкой
 *   и тонкий замкнутый золотой 8-гранный орбитальный обруч вокруг колпака!
 * - Кимоно: полуночно-звёздная мантия со складками и вышивкой созвездий, широкие рукава-колокола,
 *   пояс-оби с пряжкой, распашные длинные полы и 2-сегментный звёздный плащ!
 */
public class AstralOracleArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("astral_oracle_armor"), "main");

    private final ModelPart orbitRing;
    private final ModelPart hatSpire;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;

    public AstralOracleArmorModel(ModelPart root) {
        super(root);
        this.orbitRing = this.head.getChild("orbit_ring");
        this.hatSpire = this.head.getChild("hat_spire");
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

        // 1. ШЛЯПА ЗВЁЗДНОГО ОРАКУЛА (элегантные широкие звёздные поля + загнутый колпак + тонкое золотое кольцо!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 2.2F, 9.0F, new CubeDeformation(0.08F))
                        .texOffs(38, 0).addBox(-7.5F, -8.3F, -7.5F, 15.0F, 1.0F, 15.0F, new CubeDeformation(0.15F))
                        .texOffs(60, 39).addBox(-4.5F, -10.3F, -4.5F, 9.0F, 1.8F, 9.0F, new CubeDeformation(0.16F))
                        .texOffs(96, 14).addBox(-1.5F, -10.9F, -5.2F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        PartDefinition spire = head.addOrReplaceChild("hat_spire", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-3.5F, -4.5F, -3.5F, 7.0F, 4.5F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.0F, 0.2F, -0.18F, 0.0F, 0.14F));
        spire.addOrReplaceChild("hat_spire_tip", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-2.2F, -4.5F, -2.2F, 4.4F, 4.5F, 4.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.4F, -4.0F, 0.5F, -0.34F, 0.0F, 0.30F));

        // Замкнутый тонкий 8-гранный золотой орбитальный обруч, наклонно опоясывающий колпак шляпы!
        PartDefinition orbit = head.addOrReplaceChild("orbit_ring", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -12.6F, 0.2F, 0.22F, 0.0F, -0.24F));
        float r = 5.4F;
        for (int i = 0; i < 8; i++) {
            float ang = i * ((float) Math.PI / 4.0F);
            float sx = Mth.sin(ang) * r;
            float sz = Mth.cos(ang) * r;
            orbit.addOrReplaceChild("orb_s" + i, CubeListBuilder.create()
                            .texOffs(72, 20).addBox(-2.4F, -0.4F, -0.4F, 4.8F, 0.8F, 0.8F, new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(sx, 0.0F, sz, 0.0F, ang, 0.0F));
        }

        // 2. ЗВЁЗДНОЕ КИМОНО ОРАКУЛА (струящееся полуночно-индиговое одеяние + 2-сегментный звёздный плащ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.26F))
                        .texOffs(86, 20).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.15F, 4.0F, 2.6F, 1.4F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 20).addBox(-5.0F, -3.8F, 0.0F, 10.0F, 3.8F, 1.4F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.3F, -0.28F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-0.6F, -3.8F, -2.5F, 1.4F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.6F, 0.5F, 0.3F, -0.10F, 0.22F, 0.28F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(56, 20).mirror().addBox(-0.8F, -3.8F, -2.5F, 1.4F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.6F, 0.5F, 0.3F, -0.10F, -0.22F, -0.28F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(96, 22).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.5F, 5.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.10F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(96, 22).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.5F, 5.0F, new CubeDeformation(0.18F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.10F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(28, 39).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. ШИРОКИЕ ВОСТОЧНЫЕ РУКАВА-КОЛОКОЛА КИМОНО + ЗОЛОТЫЕ НАПЛЕЧНИКИ
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 7.5F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 52).addBox(-4.2F, 5.4F, -3.2F, 6.4F, 3.8F, 6.4F, new CubeDeformation(0.06F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-3.8F, -2.6F, -3.0F, 6.0F, 2.8F, 6.0F, new CubeDeformation(0.14F)),
                PartPose.offsetAndRotation(-0.2F, -0.3F, 0.0F, 0.0F, 0.0F, -0.12F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 52).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 7.5F, 5.0F, new CubeDeformation(0.20F))
                        .texOffs(22, 52).mirror().addBox(-2.2F, 5.4F, -3.2F, 6.4F, 3.8F, 6.4F, new CubeDeformation(0.06F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(60, 39).mirror().addBox(-2.2F, -2.6F, -3.0F, 6.0F, 2.8F, 6.0F, new CubeDeformation(0.14F)),
                PartPose.offsetAndRotation(0.2F, -0.3F, 0.0F, 0.0F, 0.0F, 0.12F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);

        if (slot == EquipmentSlot.HEAD) {
            this.orbitRing.yRot = t * 1.05f;
            this.hatSpire.xRot = -0.18f - move * 0.16f + Mth.sin(t * 2.4f) * 0.03f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.5f + entity.getId()) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.6f - 1.0f + entity.getId()) * (0.06f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.50f + fallLift * 0.50f + windA, 0.08f, 1.25f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.28f + windB, -0.18f, 0.70f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);
        }
    }
}
