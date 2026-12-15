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
 * Многослойная объёмная 3D-модель Древних Каменных Големов (v0.19.0):
 * - Глубокий рельеф: накладные каменные рёбра и воротник, выступающая каменная челюсть и нависающая бровь,
 *   ступенчатые мшистые валуны-наплечники, каменные наручи, наколенники и тяжёлые каменные ступни!
 * - Древний Колосс теперь кардинально отличается силуэтом от обычного голема:
 *   гигантский парящий за спиной полукруглый Храмовый Нимб из 5 рунных монолитов,
 *   огромные наклонные каменные шпили на плечах, массивные осадные наручи, броневой воротник и 5-зубцовая корона!
 */
public class ArcaneGolemModel extends HierarchicalModel<ArcaneGolemEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("arcane_golem"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart colossusCrown;
    private final ModelPart body;
    private final ModelPart chestCrystal;
    private final ModelPart colossusHalo;
    private final ModelPart colossusArmor;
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
    private final ModelPart obeliskTop;
    private final ModelPart backRuneShards;

    public ArcaneGolemModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chestCrystal = this.body.getChild("chest_crystal");
        this.colossusHalo = this.body.getChild("colossus_halo");
        this.colossusArmor = this.body.getChild("colossus_armor");
        this.head = root.getChild("head");
        this.colossusCrown = this.head.getChild("colossus_crown");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.colossusRightSpire = this.rightArm.getChild("colossus_right_spire");
        this.colossusLeftSpire = this.leftArm.getChild("colossus_left_spire");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");

        this.stoneMaul = this.rightArm.getChild("stone_maul");
        this.monolithShield = this.leftArm.getChild("monolith_shield");
        this.casterObelisks = this.body.getChild("caster_obelisks");
        this.obeliskLeft = this.casterObelisks.getChild("obelisk_left");
        this.obeliskRight = this.casterObelisks.getChild("obelisk_right");
        this.obeliskTop = this.casterObelisks.getChild("obelisk_top");
        this.backRuneShards = this.body.getChild("back_rune_shards");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // =====================================================================
        // 1. ОБЪЁМНЫЙ КАМЕННЫЙ ТОРС (с накладными рёбрами, спинным хребтом и поясом!)
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        // Основной гранитный массив груди и талии
                        .texOffs(0, 0).addBox(-8.0F, -10.0F, -5.0F, 16.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
                        .texOffs(54, 0).addBox(-5.0F, 1.0F, -3.5F, 10.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
                        // Выступающий резной грудной воротник-нагрудник сверху
                        .texOffs(20, 86).addBox(-6.0F, -11.4F, -4.6F, 12.0F, 3.0F, 4.0F, new CubeDeformation(0.25F))
                        // Объёмный каменный пояс-пряжка спереди и сзади
                        .texOffs(20, 86).addBox(-5.5F, 1.5F, -4.2F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.15F))
                        // Каменный горб-панцирь на спине (делает силуэт в профиль массивным!)
                        .texOffs(88, 86).addBox(-5.5F, -9.8F, 3.4F, 11.0F, 7.0F, 3.5F, new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 4.0F, 0.0F));

        // Выступающее сияющее рунное сердце в каменной оправе
        body.addOrReplaceChild("chest_crystal", CubeListBuilder.create()
                        .texOffs(34, 70).addBox(-2.0F, -2.0F, -1.2F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, -4.5F, -5.05F, 0.0F, 0.0F, 0.7854F));

        // --- ЭКСКЛЮЗИВ КОЛОССА A: Массивные нагрудные бронеплиты + рельефный воротник титана ---
        PartDefinition colossusArmor = body.addOrReplaceChild("colossus_armor", CubeListBuilder.create()
                        .texOffs(20, 86).addBox(-8.5F, -11.5F, -6.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.15F))
                        .texOffs(20, 86).mirror().addBox(2.5F, -11.5F, -6.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.15F))
                        // Мощный храмовый воротник позади шеи Колосса
                        .texOffs(20, 86).addBox(-7.0F, -14.2F, 2.8F, 14.0F, 5.0F, 4.0F, new CubeDeformation(0.20F))
                        // Двойной рунный кристалл-ядро Титана
                        .texOffs(34, 70).addBox(-2.8F, -2.8F, -1.5F, 5.6F, 5.6F, 2.5F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        colossusArmor.addOrReplaceChild("colossus_back_crest", CubeListBuilder.create()
                        .texOffs(0, 86).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 7.2F, -0.35F, 0.0F, 0.0F));

        // --- ЭКСКЛЮЗИВ КОЛОССА B: Парящий за спиной полукруглый Храмовый Нимб из 5 рунных монолитов! ---
        PartDefinition colossusHalo = body.addOrReplaceChild("colossus_halo", CubeListBuilder.create(),
                PartPose.offset(0.0F, -9.5F, 8.2F));
        colossusHalo.addOrReplaceChild("halo_top", CubeListBuilder.create()
                        .texOffs(0, 86).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(0.0F, -14.5F, 0.5F, 0.10F, 0.0F, 0.0F));
        colossusHalo.addOrReplaceChild("halo_ul", CubeListBuilder.create()
                        .texOffs(0, 86).addBox(-2.0F, -5.5F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(11.5F, -9.5F, 0.0F, 0.08F, 0.0F, 0.62F));
        colossusHalo.addOrReplaceChild("halo_ur", CubeListBuilder.create()
                        .texOffs(0, 86).mirror().addBox(-2.0F, -5.5F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(-11.5F, -9.5F, 0.0F, 0.08F, 0.0F, -0.62F));
        colossusHalo.addOrReplaceChild("halo_ll", CubeListBuilder.create()
                        .texOffs(70, 40).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(16.0F, -0.5F, -0.5F, 0.06F, 0.0F, 1.15F));
        colossusHalo.addOrReplaceChild("halo_lr", CubeListBuilder.create()
                        .texOffs(70, 40).mirror().addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-16.0F, -0.5F, -0.5F, 0.06F, 0.0F, -1.15F));

        // 2. ГОЛЕМ-ЧАРОДЕЙ: 3 парящих рунических обелиска с кристаллами за спиной и над головой
        PartDefinition obelisks = body.addOrReplaceChild("caster_obelisks", CubeListBuilder.create(),
                PartPose.offset(0.0F, -10.0F, 3.0F));
        obelisks.addOrReplaceChild("obelisk_left", CubeListBuilder.create()
                        .texOffs(70, 40).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(84, 40).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(9.8F, -2.0F, 0.5F, 0.14F, 0.0F, 0.22F));
        obelisks.addOrReplaceChild("obelisk_right", CubeListBuilder.create()
                        .texOffs(70, 40).mirror().addBox(-1.5F, -7.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(84, 40).addBox(-1.0F, -10.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-9.8F, -2.0F, 0.5F, 0.14F, 0.0F, -0.22F));
        obelisks.addOrReplaceChild("obelisk_top", CubeListBuilder.create()
                        .texOffs(84, 40).addBox(-1.2F, -2.5F, -1.2F, 2.4F, 5.0F, 2.4F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -13.0F, 0.5F, 0.0F, 0.785F, 0.0F));

        // 3. ОСКОЛОЧНЫЙ ГОЛЕМ: 3 веером торчащих из каменной спины сияющих рунных кристалла!
        PartDefinition backShards = body.addOrReplaceChild("back_rune_shards", CubeListBuilder.create(),
                PartPose.offset(0.0F, -5.0F, 5.4F));
        backShards.addOrReplaceChild("shard_mid", CubeListBuilder.create()
                        .texOffs(0, 70).addBox(-2.0F, -8.5F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.45F, 0.0F, 0.0F));
        backShards.addOrReplaceChild("shard_l", CubeListBuilder.create()
                        .texOffs(0, 70).addBox(-1.6F, -6.5F, -1.6F, 3.2F, 8.0F, 3.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(3.4F, 0.5F, 0.4F, -0.35F, 0.25F, 0.48F));
        backShards.addOrReplaceChild("shard_r", CubeListBuilder.create()
                        .texOffs(0, 70).addBox(-1.6F, -6.5F, -1.6F, 3.2F, 8.0F, 3.2F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-3.4F, 0.5F, 0.4F, -0.35F, -0.25F, -0.48F));

        // =====================================================================
        // 4. СКУЛЬПТУРНАЯ КАМЕННАЯ ГОЛОВА (глубокая бровь + челюсть + каменный гребень!)
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.0F, -9.0F, -4.5F, 8.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
                        // Массивная нависающая надглазничная каменная бровь
                        .texOffs(0, 22).addBox(-4.8F, -8.0F, -5.6F, 9.6F, 3.0F, 2.2F, new CubeDeformation(0.12F))
                        // Выступающая тяжёлая каменная челюсть / подбородок
                        .texOffs(0, 106).addBox(-3.2F, -2.8F, -5.2F, 6.4F, 3.0F, 4.0F, new CubeDeformation(0.05F))
                        // Неровный мшистый каменный нарост на макушке
                        .texOffs(88, 86).addBox(-3.0F, -10.6F, -2.5F, 6.0F, 2.0F, 5.5F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -6.0F, -1.2F));

        // Величественная 5-каменная храмовая корона Колосса и Стража!
        head.addOrReplaceChild("colossus_crown", CubeListBuilder.create()
                        .texOffs(18, 70).addBox(-6.2F, -14.2F, -2.2F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.15F))
                        .texOffs(18, 70).mirror().addBox(3.2F, -14.2F, -2.2F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.15F))
                        .texOffs(0, 86).addBox(-1.8F, -16.8F, -1.8F, 3.6F, 8.0F, 3.6F, new CubeDeformation(0.0F))
                        .texOffs(88, 86).addBox(-5.2F, -10.5F, -4.8F, 10.4F, 2.5F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.10F, 0.0F, 0.0F));

        // =====================================================================
        // 5. ПРАВАЯ РУКА (ступенчатые валуны на плече + массивный наруч + кулак!)
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(24, 22).addBox(-6.4F, -3.5F, -4.2F, 7.4F, 6.5F, 8.4F, new CubeDeformation(0.25F))
                        .texOffs(56, 22).addBox(-5.0F, 2.8F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        // Выступающий каменный наруч на предплечье!
                        .texOffs(56, 86).addBox(-5.8F, 9.2F, -3.6F, 6.8F, 5.2F, 7.2F, new CubeDeformation(0.12F))
                        // Громоздкий каменный кулак-глыба
                        .texOffs(80, 22).addBox(-5.8F, 14.0F, -3.8F, 6.6F, 7.2F, 7.6F, new CubeDeformation(0.22F)),
                PartPose.offset(-8.2F, -4.0F, 0.0F));

        // Наклонный валун-нарост поверх плеча (природный неровный объём!)
        rightArm.addOrReplaceChild("right_boulder_cap", CubeListBuilder.create()
                        .texOffs(88, 86).addBox(-3.5F, -4.2F, -3.2F, 6.5F, 5.0F, 6.5F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-3.4F, -2.5F, 0.0F, 0.08F, 0.14F, -0.26F));

        // Эксклюзив Колосса: гигантский наклонный шпиль-монолит на правом плече + осадный шип на руке!
        PartDefinition colR = rightArm.addOrReplaceChild("colossus_right_spire", CubeListBuilder.create()
                        .texOffs(0, 86).addBox(-2.2F, -11.5F, -2.2F, 4.4F, 12.5F, 4.4F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-4.6F, -3.2F, 0.5F, -0.15F, 0.12F, -0.46F));
        colR.addOrReplaceChild("colossus_r_elbow", CubeListBuilder.create()
                        .texOffs(88, 86).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-1.2F, 14.5F, 3.2F, 0.35F, 0.0F, -0.25F));

        // Каменный боевой молот Стража (многослойный боёк)
        rightArm.addOrReplaceChild("stone_maul", CubeListBuilder.create()
                        .texOffs(28, 40).addBox(-1.0F, -2.0F, -10.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
                        .texOffs(38, 40).addBox(-3.2F, -6.8F, -13.8F, 6.4F, 6.4F, 9.6F, new CubeDeformation(0.20F))
                        .texOffs(88, 86).addBox(-2.4F, -7.8F, -12.0F, 4.8F, 8.4F, 6.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(-2.5F, 18.0F, 0.0F, 1.5708F, 0.0F, 0.0F));

        // =====================================================================
        // 6. ЛЕВАЯ РУКА + ОБЪЁМНЫЙ МОНОЛИТНЫЙ ЩИТ СТРАЖА
        // =====================================================================
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(24, 22).mirror().addBox(-1.0F, -3.5F, -4.2F, 7.4F, 6.5F, 8.4F, new CubeDeformation(0.25F))
                        .texOffs(56, 22).mirror().addBox(0.0F, 2.8F, -3.0F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(56, 86).mirror().addBox(-1.0F, 9.2F, -3.6F, 6.8F, 5.2F, 7.2F, new CubeDeformation(0.12F))
                        .texOffs(80, 22).mirror().addBox(-0.8F, 14.0F, -3.8F, 6.6F, 7.2F, 7.6F, new CubeDeformation(0.22F)),
                PartPose.offset(8.2F, -4.0F, 0.0F));

        leftArm.addOrReplaceChild("left_boulder_cap", CubeListBuilder.create()
                        .texOffs(88, 86).mirror().addBox(-3.0F, -4.2F, -3.2F, 6.5F, 5.0F, 6.5F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(3.4F, -2.5F, 0.0F, 0.08F, -0.14F, 0.26F));

        PartDefinition colL = leftArm.addOrReplaceChild("colossus_left_spire", CubeListBuilder.create()
                        .texOffs(0, 86).mirror().addBox(-2.2F, -11.5F, -2.2F, 4.4F, 12.5F, 4.4F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(4.6F, -3.2F, 0.5F, -0.15F, -0.12F, 0.46F));
        colL.addOrReplaceChild("colossus_l_elbow", CubeListBuilder.create()
                        .texOffs(88, 86).mirror().addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(1.2F, 14.5F, 3.2F, 0.35F, 0.0F, 0.25F));

        // Многослойный рельефный каменный щит Стража (плита + выступающая оправа + рунный центр!)
        leftArm.addOrReplaceChild("monolith_shield", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(5.2F, 3.5F, -5.8F, 2.2F, 17.8F, 11.6F, new CubeDeformation(0.18F))
                        .texOffs(20, 86).addBox(6.6F, 2.8F, -6.2F, 1.8F, 3.0F, 12.4F, new CubeDeformation(0.0F))
                        .texOffs(20, 86).addBox(6.6F, 18.8F, -6.2F, 1.8F, 3.0F, 12.4F, new CubeDeformation(0.0F))
                        .texOffs(34, 70).addBox(6.8F, 10.2F, -2.0F, 1.5F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // =====================================================================
        // 7. ТЯЖЁЛЫЕ НОГИ-СТОЛБЫ С НАКОЛЕННИКАМИ И КАМЕННЫМИ СТУПНЯМИ!
        // =====================================================================
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(98, 38).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F))
                        // Массивный выступающий каменный наколенник
                        .texOffs(56, 86).addBox(-3.5F, 3.0F, -3.8F, 7.0F, 4.2F, 7.2F, new CubeDeformation(0.10F))
                        // Широкая тяжёлая ступня-колонна у самой земли
                        .texOffs(56, 86).addBox(-3.6F, 9.2F, -4.0F, 7.2F, 3.8F, 7.6F, new CubeDeformation(0.12F)),
                PartPose.offset(-4.2F, 11.0F, 0.0F));

        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(98, 38).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, new CubeDeformation(0.0F))
                        .texOffs(56, 86).mirror().addBox(-3.5F, 3.0F, -3.8F, 7.0F, 4.2F, 7.2F, new CubeDeformation(0.10F))
                        .texOffs(56, 86).mirror().addBox(-3.6F, 9.2F, -4.0F, 7.2F, 3.8F, 7.6F, new CubeDeformation(0.12F)),
                PartPose.offset(4.2F, 11.0F, 0.0F));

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
        this.colossusCrown.visible = (isColossus || variant == ArcaneGolemEntity.VARIANT_BULWARK);

        // Уникальные монументальные детали ТОЛЬКО для Древнего Колосса!
        this.colossusHalo.visible = isColossus;
        this.colossusArmor.visible = isColossus;
        this.colossusRightSpire.visible = isColossus;
        this.colossusLeftSpire.visible = isColossus;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        float pulse = 0.7854F + Mth.sin(ageInTicks * (entity.isOverdriven() ? 0.35F : 0.14F)) * 0.12F;
        this.chestCrystal.zRot = pulse;

        if (isColossus) {
            // Парящий храмовый нимб за плечами Колосса плавно дышит и слегка покачивается!
            this.colossusHalo.y = -9.5F + Mth.sin(ageInTicks * 0.11F) * 1.4F;
            this.colossusHalo.zRot = Mth.sin(ageInTicks * 0.06F) * 0.07F;
        }

        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = -1.05F * Mth.triangleWave(limbSwing, 13.0F) * walk;
        this.leftLeg.xRot = 1.05F * Mth.triangleWave(limbSwing, 13.0F) * walk;

        int atkTick = entity.getAttackTick();
        if (atkTick > 0 && variant != ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float prog = Mth.triangleWave((float) atkTick, 10.0F);
            this.rightArm.xRot = -2.0F + 1.5F * prog;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK) ? -0.65F : (-2.0F + 1.5F * prog);
        } else {
            this.rightArm.xRot = (-0.2F + 1.15F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
            this.leftArm.xRot = (variant == ArcaneGolemEntity.VARIANT_BULWARK)
                    ? -0.45F + 0.20F * Mth.sin(ageInTicks * 0.10F)
                    : (-0.2F - 1.15F * Mth.triangleWave(limbSwing, 13.0F)) * walk;
        }

        if (variant == ArcaneGolemEntity.VARIANT_ARTILLERY) {
            float bobL = Mth.sin(ageInTicks * 0.16F) * 1.2F;
            float bobR = Mth.sin(ageInTicks * 0.16F + 2.4F) * 1.2F;
            float tiltAttack = atkTick > 0 ? (atkTick / 8.0F) * 0.45F : 0.0F;
            this.obeliskLeft.y = -2.0F + bobL;
            this.obeliskRight.y = -2.0F + bobR;
            this.obeliskLeft.xRot = 0.14F + tiltAttack;
            this.obeliskRight.xRot = 0.14F + tiltAttack;
            this.obeliskTop.y = -13.0F + Mth.cos(ageInTicks * 0.18F) * 1.0F;
            this.obeliskTop.yRot = ageInTicks * 0.08F;
        }

        if (variant == ArcaneGolemEntity.VARIANT_KAMIKAZE) {
            this.backRuneShards.xRot = Mth.sin(ageInTicks * 0.45F) * 0.09F;
        }
    }
}
