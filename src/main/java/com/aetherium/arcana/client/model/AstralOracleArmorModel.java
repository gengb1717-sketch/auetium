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
 * - Шляпа: широкие звёздные поля, 3-секционный изогнутый живой колпак, качающийся золотой звёздный кулон
 *   и тонкий вращающийся наклонный 8-гранный золотой обруч Сатурна!
 * - Кимоно: полуночно-индиговая мантия с вышивкой созвездий, широкие рукава-колокола,
 *   2 качающихся флакона эфира на поясе, распашные полы и 2-сегментный звёздный плащ!
 */
public class AstralOracleArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("astral_oracle_armor"), "main");

    private final ModelPart orbitRing;
    private final ModelPart hatSpire1;
    private final ModelPart hatSpire2;
    private final ModelPart starCharm;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart vialLeft;
    private final ModelPart vialRight;

    public AstralOracleArmorModel(ModelPart root) {
        super(root);
        this.orbitRing = this.head.getChild("orbit_ring");
        this.hatSpire1 = this.head.getChild("hat_spire1");
        this.hatSpire2 = this.hatSpire1.getChild("hat_spire2");
        this.starCharm = this.hatSpire2.getChild("star_charm");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.vialLeft = this.body.getChild("vial_left");
        this.vialRight = this.body.getChild("vial_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 2.2F, 9.0F, new CubeDeformation(0.08F))
                        .texOffs(38, 0).addBox(-7.5F, -8.3F, -7.5F, 15.0F, 1.0F, 15.0F, new CubeDeformation(0.15F))
                        .texOffs(60, 39).addBox(-4.5F, -10.3F, -4.5F, 9.0F, 1.8F, 9.0F, new CubeDeformation(0.16F))
                        .texOffs(96, 14).addBox(-1.5F, -10.9F, -5.2F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        PartDefinition spire1 = head.addOrReplaceChild("hat_spire1", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-3.5F, -4.5F, -3.5F, 7.0F, 4.5F, 7.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.0F, 0.2F, -0.18F, 0.0F, 0.14F));
        PartDefinition spire2 = spire1.addOrReplaceChild("hat_spire2", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-2.1F, -4.5F, -2.1F, 4.2F, 4.5F, 4.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.4F, -4.0F, 0.5F, -0.34F, 0.0F, 0.30F));

        // Маятниковый золотой кулон на кончике шляпы!
        spire2.addOrReplaceChild("star_charm", CubeListBuilder.create()
                        .texOffs(72, 20).addBox(-0.4F, 0.0F, -0.4F, 0.8F, 2.4F, 0.8F, new CubeDeformation(-0.15F))
                        .texOffs(96, 14).addBox(-1.0F, 2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(1.2F, -3.8F, 0.0F, 0.65F, 0.0F, -0.65F));

        // Замкнутый тонкий 8-гранный золотой обруч Сатурна
        PartDefinition orbit = head.addOrReplaceChild("orbit_ring", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, -12.6F, 0.2F, 0.22F, 0.0F, -0.24F));
        float r = 5.4F;
        for (int i = 0; i < 8; i++) {
            float ang = i * ((float) Math.PI / 4.0F);
            orbit.addOrReplaceChild("orb_s" + i, CubeListBuilder.create()
                            .texOffs(72, 20).addBox(-2.4F, -0.4F, -0.4F, 4.8F, 0.8F, 0.8F, new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(Mth.sin(ang) * r, 0.0F, Mth.cos(ang) * r, 0.0F, ang, 0.0F));
        }

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.26F))
                        .texOffs(86, 20).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(72, 20).addBox(-2.0F, 9.0F, -3.15F, 4.0F, 2.6F, 1.4F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        body.addOrReplaceChild("vial_left", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(3.2F, 10.6F, -2.75F));
        body.addOrReplaceChild("vial_right", CubeListBuilder.create()
                        .texOffs(112, 52).addBox(-0.8F, 0.0F, -0.8F, 1.6F, 3.2F, 1.6F, new CubeDeformation(-0.05F)),
                PartPose.offset(-3.2F, 10.6F, -2.75F));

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
            this.orbitRing.yRot = t * 1.15f;
            float breeze = Mth.sin(t * 2.3f + entity.getId()) * 0.04f;
            this.hatSpire1.xRot = -0.18f - move * 0.14f;
            this.hatSpire1.zRot = 0.14f + breeze;
            this.hatSpire2.xRot = -0.34f - move * 0.24f + Mth.cos(t * 3.2f) * 0.05f;
            this.hatSpire2.zRot = 0.30f + breeze * 1.3f;
            float pend = Mth.sin(t * 4.4f + entity.getId()) * (0.14f + move * 0.22f);
            this.starCharm.zRot = -0.65f + pend;
            this.starCharm.xRot = 0.65f + move * 0.25f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.5f + entity.getId()) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.6f - 1.0f + entity.getId()) * (0.06f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.50f + fallLift * 0.50f + windA, 0.08f, 1.25f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.28f + windB, -0.18f, 0.70f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);

            float vSw = Mth.sin(t * 4.0f + entity.getId()) * (0.06f + move * 0.18f);
            this.vialLeft.zRot = -vSw;
            this.vialRight.zRot = vSw;
        }
    }
}
