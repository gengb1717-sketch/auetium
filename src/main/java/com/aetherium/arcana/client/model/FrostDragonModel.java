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

/**
 * Величественная скульптурная 3D-модель Ледяного Дракона (v0.42.0 — 256x256 UV):
 * - Обтекаемое тело «песочные часы» (широкая мускулистая грудь + узкая талия) + светлое жемчужное брюхо + 6 спинных кристаллов
 * - Изящная 4-сегментная S-образная шея с горловыми пластинами и гребнями
 * - Рельефная голова: надбровные дуги, длинная сужающаяся морда, носовой гребень, клыки, 2-сегментные изогнутые рога и ушные плавники
 * - Исполинские 2-сегментные крылья (размах ~19 бл.) с 4 расходящимися крыловыми пальцами, когтем-шпорой и полупрозрачными перепонками!
 * - Длинный гибкий 6-сегментный хвост с 3-лопастным кристальным веером на конце!
 */
public class FrostDragonModel extends HierarchicalModel<FrostDragonEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("frost_dragon"), "main");

    private final ModelPart root;
    private final ModelPart chest;
    private final ModelPart waist;
    private final ModelPart neck1, neck2, neck3, neck4, head, jaw;
    private final ModelPart wingLIn, wingLOut, wingRIn, wingROut;
    private final ModelPart tail1, tail2, tail3, tail4, tail5, tail6;
    private final ModelPart legFL, legFR, legBL, legBR;

    public FrostDragonModel(ModelPart root) {
        this.root = root;
        this.chest = root.getChild("chest");
        this.waist = this.chest.getChild("waist");
        this.neck1 = this.chest.getChild("neck1");
        this.neck2 = this.neck1.getChild("neck2");
        this.neck3 = this.neck2.getChild("neck3");
        this.neck4 = this.neck3.getChild("neck4");
        this.head = this.neck4.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.wingLIn = this.chest.getChild("wing_l_in");
        this.wingLOut = this.wingLIn.getChild("wing_l_out");
        this.wingRIn = this.chest.getChild("wing_r_in");
        this.wingROut = this.wingRIn.getChild("wing_r_out");
        this.tail1 = this.waist.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.tail4 = this.tail3.getChild("tail4");
        this.tail5 = this.tail4.getChild("tail5");
        this.tail6 = this.tail5.getChild("tail6");
        this.legFL = this.chest.getChild("leg_fl");
        this.legFR = this.chest.getChild("leg_fr");
        this.legBL = this.waist.getChild("leg_bl");
        this.legBR = this.waist.getChild("leg_br");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. ШИРОКАЯ МУСКУЛИСТАЯ ГРУДЬ (-Z = вперёд, +Z = назад)
        PartDefinition chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -6.0F, -9.0F, 16.0F, 12.0F, 16.0F, new CubeDeformation(0.0F))
                        .texOffs(118, 0).addBox(-6.0F, 5.2F, -8.5F, 12.0F, 3.0F, 18.0F, new CubeDeformation(-0.15F))
                        // Сияющий нагрудный кристалл-сердце!
                        .texOffs(34, 48).addBox(-2.0F, -1.5F, -10.2F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F))
                        // Изящное серебряно-сапфировое седло на спине
                        .texOffs(180, 0).addBox(-5.5F, -7.8F, -5.5F, 11.0F, 2.2F, 12.0F, new CubeDeformation(-0.10F)),
                PartPose.offset(0.0F, 12.0F, -2.0F));

        // 3 высоких спинных кристальных шипа на груди
        for (int i = 0; i < 3; i++) {
            float sh = 9.0F - i * 1.1F;
            chest.addOrReplaceChild("cspine_" + i, CubeListBuilder.create()
                            .texOffs(16, 48).addBox(-1.0F, -sh, -1.5F, 2.0F, sh, 3.0F, new CubeDeformation(-0.15F)),
                    PartPose.offsetAndRotation(0.0F, -5.2F, -6.8F + i * 5.8F, -0.52F, 0.0F, 0.0F));
        }

        // Узкая гибкая талия/бедра (эффект стройного хищного тела!)
        PartDefinition waist = chest.addOrReplaceChild("waist", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-5.5F, -4.5F, 0.0F, 11.0F, 9.0F, 14.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, 6.2F, -0.06F, 0.0F, 0.0F));
        for (int i = 0; i < 3; i++) {
            float sh = 6.6F - i * 0.9F;
            waist.addOrReplaceChild("wspine_" + i, CubeListBuilder.create()
                            .texOffs(16, 48).addBox(-0.85F, -sh, -1.2F, 1.7F, sh, 2.4F, new CubeDeformation(-0.15F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 2.2F + i * 4.5F, -0.54F, 0.0F, 0.0F));
        }

        // 2. ИЗЯЩНАЯ 4-СЕГМЕНТНАЯ S-ОБРАЗНАЯ ШЕЯ С ГОРЛОВЫМИ ПЛАСТИНАМИ И ГРЕБНЯМИ!
        PartDefinition n1 = chest.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-3.8F, -3.6F, -7.8F, 7.6F, 7.2F, 8.0F, new CubeDeformation(0.0F))
                        .texOffs(32, 30).addBox(-2.5F, 3.2F, -7.5F, 5.0F, 2.0F, 7.6F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, -8.2F, -0.44F, 0.0F, 0.0F));
        n1.addOrReplaceChild("ns1", CubeListBuilder.create()
                        .texOffs(16, 48).addBox(-0.8F, -5.6F, -1.0F, 1.6F, 5.6F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, -4.0F, -0.58F, 0.0F, 0.0F));

        PartDefinition n2 = n1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-3.4F, -3.3F, -7.8F, 6.8F, 6.6F, 8.0F, new CubeDeformation(0.0F))
                        .texOffs(32, 30).addBox(-2.2F, 2.9F, -7.4F, 4.4F, 1.8F, 7.5F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -7.2F, -0.18F, 0.0F, 0.0F));
        n2.addOrReplaceChild("ns2", CubeListBuilder.create()
                        .texOffs(16, 48).addBox(-0.75F, -5.2F, -1.0F, 1.5F, 5.2F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -4.0F, -0.60F, 0.0F, 0.0F));

        PartDefinition n3 = n2.addOrReplaceChild("neck3", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-3.0F, -3.0F, -7.6F, 6.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
                        .texOffs(32, 30).addBox(-1.9F, 2.6F, -7.2F, 3.8F, 1.6F, 7.2F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, -7.0F, 0.16F, 0.0F, 0.0F));
        n3.addOrReplaceChild("ns3", CubeListBuilder.create()
                        .texOffs(16, 48).addBox(-0.7F, -4.8F, -0.9F, 1.4F, 4.8F, 1.8F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, -4.0F, -0.62F, 0.0F, 0.0F));

        PartDefinition n4 = n3.addOrReplaceChild("neck4", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-2.8F, -2.8F, -7.2F, 5.6F, 5.6F, 7.6F, new CubeDeformation(0.0F))
                        .texOffs(32, 30).addBox(-1.7F, 2.4F, -6.8F, 3.4F, 1.4F, 6.8F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -6.8F, 0.28F, 0.0F, 0.0F));

        // 3. БЛАГОРОДНАЯ СКУЛЬПТУРНАЯ ГОЛОВА (череп, надбровья, длинная морда, гребень, клыки, 6 рогов и плавники!)
        PartDefinition head = n4.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(60, 30).addBox(-4.5F, -3.6F, -9.8F, 9.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
                        // Длинная изящно сужающаяся верхняя морда
                        .texOffs(100, 30).addBox(-3.0F, -2.2F, -19.2F, 6.0F, 3.8F, 10.0F, new CubeDeformation(0.0F))
                        // Острый кристальный носовой гребень на кончике морды
                        .texOffs(134, 30).addBox(-1.4F, -3.6F, -18.0F, 2.8F, 1.8F, 8.0F, new CubeDeformation(-0.1F))
                        // 2 видимых сверкающих верхних клыка!
                        .texOffs(28, 48).addBox(1.8F, 1.4F, -17.8F, 1.0F, 2.4F, 1.0F, new CubeDeformation(-0.15F))
                        .texOffs(28, 48).addBox(-2.8F, 1.4F, -17.8F, 1.0F, 2.4F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, -6.5F, 0.18F, 0.0F, 0.0F));

        // Хищные наклонные надбровные дуги над сияющими глазами
        head.addOrReplaceChild("brow_l", CubeListBuilder.create()
                        .texOffs(188, 30).addBox(-1.0F, -1.6F, -5.8F, 2.8F, 1.8F, 6.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.0F, -2.6F, -4.5F, 0.16F, -0.14F, 0.22F));
        head.addOrReplaceChild("brow_r", CubeListBuilder.create()
                        .texOffs(188, 30).mirror().addBox(-1.8F, -1.6F, -5.8F, 2.8F, 1.8F, 6.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-3.0F, -2.6F, -4.5F, 0.16F, 0.14F, -0.22F));

        // Длинные 2-сегментные изогнутые главные кристальные рога-короны!
        PartDefinition hL1 = head.addOrReplaceChild("horn_l1", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-1.0F, -11.5F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.0F, -3.2F, -2.2F, -1.08F, 0.22F, 0.22F));
        hL1.addOrReplaceChild("horn_l1_tip", CubeListBuilder.create()
                        .texOffs(10, 48).addBox(-0.6F, -9.5F, -0.6F, 1.2F, 10.0F, 1.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, -0.24F, 0.08F, 0.08F));

        PartDefinition hR1 = head.addOrReplaceChild("horn_r1", CubeListBuilder.create()
                        .texOffs(0, 48).mirror().addBox(-1.0F, -11.5F, -1.0F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.0F, -3.2F, -2.2F, -1.08F, -0.22F, -0.22F));
        hR1.addOrReplaceChild("horn_r1_tip", CubeListBuilder.create()
                        .texOffs(10, 48).mirror().addBox(-0.6F, -9.5F, -0.6F, 1.2F, 10.0F, 1.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -11.0F, 0.0F, -0.24F, -0.08F, -0.08F));

        // Скуловые шипы + кристальные ушные плавники
        head.addOrReplaceChild("horn_l2", CubeListBuilder.create()
                        .texOffs(10, 48).addBox(-0.7F, -8.2F, -0.7F, 1.4F, 8.5F, 1.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(4.2F, -0.4F, -2.0F, -1.18F, 0.50F, 0.45F));
        head.addOrReplaceChild("horn_r2", CubeListBuilder.create()
                        .texOffs(10, 48).mirror().addBox(-0.7F, -8.2F, -0.7F, 1.4F, 8.5F, 1.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.2F, -0.4F, -2.0F, -1.18F, -0.50F, -0.45F));
        head.addOrReplaceChild("frill_l", CubeListBuilder.create()
                        .texOffs(208, 30).addBox(0.0F, -2.5F, 0.0F, 1.0F, 5.0F, 9.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(4.3F, -1.2F, -2.2F, 0.18F, 0.52F, 0.0F));
        head.addOrReplaceChild("frill_r", CubeListBuilder.create()
                        .texOffs(208, 30).mirror().addBox(-1.0F, -2.5F, 0.0F, 1.0F, 5.0F, 9.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-4.3F, -1.2F, -2.2F, 0.18F, -0.52F, 0.0F));

        // Стройная подвижная нижняя челюсть с подбородочным кристальным шипом
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(158, 30).addBox(-2.5F, 0.0F, -9.0F, 5.0F, 2.0F, 9.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.6F, -9.5F, 0.06F, 0.0F, 0.0F));
        jaw.addOrReplaceChild("chin_spike", CubeListBuilder.create()
                        .texOffs(28, 48).addBox(-0.55F, 0.0F, -0.55F, 1.1F, 3.8F, 1.1F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, 1.6F, -6.5F, 0.85F, 0.0F, 0.0F));

        // 4. ИСПОЛИНСКИЕ 2-СЕГМЕНТНЫЕ КРЫЛЬЯ С 4 РАСХОДЯЩИМИСЯ ПАЛЬЦАМИ И ПРОЗРАЧНЫМИ ПЕРЕПОНКАМИ (размах ~19 бл.!)
        // ЛЕВОЕ КРЫЛО (+X)
        PartDefinition wLI = chest.addOrReplaceChild("wing_l_in", CubeListBuilder.create()
                        .texOffs(0, 68).addBox(0.0F, -1.5F, -2.2F, 30.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 102).addBox(0.0F, -0.35F, 0.2F, 30.0F, 0.7F, 28.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(7.4F, -4.6F, -4.8F, 0.04F, -0.06F, -0.08F));
        // Кристальный коготь-шпора на сгибе крыла (запястье)
        wLI.addOrReplaceChild("wclaw_l", CubeListBuilder.create()
                        .texOffs(10, 48).addBox(-0.5F, -5.5F, -0.5F, 1.0F, 5.5F, 1.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(29.5F, 0.0F, -1.6F, -1.35F, -0.35F, 0.0F));

        PartDefinition wLO = wLI.addOrReplaceChild("wing_l_out", CubeListBuilder.create()
                        .texOffs(68, 68).addBox(0.0F, -1.0F, -1.6F, 38.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 134).addBox(0.0F, -0.30F, -0.1F, 42.0F, 0.6F, 28.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(29.4F, 0.0F, -0.2F, 0.0F, -0.14F, 0.14F));
        // 4 изящных расходящихся крыловых пальца-луча, натягивающих перепонку!
        float[] fYaw = {0.22F, 0.56F, 0.90F, 1.22F};
        float[] fLen = {28.0F, 29.0F, 27.0F, 22.0F};
        for (int i = 0; i < 4; i++) {
            wLO.addOrReplaceChild("wfl_" + i, CubeListBuilder.create()
                            .texOffs(150, 68).addBox(-0.55F, -0.55F, 0.0F, 1.1F, 1.1F, fLen[i], new CubeDeformation(-0.12F)),
                    PartPose.offsetAndRotation(0.8F, 0.0F, 0.0F, 0.0F, fYaw[i], 0.0F));
        }

        // ПРАВОЕ КРЫЛО (-X)
        PartDefinition wRI = chest.addOrReplaceChild("wing_r_in", CubeListBuilder.create()
                        .texOffs(0, 68).mirror().addBox(-30.0F, -1.5F, -2.2F, 30.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 102).mirror().addBox(-30.0F, -0.35F, 0.2F, 30.0F, 0.7F, 28.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-7.4F, -4.6F, -4.8F, 0.04F, 0.06F, 0.08F));
        wRI.addOrReplaceChild("wclaw_r", CubeListBuilder.create()
                        .texOffs(10, 48).mirror().addBox(-0.5F, -5.5F, -0.5F, 1.0F, 5.5F, 1.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(-29.5F, 0.0F, -1.6F, -1.35F, 0.35F, 0.0F));

        PartDefinition wRO = wRI.addOrReplaceChild("wing_r_out", CubeListBuilder.create()
                        .texOffs(68, 68).mirror().addBox(-38.0F, -1.0F, -1.6F, 38.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 134).mirror().addBox(-42.0F, -0.30F, -0.1F, 42.0F, 0.6F, 28.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-29.4F, 0.0F, -0.2F, 0.0F, 0.14F, -0.14F));
        for (int i = 0; i < 4; i++) {
            wRO.addOrReplaceChild("wfr_" + i, CubeListBuilder.create()
                            .texOffs(150, 68).mirror().addBox(-0.55F, -0.55F, 0.0F, 1.1F, 1.1F, fLen[i], new CubeDeformation(-0.12F)),
                    PartPose.offsetAndRotation(-0.8F, 0.0F, 0.0F, 0.0F, -fYaw[i], 0.0F));
        }

        // 5. ДЛИННЫЙ ГИБКИЙ 6-СЕГМЕНТНЫЙ ХВОСТ + 3-ЛОПАСТНОЙ КРИСТАЛЬНЫЙ ВЕЕР НА КОНЦЕ!
        PartDefinition prevTail = waist;
        float[] tw = {3.2F, 2.7F, 2.2F, 1.7F, 1.3F, 0.95F};
        for (int i = 0; i < 6; i++) {
            float hw = tw[i];
            float zOff = (i == 0) ? 13.4F : 8.5F;
            PartDefinition ts = prevTail.addOrReplaceChild("tail" + (i + 1), CubeListBuilder.create()
                            .texOffs(48, 48).addBox(-hw, -hw * 0.92F, 0.0F, hw * 2.0F, hw * 1.84F, 9.0F, new CubeDeformation(0.0F)),
                    PartPose.offset(0.0F, 0.0F, zOff));
            if (i < 4) {
                ts.addOrReplaceChild("tsp_" + i, CubeListBuilder.create()
                                .texOffs(16, 48).addBox(-0.65F, -(4.2F - i * 0.65F), -0.8F, 1.3F, 4.2F - i * 0.65F, 1.6F, new CubeDeformation(-0.15F)),
                        PartPose.offsetAndRotation(0.0F, -hw * 0.85F, 4.2F, -0.62F, 0.0F, 0.0F));
            }
            if (i == 5) {
                // 3-лопастной кристальный веер хвоста!
                ts.addOrReplaceChild("tfan_c", CubeListBuilder.create()
                                .texOffs(80, 48).addBox(-4.5F, -0.5F, 0.0F, 9.0F, 1.0F, 13.0F, new CubeDeformation(-0.12F)),
                        PartPose.offset(0.0F, 0.0F, 5.5F));
                ts.addOrReplaceChild("tfan_l", CubeListBuilder.create()
                                .texOffs(80, 48).addBox(-2.8F, -0.4F, 0.0F, 5.6F, 0.8F, 10.5F, new CubeDeformation(-0.15F)),
                        PartPose.offsetAndRotation(2.2F, 0.0F, 3.8F, 0.0F, 0.42F, 0.0F));
                ts.addOrReplaceChild("tfan_r", CubeListBuilder.create()
                                .texOffs(80, 48).mirror().addBox(-2.8F, -0.4F, 0.0F, 5.6F, 0.8F, 10.5F, new CubeDeformation(-0.15F)),
                        PartPose.offsetAndRotation(-2.2F, 0.0F, 3.8F, 0.0F, -0.42F, 0.0F));
            }
            prevTail = ts;
        }

        // 6. ЧЕТЫРЕ 3-СЕГМЕНТНЫЕ ЛАПЫ С КРИСТАЛЬНЫМИ КОГТЯМИ (грациозно поджаты назад в полёте!)
        addDragonLeg(chest, "leg_fl",  7.0F, 3.6F, -4.5F, 1.0F, 0.72F);
        addDragonLeg(chest, "leg_fr", -7.0F, 3.6F, -4.5F, -1.0F, 0.72F);
        addDragonLeg(waist, "leg_bl",  4.8F, 3.0F,  9.5F, 1.0F, 0.88F);
        addDragonLeg(waist, "leg_br", -4.8F, 3.0F,  9.5F, -1.0F, 0.88F);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void addDragonLeg(PartDefinition parent, String name, float x, float y, float z, float sgn, float pitch) {
        boolean mir = sgn < 0;
        PartDefinition thigh = parent.addOrReplaceChild(name, CubeListBuilder.create()
                        .texOffs(126, 48).mirror(mir).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 10.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(x, y, z, pitch, 0.0F, -sgn * 0.20F));
        PartDefinition shin = thigh.addOrReplaceChild(name + "_shin", CubeListBuilder.create()
                        .texOffs(150, 48).mirror(mir).addBox(-1.6F, 0.0F, -2.0F, 3.2F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 9.2F, 0.6F, -0.52F, 0.0F, 0.0F));
        PartDefinition foot = shin.addOrReplaceChild(name + "_foot", CubeListBuilder.create()
                        .texOffs(166, 48).mirror(mir).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 9.4F, 0.0F, 0.65F, 0.0F, 0.0F));
        for (int c = -1; c <= 1; c++) {
            foot.addOrReplaceChild(name + "_c" + (c + 1), CubeListBuilder.create()
                            .texOffs(28, 48).addBox(-0.45F, -2.8F, -0.45F, 0.9F, 2.8F, 0.9F, new CubeDeformation(-0.10F)),
                    PartPose.offsetAndRotation(c * 1.35F, 1.0F, -3.8F, -1.25F, c * 0.14F, 0.0F));
        }
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(FrostDragonEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // Медленные, мощные, царственные взмахи крыльев!
        float t = ageInTicks * 0.18f;
        float flap = Mth.sin(t);
        float flapOuter = Mth.sin(t - 0.85f);

        this.chest.y = 12.0f + Mth.sin(t - 0.55f) * 2.0f;
        this.chest.xRot = Mth.cos(t) * 0.04f;
        this.waist.xRot = -0.06f - Mth.cos(t - 0.4f) * 0.05f;

        // Широко распахнутые парящие крылья (слегка вверх-вниз, НЕ зажаты вертикально!)
        this.wingLIn.zRot = 0.08f + flap * 0.46f;
        this.wingLOut.zRot = 0.12f + flapOuter * 0.44f;
        this.wingRIn.zRot = -0.08f - flap * 0.46f;
        this.wingROut.zRot = -0.12f - flapOuter * 0.44f;

        // Плавная S-волна по всему 6-сегментному хвосту!
        ModelPart[] tails = {tail1, tail2, tail3, tail4, tail5, tail6};
        for (int i = 0; i < tails.length; i++) {
            float lag = i * 0.58f;
            float amp = 0.12f + i * 0.045f;
            tails[i].yRot = Mth.sin(t * 0.82f - lag) * amp;
            tails[i].xRot = (i == 0 ? -0.04f : 0.0f) + Mth.cos(t - lag * 0.8f) * (0.04f + i * 0.015f);
        }

        // Грациозная S-образная шея и поворот головы (+ широкое раскрытие пасти при дыхании!)
        boolean breathing = entity.isBreathing();
        float yawRad = Mth.clamp(netHeadYaw * 0.01745f, -0.75f, 0.75f);
        float pitchRad = Mth.clamp(headPitch * 0.01745f, -0.45f, 0.45f);
        this.neck1.yRot = yawRad * 0.25f;
        this.neck2.yRot = yawRad * 0.25f;
        this.neck3.yRot = yawRad * 0.25f;
        this.neck4.yRot = yawRad * 0.20f;
        this.head.yRot  = yawRad * 0.20f;

        float br = breathing ? 1.0f : 0.0f;
        this.neck1.xRot = Mth.lerp(br, -0.44f, -0.18f) + Mth.sin(t - 0.3f) * 0.04f + pitchRad * 0.2f;
        this.neck2.xRot = Mth.lerp(br, -0.18f, -0.04f) + pitchRad * 0.2f;
        this.neck3.xRot = Mth.lerp(br,  0.16f,  0.08f) + pitchRad * 0.2f;
        this.neck4.xRot = Mth.lerp(br,  0.28f,  0.10f) + pitchRad * 0.2f;
        this.head.xRot  = Mth.lerp(br,  0.18f,  0.06f) + pitchRad * 0.35f;
        this.jaw.xRot   = breathing ? (0.72f + Mth.sin(ageInTicks * 0.9f) * 0.10f) : (0.06f + Mth.sin(t * 0.7f) * 0.03f);

        float legSw = flap * 0.09f;
        this.legFL.xRot = 0.72f + legSw;
        this.legFR.xRot = 0.72f + legSw;
        this.legBL.xRot = 0.88f - legSw;
        this.legBR.xRot = 0.88f - legSw;
    }
}
