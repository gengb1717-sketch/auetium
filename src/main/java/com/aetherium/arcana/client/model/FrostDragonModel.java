package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.FrostDragonEntity;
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

public class FrostDragonModel extends HierarchicalModel<FrostDragonEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("frost_dragon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck1, neck2, head, jaw;
    private final ModelPart wingLIn, wingLOut, wingRIn, wingROut;
    private final ModelPart tail1, tail2, tail3, tail4;
    private final ModelPart legFL, legFR, legBL, legBR;

    public FrostDragonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck1 = this.body.getChild("neck1");
        this.neck2 = this.neck1.getChild("neck2");
        this.head = this.neck2.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.wingLIn = this.body.getChild("wing_l_in");
        this.wingLOut = this.wingLIn.getChild("wing_l_out");
        this.wingRIn = this.body.getChild("wing_r_in");
        this.wingROut = this.wingRIn.getChild("wing_r_out");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.legFL = this.body.getChild("leg_fl");
        this.legFR = this.body.getChild("leg_fr");
        this.legBL = this.body.getChild("leg_bl");
        this.legBR = this.body.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. МАССИВНЫЙ МУСКУЛИСТЫЙ ТОРС (Minecraft +Z = назад, -Z = вперёд!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -5.0F, -11.0F, 14.0F, 10.0F, 22.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 34).addBox(-6.0F, 4.2F, -9.0F, 12.0F, 3.0F, 18.0F, new CubeDeformation(-0.1F))
                        // Серебряно-ледяное седло на спине для наездника!
                        .texOffs(86, 86).addBox(-5.0F, -6.8F, -4.5F, 10.0F, 2.2F, 10.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 12.0F, 0.0F));

        // 3 кристальных спинных гребня вдоль хребта!
        for (int i = 0; i < 3; i++) {
            body.addOrReplaceChild("spine_" + i, CubeListBuilder.create()
                            .texOffs(0, 58).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.15F)),
                    PartPose.offsetAndRotation(0.0F, -4.5F, -6.5F + i * 7.0F, -0.45F, 0.0F, 0.0F));
        }

        // 2. ИЗЯЩНАЯ 2-СЕГМЕНТНАЯ ШЕЯ + РОГАТАЯ ГОЛОВА + ПОДВИЖНАЯ ЧЕЛЮСТЬ (направлена в -Z!)
        PartDefinition n1 = body.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-3.5F, -3.5F, -9.0F, 7.0F, 7.0F, 9.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 58).addBox(-0.8F, -7.2F, -5.5F, 1.6F, 5.0F, 1.6F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -10.5F, -0.26F, 0.0F, 0.0F));

        PartDefinition n2 = n1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-3.0F, -3.2F, -9.0F, 6.0F, 6.4F, 9.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 58).addBox(-0.8F, -6.8F, -5.5F, 1.6F, 4.8F, 1.6F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, -8.5F, -0.10F, 0.0F, 0.0F));

        PartDefinition head = n2.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 18).addBox(-5.0F, -4.2F, -10.0F, 10.0F, 7.0F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(62, 37).addBox(-3.5F, -2.6F, -18.5F, 7.0F, 4.4F, 9.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -8.2F, 0.34F, 0.0F, 0.0F));

        // 4 величественных кристальных рога-короны, загнутых назад от черепа!
        head.addOrReplaceChild("horn_l1", CubeListBuilder.create()
                        .texOffs(0, 58).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.4F, -3.5F, -2.0F, -0.92F, 0.25F, 0.28F));
        head.addOrReplaceChild("horn_r1", CubeListBuilder.create()
                        .texOffs(0, 58).mirror().addBox(-1.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.4F, -3.5F, -2.0F, -0.92F, -0.25F, -0.28F));
        head.addOrReplaceChild("horn_l2", CubeListBuilder.create()
                        .texOffs(0, 58).addBox(-0.8F, -8.0F, -0.8F, 1.6F, 8.0F, 1.6F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(4.6F, -1.0F, -2.2F, -1.05F, 0.48F, 0.55F));
        head.addOrReplaceChild("horn_r2", CubeListBuilder.create()
                        .texOffs(0, 58).mirror().addBox(-0.8F, -8.0F, -0.8F, 1.6F, 8.0F, 1.6F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(-4.6F, -1.0F, -2.2F, -1.05F, -0.48F, -0.55F));

        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(96, 37).addBox(-3.0F, -0.2F, -8.5F, 6.0F, 2.6F, 8.5F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.6F, -9.5F, 0.08F, 0.0F, 0.0F));

        // 3. ОГРОМНЫЕ 2-СЕГМЕНТНЫЕ ПОЛУПРОЗРАЧНЫЕ ЛЕДЯНЫЕ КРЫЛЬЯ (размах ~13 блоков при scale 1.85!)
        PartDefinition wLI = body.addOrReplaceChild("wing_l_in", CubeListBuilder.create()
                        .texOffs(0, 78).addBox(0.0F, -1.5F, -2.0F, 22.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 86).addBox(0.0F, -0.4F, 0.5F, 22.0F, 0.8F, 18.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.5F, -3.5F, -6.5F, 0.05F, -0.10F, -0.18F));
        wLI.addOrReplaceChild("wing_l_out", CubeListBuilder.create()
                        .texOffs(52, 78).addBox(0.0F, -1.0F, -1.5F, 24.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 107).addBox(0.0F, -0.35F, 0.0F, 26.0F, 0.7F, 16.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(21.5F, 0.0F, -0.2F, 0.0F, -0.18F, 0.16F));

        PartDefinition wRI = body.addOrReplaceChild("wing_r_in", CubeListBuilder.create()
                        .texOffs(0, 78).mirror().addBox(-22.0F, -1.5F, -2.0F, 22.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 86).mirror().addBox(-22.0F, -0.4F, 0.5F, 22.0F, 0.8F, 18.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.5F, -3.5F, -6.5F, 0.05F, 0.10F, 0.18F));
        wRI.addOrReplaceChild("wing_r_out", CubeListBuilder.create()
                        .texOffs(52, 78).mirror().addBox(-24.0F, -1.0F, -1.5F, 24.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 107).mirror().addBox(-26.0F, -0.35F, 0.0F, 26.0F, 0.7F, 16.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-21.5F, 0.0F, -0.2F, 0.0F, 0.18F, -0.16F));

        // 4. ДЛИННЫЙ 4-СЕГМЕНТНЫЙ ИЗВИВАЮЩИЙСЯ ХВОСТ + КРИСТАЛЬНОЕ РОМБОВИДНОЕ ПЕРО (направлен в +Z!)
        PartDefinition t1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(10, 58).addBox(-3.2F, -3.0F, 0.0F, 6.4F, 6.0F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 58).addBox(-0.8F, -6.2F, 4.0F, 1.6F, 4.2F, 1.6F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 10.5F, -0.05F, 0.0F, 0.0F));
        PartDefinition t2 = t1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(10, 58).addBox(-2.5F, -2.4F, 0.0F, 5.0F, 4.8F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 58).addBox(-0.7F, -5.2F, 4.0F, 1.4F, 3.6F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offset(0.0F, 0.0F, 9.6F));
        PartDefinition t3 = t2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(10, 58).addBox(-1.8F, -1.8F, 0.0F, 3.6F, 3.6F, 10.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 9.6F));
        t3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(10, 58).addBox(-1.2F, -1.2F, 0.0F, 2.4F, 2.4F, 9.0F, new CubeDeformation(0.0F))
                        .texOffs(44, 58).addBox(-4.5F, -0.6F, 5.5F, 9.0F, 1.2F, 11.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 0.0F, 9.4F));

        // 5. 4 СИЛЬНЫЕ ЛАПЫ (поджаты назад в полёте, слегка покачиваются!)
        body.addOrReplaceChild("leg_fl", CubeListBuilder.create()
                        .texOffs(82, 58).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(106, 58).addBox(-2.0F, 8.2F, -1.5F, 4.0F, 7.5F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.2F, 3.2F, -6.5F, 0.58F, 0.0F, -0.18F));
        body.addOrReplaceChild("leg_fr", CubeListBuilder.create()
                        .texOffs(82, 58).mirror().addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(106, 58).mirror().addBox(-2.0F, 8.2F, -1.5F, 4.0F, 7.5F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.2F, 3.2F, -6.5F, 0.58F, 0.0F, 0.18F));
        body.addOrReplaceChild("leg_bl", CubeListBuilder.create()
                        .texOffs(82, 58).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.5F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(106, 58).addBox(-2.0F, 8.6F, -1.5F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(6.2F, 3.5F, 6.5F, 0.72F, 0.0F, -0.18F));
        body.addOrReplaceChild("leg_br", CubeListBuilder.create()
                        .texOffs(82, 58).mirror().addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.5F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(106, 58).mirror().addBox(-2.0F, 8.6F, -1.5F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-6.2F, 3.5F, 6.5F, 0.72F, 0.0F, 0.18F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FrostDragonEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float t = ageInTicks * 0.22f;
        // Величественные плавные взмахи огромных 2-сегментных крыльев!
        float flap = Mth.sin(t);
        float flapOuter = Mth.sin(t - 0.85f);
        this.body.y = 12.0f + Mth.sin(t - 0.5f) * 2.2f;

        this.wingLIn.zRot = -0.18f + flap * 0.56f;
        this.wingLOut.zRot = 0.16f + flapOuter * 0.52f;
        this.wingRIn.zRot = 0.18f - flap * 0.56f;
        this.wingROut.zRot = -0.16f - flapOuter * 0.52f;

        // S-образное живое извивание 4-сегментного хвоста!
        this.tail1.yRot = Mth.sin(t * 0.75f) * 0.18f;
        this.tail2.yRot = Mth.sin(t * 0.75f - 0.7f) * 0.22f;
        this.tail3.yRot = Mth.sin(t * 0.75f - 1.4f) * 0.26f;
        this.tail4.yRot = Mth.sin(t * 0.75f - 2.1f) * 0.30f;
        this.tail1.xRot = -0.05f + Mth.cos(t) * 0.08f;
        this.tail2.xRot = Mth.cos(t - 0.6f) * 0.10f;

        // Шея, голова и широкое раскрытие пасти во время морозного дыхания!
        boolean breathing = entity.isBreathing();
        float yawRad = Mth.clamp(netHeadYaw * 0.01745f, -0.65f, 0.65f);
        float pitchRad = Mth.clamp(headPitch * 0.01745f, -0.45f, 0.45f);
        this.neck1.yRot = yawRad * 0.4f;
        this.neck2.yRot = yawRad * 0.4f;
        this.head.yRot = yawRad * 0.35f;
        this.neck1.xRot = (breathing ? -0.08f : -0.26f) + Mth.sin(t - 0.4f) * 0.05f + pitchRad * 0.3f;
        this.head.xRot = (breathing ? 0.12f : 0.34f) + pitchRad * 0.45f;
        this.jaw.xRot = breathing ? (0.68f + Mth.sin(ageInTicks * 0.85f) * 0.10f) : (0.08f + Mth.sin(t * 0.6f) * 0.04f);

        // Поджатые лапы слегка покачиваются в такт взмахам
        float legSw = flap * 0.10f;
        this.legFL.xRot = 0.58f + legSw;
        this.legFR.xRot = 0.58f + legSw;
        this.legBL.xRot = 0.72f - legSw;
        this.legBR.xRot = 0.72f - legSw;
    }
}
