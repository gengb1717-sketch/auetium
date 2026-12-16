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

public class AstralOracleArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("astral_oracle_armor"), "main");

    private final ModelPart orbitRing;
    private final ModelPart spire1;
    private final ModelPart spire2;
    private final ModelPart spire3;
    private final ModelPart starCharm;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart sleeveRibbonL;
    private final ModelPart sleeveRibbonR;

    public AstralOracleArmorModel(ModelPart root) {
        super(root);
        this.orbitRing = this.head.getChild("orbit_ring");
        this.spire1 = this.head.getChild("spire1");
        this.spire2 = this.spire1.getChild("spire2");
        this.spire3 = this.spire2.getChild("spire3");
        this.starCharm = this.spire3.getChild("star_charm");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.sleeveRibbonL = this.leftArm.getChild("sleeve_ribbon_l");
        this.sleeveRibbonR = this.rightArm.getChild("sleeve_ribbon_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. ШЛЯПА ЗВЁЗДНОГО ОРАКУЛА (фигурные волнистые поля + 3-секционный изогнутый колпак + кулон + тонкое 12-сегм. кольцо!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.05F))
                        .texOffs(38, 0).addBox(-7.0F, -8.3F, -7.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.15F))
                        .texOffs(0, 0).addBox(-4.5F, -10.3F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.20F))
                        .texOffs(8, 13).addBox(-2.0F, -10.8F, -5.25F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(0, 13).addBox(-1.0F, -10.3F, -5.65F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.08F)),
                PartPose.ZERO);

        // Изогнутые передний и задний козырьки полей (как у Шляпы Волшебника!)
        head.addOrReplaceChild("brim_front", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-6.0F, -0.5F, -2.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, -6.9F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("brim_back", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-6.0F, -0.5F, 0.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, 6.9F, 0.16F, 0.0F, 0.0F));

        // 3-секционный плавно изгибающийся колпак с качающимся золотым кулоном!
        PartDefinition s1 = head.addOrReplaceChild("spire1", CubeListBuilder.create()
                        .texOffs(96, 4).addBox(-3.6F, -3.8F, -3.6F, 7.2F, 3.8F, 7.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, -0.12F, 0.0F, 0.06F));
        PartDefinition s2 = s1.addOrReplaceChild("spire2", CubeListBuilder.create()
                        .texOffs(96, 4).addBox(-2.5F, -3.8F, -2.5F, 5.0F, 3.8F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.2F, -3.4F, 0.3F, -0.24F, 0.0F, 0.18F));
        PartDefinition s3 = s2.addOrReplaceChild("spire3", CubeListBuilder.create()
                        .texOffs(96, 4).addBox(-1.3F, -3.4F, -1.3F, 2.6F, 3.4F, 2.6F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.3F, -3.2F, 0.4F, -0.32F, 0.0F, 0.34F));

        s3.addOrReplaceChild("star_charm", CubeListBuilder.create()
                        .texOffs(30, 13).addBox(-0.4F, 0.0F, -0.4F, 0.8F, 2.2F, 0.8F, new CubeDeformation(-0.18F))
                        .texOffs(0, 13).addBox(-0.9F, 2.0F, -0.5F, 1.8F, 1.8F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.9F, -2.8F, 0.0F, 0.72F, 0.0F, -0.74F));

        // Тончайшее 12-сегментное золотое орбитальное кольцо с 2 маленькими звёздами-бусинами!
        PartDefinition orbit = head.addOrReplaceChild("orbit_ring", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-0.8F, -0.8F, -6.2F, 1.6F, 1.6F, 1.6F, new CubeDeformation(-0.22F))
                        .texOffs(0, 13).addBox(-0.8F, -0.8F, 4.6F, 1.6F, 1.6F, 1.6F, new CubeDeformation(-0.22F)),
                PartPose.offsetAndRotation(0.0F, -12.4F, 0.2F, 0.22F, 0.0F, -0.22F));
        float r = 5.4F;
        for (int i = 0; i < 12; i++) {
            float ang = i * ((float) Math.PI / 6.0F);
            orbit.addOrReplaceChild("or_" + i, CubeListBuilder.create()
                            .texOffs(78, 21).addBox(-1.55F, -0.32F, -0.32F, 3.1F, 0.64F, 0.64F, new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(Mth.sin(ang) * r, 0.0F, Mth.cos(ang) * r, 0.0F, ang, 0.0F));
        }

        // 2. ЗВЁЗДНОЕ КИМОНО ОРАКУЛА (вышивка, пояс-оби с 3D-бантом на спине, 2 флакона, книга + 2-сегм. плащ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.25F))
                        .texOffs(68, 21).addBox(-1.5F, 1.4F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(78, 21).addBox(-1.5F, 9.2F, -3.18F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.06F))
                        .texOffs(88, 21).addBox(-3.5F, 10.2F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
                        .texOffs(94, 21).addBox(-2.1F, 10.5F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F))
                        // 3D-бант пояса-оби на пояснице сзади!
                        .texOffs(90, 56).addBox(-3.2F, 8.6F, 2.55F, 6.4F, 3.6F, 2.0F, new CubeDeformation(0.02F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hip_book", CubeListBuilder.create()
                        .texOffs(100, 21).addBox(-1.4F, 0.0F, -0.9F, 2.8F, 3.8F, 1.8F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.3F, 10.2F, -2.5F, 0.08F, -0.22F, -0.10F));

        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 21).addBox(-5.0F, -3.8F, 0.0F, 10.0F, 3.8F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.35F, -0.28F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(54, 21).addBox(-0.5F, -3.8F, -2.5F, 1.0F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.65F, 0.5F, 0.35F, -0.10F, 0.22F, 0.28F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(54, 21).mirror().addBox(-0.5F, -3.8F, -2.5F, 1.0F, 3.8F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.65F, 0.5F, 0.35F, -0.10F, -0.22F, -0.28F));

        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.09F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.09F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(22, 40).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(50, 40).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. ШИРОКИЕ РУКАВА-КОЛОКОЛА КИМОНО + КАЧАЮЩИЕСЯ ШЁЛКОВЫЕ ЛЕНТЫ РУКАВОВ!
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 7.6F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).addBox(-4.1F, 5.6F, -3.1F, 6.2F, 3.4F, 6.2F, new CubeDeformation(0.06F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(82, 40).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(108, 40).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));
        rArm.addOrReplaceChild("sleeve_ribbon_r", CubeListBuilder.create()
                        .texOffs(72, 56).addBox(-0.4F, 0.0F, -1.5F, 0.8F, 5.2F, 3.0F, new CubeDeformation(-0.10F)),
                PartPose.offset(-3.7F, 7.8F, 0.8F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 56).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 7.6F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).mirror().addBox(-2.1F, 5.6F, -3.1F, 6.2F, 3.4F, 6.2F, new CubeDeformation(0.06F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(82, 40).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(108, 40).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));
        lArm.addOrReplaceChild("sleeve_ribbon_l", CubeListBuilder.create()
                        .texOffs(72, 56).mirror().addBox(-0.4F, 0.0F, -1.5F, 0.8F, 5.2F, 3.0F, new CubeDeformation(-0.10F)),
                PartPose.offset(3.7F, 7.8F, 0.8F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f);

        if (slot == EquipmentSlot.HEAD) {
            this.orbitRing.yRot = t * 1.10f;
            float breeze = Mth.sin(t * 2.2f + entity.getId()) * 0.04f;
            float lag = move * 0.14f;
            this.spire1.xRot = -0.12f - lag * 0.25f;
            this.spire1.zRot = 0.06f + breeze * 0.6f;
            this.spire2.xRot = -0.24f - lag * 0.45f;
            this.spire2.zRot = 0.18f + breeze * 0.9f;
            this.spire3.xRot = -0.32f - lag * 0.60f + Mth.cos(t * 3.3f) * 0.05f;
            this.spire3.zRot = 0.34f + breeze * 1.2f;
            float pend = Mth.sin(t * 4.4f + entity.getId()) * (0.14f + move * 0.22f);
            this.starCharm.zRot = -0.74f + pend;
            this.starCharm.xRot = 0.72f + lag * 0.35f;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(t * 2.5f + entity.getId()) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.6f - 1.0f + entity.getId()) * (0.06f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.50f + fallLift * 0.50f + windA, 0.08f, 1.25f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.28f + windB, -0.18f, 0.70f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);

            float ribSw = Mth.sin(t * 3.4f + entity.getId()) * (0.10f + move * 0.20f);
            this.sleeveRibbonL.xRot = 0.14f + move * 0.32f + ribSw;
            this.sleeveRibbonR.xRot = 0.14f + move * 0.32f - ribSw;
        }
    }
}
