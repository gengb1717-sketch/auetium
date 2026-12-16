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

public class AshenLichArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("ashen_lich_armor"), "main");

    private final ModelPart chainLeft;
    private final ModelPart chainRight;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart hipBook;
    private final ModelPart vialA;
    private final ModelPart vialB;

    public AshenLichArmorModel(ModelPart root) {
        super(root);
        this.chainLeft = this.head.getChild("chain_left");
        this.chainRight = this.head.getChild("chain_right");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.hipBook = this.body.getChild("hip_book");
        this.vialA = this.body.getChild("vial_a");
        this.vialB = this.body.getChild("vial_b");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. КОРОНА ПОВЕЛИТЕЛЯ СМЕРТИ (7 изящных ступенчатых готических зубцов + пряжка + кристалл + 2-звенные цепи!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 2.2F, 9.0F, new CubeDeformation(0.24F))
                        .texOffs(8, 13).addBox(-2.0F, -9.8F, -5.15F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.08F))
                        .texOffs(0, 13).addBox(-1.0F, -9.3F, -5.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)),
                PartPose.ZERO);

        // Центральный высокий шпиль (2-ступенчатый, тонкий и острый!)
        head.addOrReplaceChild("spire_c1", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.85F, -4.4F, -0.7F, 1.7F, 4.4F, 1.4F, new CubeDeformation(-0.15F))
                        .texOffs(20, 13).addBox(-0.55F, -6.8F, -0.5F, 1.1F, 2.8F, 1.0F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(0.0F, -9.2F, -4.65F, 0.14F, 0.0F, 0.0F));
        // 4 боковых зубца короны разной высоты и наклона
        head.addOrReplaceChild("spire_fl", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.7F, -4.2F, -0.6F, 1.4F, 4.2F, 1.2F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(2.7F, -8.7F, -4.1F, 0.12F, 0.25F, 0.18F));
        head.addOrReplaceChild("spire_fr", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.7F, -4.2F, -0.6F, 1.4F, 4.2F, 1.2F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-2.7F, -8.7F, -4.1F, 0.12F, -0.25F, -0.18F));
        head.addOrReplaceChild("spire_ml", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.75F, -4.8F, -0.65F, 1.5F, 4.8F, 1.3F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(4.4F, -8.5F, -1.2F, -0.20F, 0.12F, 0.34F));
        head.addOrReplaceChild("spire_mr", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.75F, -4.8F, -0.65F, 1.5F, 4.8F, 1.3F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-4.4F, -8.5F, -1.2F, -0.20F, -0.12F, -0.34F));
        head.addOrReplaceChild("spire_bl", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.65F, -3.6F, -0.6F, 1.3F, 3.6F, 1.2F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(3.8F, -8.5F, 2.8F, -0.40F, 0.0F, 0.28F));
        head.addOrReplaceChild("spire_br", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.65F, -3.6F, -0.6F, 1.3F, 3.6F, 1.2F, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(-3.8F, -8.5F, 2.8F, -0.40F, 0.0F, -0.28F));

        // 2 качающиеся височные цепи с кристаллами-каплями
        head.addOrReplaceChild("chain_left", CubeListBuilder.create()
                        .texOffs(30, 13).addBox(-0.55F, 0.0F, -0.4F, 1.1F, 4.2F, 0.8F, new CubeDeformation(-0.18F))
                        .texOffs(0, 13).addBox(-0.8F, 3.9F, -0.5F, 1.6F, 1.6F, 1.0F, new CubeDeformation(-0.22F)),
                PartPose.offset(4.65F, -6.9F, -1.8F));
        head.addOrReplaceChild("chain_right", CubeListBuilder.create()
                        .texOffs(30, 13).mirror().addBox(-0.55F, 0.0F, -0.4F, 1.1F, 4.2F, 0.8F, new CubeDeformation(-0.18F))
                        .texOffs(0, 13).addBox(-0.8F, 3.9F, -0.5F, 1.6F, 1.6F, 1.0F, new CubeDeformation(-0.22F)),
                PartPose.offset(-4.65F, -6.9F, -1.8F));

        // 2. МАНТИЯ ПОВЕЛИТЕЛЯ СМЕРТИ (3 пары 3D костяных застёжек-рёбер, гримуар на поясе, 2 флакона душ, 5-частный воротник!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.25F))
                        // 3D брошь на груди + сияющий кристалл душ
                        .texOffs(68, 21).addBox(-1.5F, 1.5F, -3.12F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(0, 13).addBox(-1.0F, 2.0F, -3.50F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.22F))
                        // 3 пары объёмных 3D костяных застёжек-рёбер по бокам груди!
                        .texOffs(112, 21).addBox(-4.2F, 1.8F, -3.02F, 2.8F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        .texOffs(112, 21).addBox(1.4F, 1.8F, -3.02F, 2.8F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        .texOffs(112, 21).addBox(-3.9F, 4.2F, -3.02F, 2.6F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        .texOffs(112, 21).addBox(1.3F, 4.2F, -3.02F, 2.6F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        .texOffs(112, 21).addBox(-3.4F, 6.6F, -3.02F, 2.2F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        .texOffs(112, 21).addBox(1.2F, 6.6F, -3.02F, 2.2F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
                        // Объёмная 3D-пряжка на поясе
                        .texOffs(78, 21).addBox(-1.5F, 9.2F, -3.18F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.ZERO);

        // Подвесной мини-гримуар некроманта на правом бедре + 2 стеклянных флакона душ на левом!
        body.addOrReplaceChild("hip_book", CubeListBuilder.create()
                        .texOffs(100, 21).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 3.8F, 1.8F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.3F, 10.2F, -2.5F, 0.08F, -0.22F, -0.10F));
        body.addOrReplaceChild("vial_a", CubeListBuilder.create()
                        .texOffs(88, 21).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.12F)),
                PartPose.offset(-3.5F, 10.2F, -2.95F));
        body.addOrReplaceChild("vial_b", CubeListBuilder.create()
                        .texOffs(94, 21).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F)),
                PartPose.offset(-2.1F, 10.5F, -2.95F));

        // Высокий распахнутый готический воротник (задний + острый центральный пик + боковые лацканы!)
        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(30, 21).addBox(-5.0F, -4.4F, 0.0F, 10.0F, 4.4F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.35F, -0.32F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(54, 21).addBox(-0.5F, -4.2F, -2.5F, 1.0F, 4.2F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.65F, 0.5F, 0.35F, -0.10F, 0.22F, 0.30F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(54, 21).mirror().addBox(-0.5F, -4.2F, -2.5F, 1.0F, 4.2F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.65F, 0.5F, 0.35F, -0.10F, -0.22F, -0.30F));

        // Распашные полы мантии + 2-сегментный рваный плащ с гербом черепа на спине!
        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(0, 40).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(22, 40).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(50, 40).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. 3-ЯРУСНЫЕ ГОТИЧЕСКИЕ ШИПАСТЫЕ НАПЛЕЧНИКИ И ШИРОКИЕ РУННЫЕ МАНЖЕТЫ!
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(82, 40).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.16F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(108, 40).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));
        rArm.addOrReplaceChild("p_r_spike", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.65F, -3.8F, -0.65F, 1.3F, 3.8F, 1.3F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-3.6F, -2.2F, 0.0F, 0.0F, 0.0F, -0.52F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 56).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 56).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(82, 40).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.16F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(108, 40).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));
        lArm.addOrReplaceChild("p_l_spike", CubeListBuilder.create()
                        .texOffs(20, 13).mirror().addBox(-0.65F, -3.8F, -0.65F, 1.3F, 3.8F, 1.3F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(3.6F, -2.2F, 0.0F, 0.0F, 0.0F, 0.52F));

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
            float sway = Mth.sin(t * 3.8f + entity.getId()) * (0.08f + move * 0.16f);
            this.chainLeft.zRot = -0.06f + sway;
            this.chainRight.zRot = 0.06f + sway;
            this.chainLeft.xRot = move * 0.22f;
            this.chainRight.xRot = move * 0.22f;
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

            float sw = Mth.sin(t * 4.0f + entity.getId()) * (0.05f + move * 0.16f);
            this.hipBook.zRot = -0.10f + sw * 0.7f;
            this.vialA.zRot = -sw;
            this.vialB.zRot = sw * 1.15f;
        }
    }
}
