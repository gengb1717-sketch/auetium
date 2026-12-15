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
 * Уникальная 3D-модель Древнего Лесного/Каменного Элементаля (v0.20.0):
 * Создана с нуля, не похожа на железного голема из Minecraft:
 * - Сгорбленный вперёд массивный торс из нагромождения мшистых валунов и корявых корней
 * - Голова глубоко утоплена вперёд между гигантскими многосоставными валунами-плечами
 * - Перекрученные древесные корни и ветви, прорастающие из плеч, спины и предплечий
 * - Огромные дубинообразные каменные предплечья (значительно массивнее плеча) с когтистыми кулаками
 * - Изумрудно-бирюзовое руническое кольцо-сердце в расщелине груди
 */
public class ArcaneGolemModel extends HierarchicalModel<ArcaneGolemEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("arcane_golem"), "main");

    private final ModelPart root;
    private final ModelPart torsoPivot;
    private final ModelPart head;
    private final ModelPart colossusAntlers;
    private final ModelPart runeHeart;
    private final ModelPart colossusHalo;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart colossusRightSpire;
    private final ModelPart colossusLeftSpire;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart monolithShield;
    private final ModelPart stoneMaul;
    private final ModelPart casterObelisks;
    private final ModelPart obeliskLeft;
    private final ModelPart obeliskRight;
    private final ModelPart backRuneShards;

    public ArcaneGolemModel(ModelPart root) {
        this.root = root;
        this.torsoPivot = root.getChild("torso_pivot");
        this.head = this.torsoPivot.getChild("head");
        this.colossusAntlers = this.head.getChild("colossus_antlers");
        this.runeHeart = this.torsoPivot.getChild("rune_heart");
        this.colossusHalo = this.torsoPivot.getChild("colossus_halo");
        this.rightArm = this.torsoPivot.getChild("right_arm");
        this.leftArm = this.torsoPivot.getChild("left_arm");
        this.colossusRightSpire = this.rightArm.getChild("colossus_right_spire");
        this.colossusLeftSpire = this.leftArm.getChild("colossus_left_spire");
        this.monolithShield = this.leftArm.getChild("monolith_shield");
        this.stoneMaul = this.rightArm.getChild("stone_maul");
        this.casterObelisks = this.torsoPivot.getChild("caster_obelisks");
        this.obeliskLeft = this.casterObelisks.getChild("obelisk_left");
        this.obeliskRight = this.casterObelisks.getChild("obelisk_right");
        this.backRuneShards = this.torsoPivot.getChild("back_rune_shards");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. СГОРБЛЕННЫЙ МОГУЧИЙ КОРПУС ИЗ МШИСТЫХ ВАЛУНОВ И КОРНЕЙ (torso_pivot)
        // =====================================================================
        PartDefinition torso = root.addOrReplaceChild("torso_pivot", CubeListBuilder.create()
                        // Внутренний каменный остов груди
                        .texOffs(0, 0).addBox(-7.0F, -11.0F, -4.5F, 14.0F, 10.0F, 9.0F, new CubeDeformation(0.0F))
                        // Сужающаяся каменная талия
                        .texOffs(86, 39).addBox(-4.5F, -1.5F, -3.5F, 9.0F, 5.0F, 7.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, 8.5F, 0.5F, 0.24F, 0.0F, 0.0F));

        // Асимметричные грудные валуны (образуют рельефную "мускулатуру" из камней вокруг рунного сердца!)
        torso.addOrReplaceChild("chest_rock_l", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-3.5F, -3.0F, -3.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(4.2F, -7.2F, -3.2F, 0.14F, -0.22F, 0.16F));
        torso.addOrReplaceChild("chest_rock_r", CubeListBuilder.create()
                        .texOffs(48, 0).mirror().addBox(-3.5F, -3.0F, -3.0F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-4.2F, -7.2F, -3.2F, 0.14F, 0.22F, -0.16F));
        // Верхний нависающий воротниковый валун над головой!
        torso.addOrReplaceChild("upper_crest_rock", CubeListBuilder.create()
                        .texOffs(78, 0).addBox(-6.5F, -4.5F, -3.5F, 13.0F, 7.0F, 7.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(0.0F, -11.8F, -0.8F, 0.32F, 0.0F, -0.05F));
        // Мощный горб-утес на спине
        torso.addOrReplaceChild("back_boulder_hump", CubeListBuilder.create()
                        .texOffs(78, 0).addBox(-6.0F, -4.0F, -3.0F, 12.0F, 8.0F, 6.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0.0F, -8.5F, 4.2F, -0.28F, 0.04F, 0.0F));

        // Светящееся изумрудно-бирюзовое рунное сердце в расщелине груди
        torso.addOrReplaceChild("rune_heart", CubeListBuilder.create()
                        .texOffs(50, 59).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, -6.2F, -4.7F, -0.15F, 0.0F, 0.7854F));

        // Перекрученные древние корни и ветви, прорастающие из спины и загривка!
        torso.addOrReplaceChild("back_root_1", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(3.2F, -10.5F, 2.5F, -0.45F, 0.25F, 0.38F));
        torso.addOrReplaceChild("back_root_2", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-2.5F, -11.2F, 1.8F, -0.32F, -0.30F, -0.46F));
        torso.addOrReplaceChild("back_root_3", CubeListBuilder.create()
                        .texOffs(40, 59).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.8F, -12.5F, 0.5F, -0.18F, 0.15F, 0.24F));

        // =====================================================================
        // 2. ГОЛОВА (глубоко утоплена вперёд между гигантскими валунами-плечами!)
        // =====================================================================
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-3.5F, -6.5F, -5.0F, 7.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
                        // Грубая нависающая каменная бровь
                        .texOffs(30, 21).addBox(-4.2F, -5.6F, -5.8F, 8.4F, 2.8F, 2.8F, new CubeDeformation(0.12F))
                        // Тяжёлая выдвинутая каменная челюсть-валун
                        .texOffs(92, 21).addBox(-3.0F, -2.2F, -5.4F, 6.0F, 3.0F, 4.5F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -7.2F, -4.2F, -0.20F, 0.0F, 0.0F));

        // Ветвистые древесно-каменные рога Древнего Колосса!
        PartDefinition antlers = head.addOrReplaceChild("colossus_antlers", CubeListBuilder.create(),
                PartPose.offset(0.0F, -5.5F, -2.0F));
        antlers.addOrReplaceChild("antler_l1", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, -0.25F, 0.15F, 0.55F));
        antlers.addOrReplaceChild("antler_l2", CubeListBuilder.create()
                        .texOffs(40, 59).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(5.5F, -6.5F, 0.5F, -0.15F, 0.25F, 0.12F));
        antlers.addOrReplaceChild("antler_r1", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, -0.25F, -0.15F, -0.55F));
        antlers.addOrReplaceChild("antler_r2", CubeListBuilder.create()
                        .texOffs(40, 59).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(-5.5F, -6.5F, 0.5F, -0.15F, -0.25F, -0.12F));

        // --- ЭКСКЛЮЗИВ КОЛОССА: Парящий за спиной венец из 5 замшелых рунных монолитов ---
        PartDefinition colossusHalo = torso.addOrReplaceChild("colossus_halo", CubeListBuilder.create(),
                PartPose.offset(0.0F, -11.0F, 7.5F));
        colossusHalo.addOrReplaceChild("halo_mid", CubeListBuilder.create()
                        .texOffs(66, 89).addBox(-2.5F, -5.5F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        colossusHalo.addOrReplaceChild("halo_l1", CubeListBuilder.create()
                        .texOffs(66, 89).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(11.0F, -9.0F, -0.5F, 0.10F, 0.12F, 0.58F));
        colossusHalo.addOrReplaceChild("halo_r1", CubeListBuilder.create()
                        .texOffs(66, 89).mirror().addBox(-2.5F, -5.0F, -2.5F, 5.0F, 10.0F, 5.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-11.0F, -9.0F, -0.5F, 0.10F, -0.12F, -0.58F));
        colossusHalo.addOrReplaceChild("halo_l2", CubeListBuilder.create()
                        .texOffs(34, 89).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(16.5F, 0.0F, -1.0F, 0.05F, 0.20F, 1.12F));
        colossusHalo.addOrReplaceChild("halo_r2", CubeListBuilder.create()
                        .texOffs(34, 89).mirror().addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-16.5F, 0.0F, -1.0F, 0.05F, -0.20F, -1.12F));

        // --- ГОЛЕМ-ЧАРОДЕЙ: Парящие рунические обелиски ---
        PartDefinition obelisks = torso.addOrReplaceChild("caster_obelisks", CubeListBuilder.create(),
                PartPose.offset(0.0F, -11.0F, 2.0F));
        obelisks.addOrReplaceChild("obelisk_left", CubeListBuilder.create()
                        .texOffs(34, 89).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(50, 59).addBox(-1.2F, -9.5F, -1.2F, 2.4F, 3.0F, 2.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(11.5F, -4.0F, 0.0F, 0.10F, 0.0F, 0.25F));
        obelisks.addOrReplaceChild("obelisk_right", CubeListBuilder.create()
                        .texOffs(34, 89).mirror().addBox(-1.5F, -6.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(50, 59).addBox(-1.2F, -9.5F, -1.2F, 2.4F, 3.0F, 2.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-11.5F, -4.0F, 0.0F, 0.10F, 0.0F, -0.25F));

        // --- ОСКОЛОЧНЫЙ ГОЛЕМ: Изумрудные рунные кристаллы, торчащие из спины ---
        PartDefinition backShards = torso.addOrReplaceChild("back_rune_shards", CubeListBuilder.create(),
                PartPose.offset(0.0F, -7.5F, 5.5F));
        backShards.addOrReplaceChild("sh_mid", CubeListBuilder.create()
                        .texOffs(48, 89).addBox(-2.0F, -8.5F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.52F, 0.0F, 0.0F));
        backShards.addOrReplaceChild("sh_l", CubeListBuilder.create()
                        .texOffs(48, 89).addBox(-1.6F, -6.5F, -1.6F, 3.2F, 7.5F, 3.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.5F, 0.5F, 0.2F, -0.42F, 0.25F, 0.52F));
        backShards.addOrReplaceChild("sh_r", CubeListBuilder.create()
                        .texOffs(48, 89).addBox(-1.6F, -6.5F, -1.6F, 3.2F, 7.5F, 3.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.5F, 0.5F, 0.2F, -0.42F, -0.25F, -0.52F));

        // =====================================================================
        // 3. ПРАВАЯ РУКА-ДУБИНА (колоссальное мшистое плечо + корни + гигантское предплечье!)
        // =====================================================================
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        // Основной массивный валун правого плеча (выше головы!)
                        .texOffs(54, 21).addBox(-8.2F, -5.8F, -4.8F, 9.0F, 8.0F, 9.0F, new CubeDeformation(0.25F))
                        // Более узкое каменное плечо-перемычка
                        .texOffs(0, 39).addBox(-6.2F, 1.8F, -2.8F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F))
                        // ОГРОМНОЕ ДУБИНООБРАЗНОЕ КАМЕННОЕ ПРЕДПЛЕЧЬЕ (как на референсе!)
                        .texOffs(22, 39).addBox(-7.8F, 8.8F, -4.4F, 8.2F, 10.2F, 8.2F, new CubeDeformation(0.25F))
                        // Тяжёлый когтистый каменный кулак
                        .texOffs(56, 39).addBox(-7.2F, 18.6F, -3.8F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-7.4F, -9.2F, -0.5F, -0.26F, 0.08F, 0.14F));

        // Скошенный верхний пик-валун на правом плече + перекрученные ветви-корни!
        rightArm.addOrReplaceChild("r_shldr_peak", CubeListBuilder.create()
                        .texOffs(92, 21).addBox(-3.5F, -4.5F, -3.5F, 6.5F, 6.5F, 6.5F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-4.5F, -5.5F, -0.4F, 0.18F, 0.24F, -0.34F));
        rightArm.addOrReplaceChild("r_shldr_root1", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-6.5F, -4.5F, -1.5F, 0.22F, -0.20F, -0.58F));
        rightArm.addOrReplaceChild("r_forearm_root", CubeListBuilder.create()
                        .texOffs(40, 59).addBox(-1.0F, -6.5F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-7.6F, 10.5F, 1.5F, -0.30F, 0.15F, -0.42F));

        // Гигантский каменный утёс-наплечник Колосса
        rightArm.addOrReplaceChild("colossus_right_spire", CubeListBuilder.create()
                        .texOffs(66, 89).addBox(-2.5F, -11.0F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(-5.8F, -5.8F, 0.6F, -0.18F, 0.15F, -0.52F));

        // Боевой каменный молот Стража
        rightArm.addOrReplaceChild("stone_maul", CubeListBuilder.create()
                        .texOffs(94, 59).addBox(-1.0F, -2.0F, -10.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 89).addBox(-3.5F, -6.5F, -13.5F, 7.0F, 6.0F, 9.0F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-3.8F, 21.5F, 0.0F, 1.5708F, 0.0F, 0.0F));

        // =====================================================================
        // 4. ЛЕВАЯ РУКА-ДУБИНА (асимметричный гигантский валун-предплечье + корни!)
        // =====================================================================
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(54, 21).mirror().addBox(-0.8F, -6.2F, -4.8F, 9.0F, 8.2F, 9.0F, new CubeDeformation(0.30F))
                        .texOffs(0, 39).mirror().addBox(1.2F, 1.8F, -2.8F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.0F))
                        .texOffs(22, 39).mirror().addBox(-0.4F, 8.8F, -4.4F, 8.2F, 10.2F, 8.2F, new CubeDeformation(0.28F))
                        .texOffs(56, 39).mirror().addBox(0.2F, 18.6F, -3.8F, 7.0F, 6.0F, 7.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(7.4F, -9.2F, -0.5F, -0.26F, -0.08F, -0.14F));

        leftArm.addOrReplaceChild("l_shldr_peak", CubeListBuilder.create()
                        .texOffs(92, 21).mirror().addBox(-3.0F, -4.5F, -3.5F, 6.5F, 6.5F, 6.5F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(4.5F, -5.8F, -0.2F, 0.16F, -0.22F, 0.36F));
        leftArm.addOrReplaceChild("l_shldr_root1", CubeListBuilder.create()
                        .texOffs(30, 59).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(6.8F, -4.5F, -1.2F, 0.24F, 0.20F, 0.62F));
        leftArm.addOrReplaceChild("l_forearm_root", CubeListBuilder.create()
                        .texOffs(40, 59).addBox(-1.0F, -6.5F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(7.8F, 10.5F, 1.5F, -0.32F, -0.15F, 0.45F));

        leftArm.addOrReplaceChild("colossus_left_spire", CubeListBuilder.create()
                        .texOffs(66, 89).mirror().addBox(-2.5F, -11.0F, -2.5F, 5.0F, 11.0F, 5.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(5.8F, -5.8F, 0.6F, -0.18F, -0.15F, 0.52F));

        // Монолитный рунный щит Стража
        leftArm.addOrReplaceChild("monolith_shield", CubeListBuilder.create()
                        .texOffs(64, 59).addBox(6.8F, 5.0F, -5.5F, 3.0F, 17.0F, 11.0F, new CubeDeformation(0.20F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.22F, 0.0F));

        // =====================================================================
        // 5. МОЩНЫЕ СОГНУТЫЕ НОГИ ИЗ СКАЛЬНЫХ БЛОКОВ (lumbering elemental legs!)
        // =====================================================================
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(86, 39).addBox(-3.2F, -1.0F, -3.2F, 6.4F, 8.0F, 6.4F, new CubeDeformation(0.1F))
                        .texOffs(0, 59).addBox(-3.6F, 5.8F, -3.8F, 7.2F, 9.2F, 7.6F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-4.4F, 9.0F, 0.5F, -0.10F, 0.06F, 0.04F));
        rightLeg.addOrReplaceChild("r_knee_rock", CubeListBuilder.create()
                        .texOffs(92, 21).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -1.2F, 0.18F, 0.10F, 0.0F));

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(86, 39).mirror().addBox(-3.2F, -1.0F, -3.2F, 6.4F, 8.0F, 6.4F, new CubeDeformation(0.1F))
                        .texOffs(0, 59).mirror().addBox(-3.6F, 5.8F, -3.8F, 7.2F, 9.2F, 7.6F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(4.4F, 9.0F, 0.5F, -0.10F, -0.06F, -0.04F));
        leftLeg.addOrReplaceChild("l_knee_rock", CubeListBuilder.create()
                        .texOffs(92, 21).mirror().addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 5.5F, -1.2F, 0.18F, -0.10F, 0.0F));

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
        boolean isColossus = (variant == ArcaneGolemEntity.VARIANT_COLOSSUS);

        this.monolithShield.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.stoneMaul.visible = (variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.casterObelisks.visible = (variant == ArcaneGolemEntity.VARIANT_ARTILLERY);
        this.backRuneShards.visible = (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE);

        this.colossusAntlers.visible = (isColossus || variant == ArcaneGolemEntity.VARIANT_BULWARK);
        this.colossusHalo.visible = isColossus;
        this.colossusRightSpire.visible = isColossus;
        this.colossusLeftSpire.visible = isColossus;

        // Голова компенсирует наклон сгорбленного торса (0.24f) и смотрит на цель
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = -0.20F + headPitch * ((float) Math.PI / 180.0F) * 0.7f;

        // Пульсация изумрудного рунного сердца в груди
        this.runeHeart.zRot = 0.7854F + Mth.sin(ageInTicks * (entity.isOverdriven() ? 0.35F : 0.14F)) * 0.16F;

        // Тяжёлая перевалка сгорбленного каменного элементаля при ходьбе!
        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float sway = Mth.triangleWave(limbSwing, 13.0F) * walk;
        this.torsoPivot.zRot = sway * 0.08F;
        this.torsoPivot.xRot = 0.24F + Math.abs(sway) * 0.05F;

        this.rightLeg.xRot = -0.10F - 0.95F * sway;
        this.leftLeg.xRot = -0.10F + 0.95F * sway;

        int atkTick = entity.getAttackTick();
        if (atkTick > 0 && variant != ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float prog = Mth.triangleWave((float) atkTick, 10.0F);
            this.rightArm.xRot = -2.1F + 1.65F * prog;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK) ? -0.65F : (-2.1F + 1.65F * prog);
            this.torsoPivot.xRot = 0.24F + 0.18F * prog;
        } else {
            // Длинные руки-дубины покачиваются в противофазе с тяжёлым шагом
            this.rightArm.xRot = -0.26F + 0.92F * sway;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK)
                    ? -0.45F + 0.15F * Mth.sin(ageInTicks * 0.10F)
                    : (-0.26F - 0.92F * sway);
        }

        if (isColossus) {
            this.colossusHalo.y = -11.0F + Mth.sin(ageInTicks * 0.10F) * 1.4F;
            this.colossusHalo.zRot = Mth.sin(ageInTicks * 0.05F) * 0.06F;
        }

        if (variant == ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float tiltAttack = atkTick > 0 ? (atkTick / 8.0F) * 0.45F : 0.0F;
            this.obeliskLeft.y = -4.0F + Mth.sin(ageInTicks * 0.16F) * 1.2F;
            this.obeliskRight.y = -4.0F + Mth.sin(ageInTicks * 0.16F + 2.4F) * 1.2F;
            this.obeliskLeft.xRot = 0.10F + tiltAttack;
            this.obeliskRight.xRot = 0.10F + tiltAttack;
        }

        if (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE) {
            this.backRuneShards.xRot = Mth.sin(ageInTicks * 0.45F) * 0.09F;
        }
    }
}
