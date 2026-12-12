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
import net.minecraft.world.entity.LivingEntity;

/**
 * Кастомная 3D-модель «Сапог Небесного Зефира» на ногах игрока:
 * небесно-сапфировые сапоги с золотыми манжетами и анимированными золотыми крыльями по бокам щиколоток!
 */
public class ZephyrBootsArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("zephyr_boots"), "main");

    private final ModelPart rightWingTop;
    private final ModelPart rightWingLow;
    private final ModelPart leftWingTop;
    private final ModelPart leftWingLow;

    public ZephyrBootsArmorModel(ModelPart root) {
        super(root);
        this.rightWingTop = this.rightLeg.getChild("right_wing_top");
        this.rightWingLow = this.rightLeg.getChild("right_wing_low");
        this.leftWingTop = this.leftLeg.getChild("left_wing_top");
        this.leftWingLow = this.leftLeg.getChild("left_wing_low");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));

        // Правый крылатый сапог
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, 6.2F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.22F))
                        .texOffs(0, 12).addBox(-3.0F, 5.4F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.06F)),
                PartPose.offset(-1.9F, 12.0F, 0.0F));

        rightLeg.addOrReplaceChild("right_wing_top", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-0.5F, -3.2F, 0.0F, 1.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.85F, 8.2F, 0.5F, 0.28F, -0.36F, -0.18F));
        rightLeg.addOrReplaceChild("right_wing_low", CubeListBuilder.create()
                        .texOffs(16, 22).addBox(-0.5F, -1.6F, 0.0F, 1.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-2.75F, 9.6F, 0.8F, 0.06F, -0.28F, -0.10F));

        // Левый крылатый сапог
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-2.5F, 6.2F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.22F))
                        .texOffs(0, 12).mirror().addBox(-3.0F, 5.4F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.06F)),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        leftLeg.addOrReplaceChild("left_wing_top", CubeListBuilder.create()
                        .texOffs(0, 22).mirror().addBox(-0.5F, -3.2F, 0.0F, 1.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.85F, 8.2F, 0.5F, 0.28F, 0.36F, 0.18F));
        leftLeg.addOrReplaceChild("left_wing_low", CubeListBuilder.create()
                        .texOffs(16, 22).mirror().addBox(-0.5F, -1.6F, 0.0F, 1.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(2.75F, 9.6F, 0.8F, 0.06F, 0.28F, 0.10F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void animateWings(LivingEntity entity) {
        float timeSec = (System.currentTimeMillis() % 120000L) / 1000.0f;
        boolean airborne = !entity.onGround();
        float spd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.4f);

        float flapSpeed = airborne ? 14.0f : (3.6f + spd * 5.0f);
        float flapAmp = airborne ? 0.42f : (0.08f + spd * 0.16f);
        float flap = Mth.sin(timeSec * flapSpeed + entity.getId()) * flapAmp;
        float flapLow = Mth.sin(timeSec * flapSpeed - 0.65f + entity.getId()) * (flapAmp * 0.85f);

        this.rightWingTop.yRot = -0.36f - flap;
        this.rightWingTop.zRot = -0.18f - flap * 0.4f;
        this.rightWingLow.yRot = -0.28f - flapLow;

        this.leftWingTop.yRot = 0.36f + flap;
        this.leftWingTop.zRot = 0.18f + flap * 0.4f;
        this.leftWingLow.yRot = 0.28f + flapLow;
    }
}
