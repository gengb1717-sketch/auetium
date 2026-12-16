package com.aetherium.arcana.client.model;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.UndeadServantEntity;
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
 * 3D-модель Армии Скелетов Школы Смерти (v0.31.0 — 128x128 UV + EyesLayer):
 * - Тела скелетов сохранены с резными черепами, 3D-рёбрами, сквозным капюшоном и 2-сегментным плащом.
 * - ОРУЖИЕ ПОЛНОСТЬЮ ПЕРЕСОБРАНО В СКУЛЬПТУРНОЕ МНОГОДЕТАЛЬНОЕ 3D:
 *   • Костяной Рыцарь: 10-детальный Рунный Двуручник (навершие-кристалл, кожаная рукоять,
 *     изогнутая крылатая гарда с самоцветом и 3-ступенчатый сужающийся клинок с руническим долом!).
 *   • Пепельный Жрец: 10-детальный Изогнутый Посох-Кадило с дугой-крюком и КАЧАЮЩИМСЯ решётчатым фонарём душ!
 *   • Костяной Страж: 11-детальная Секира Палача (серповидное 3-сегментное лезвие, задний клевец,
 *     копейное остриё сверху) + сужающийся готический щит с объёмным 3D-черепом!
 */
public class UndeadServantModel extends HierarchicalModel<UndeadServantEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("undead_servant"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart openHood;
    private final ModelPart warCrown;
    private final ModelPart dreadPlate;
    private final ModelPart ribCage;
    private final ModelPart cloakUpper;
    private final ModelPart cloakLower;
    private final ModelPart tassetLeft;
    private final ModelPart tassetRight;
    private final ModelPart wraithRobe;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart knightSword;
    private final ModelPart acolyteStaff;
    private final ModelPart hangingCenser;
    private final ModelPart dreadHalberd;
    private final ModelPart dreadShield;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public UndeadServantModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.openHood = this.head.getChild("open_hood");
        this.warCrown = this.head.getChild("war_crown");
        this.dreadPlate = this.body.getChild("dread_plate");
        this.ribCage = this.body.getChild("rib_cage");
        this.cloakUpper = this.body.getChild("cloak_upper");
        this.cloakLower = this.cloakUpper.getChild("cloak_lower");
        this.tassetLeft = this.body.getChild("tasset_left");
        this.tassetRight = this.body.getChild("tasset_right");
        this.wraithRobe = this.body.getChild("wraith_robe");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.knightSword = this.rightArm.getChild("knight_sword");
        this.acolyteStaff = this.rightArm.getChild("acolyte_staff");
        this.hangingCenser = this.acolyteStaff.getChild("hanging_censer");
        this.dreadHalberd = this.rightArm.getChild("dread_halberd");
        this.dreadShield = this.leftArm.getChild("dread_shield");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 1. ТОРС СКЕЛЕТА (резные 3D-рёбра, позвоночник, пояс, 2-сегментный рваный плащ)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-3.0F, -11.0F, -2.0F, 6.0F, 11.0F, 4.0F, new CubeDeformation(0.0F))
                        .texOffs(22, 26).addBox(-4.0F, -2.2F, -2.5F, 8.0F, 4.0F, 5.0F, new CubeDeformation(0.05F))
                        .texOffs(44, 20).addBox(-1.5F, -8.2F, -2.65F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offset(0.0F, 11.2F, 0.0F));

        body.addOrReplaceChild("rib_cage", CubeListBuilder.create()
                        .texOffs(22, 20).addBox(-4.2F, -10.2F, -2.85F, 8.4F, 1.8F, 2.0F, new CubeDeformation(-0.1F))
                        .texOffs(22, 20).addBox(-3.8F, -7.4F, -2.85F, 7.6F, 1.8F, 2.0F, new CubeDeformation(-0.15F))
                        .texOffs(22, 20).addBox(-3.2F, -4.8F, -2.75F, 6.4F, 1.6F, 2.0F, new CubeDeformation(-0.18F)),
                PartPose.ZERO);

        body.addOrReplaceChild("dread_plate", CubeListBuilder.create()
                        .texOffs(82, 38).addBox(-5.0F, -11.4F, -3.1F, 10.0F, 9.2F, 6.2F, new CubeDeformation(0.15F)),
                PartPose.ZERO);

        PartDefinition cloakUp = body.addOrReplaceChild("cloak_upper", CubeListBuilder.create()
                        .texOffs(80, 26).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 9.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, -10.8F, 2.5F, 0.16F, 0.0F, 0.0F));
        cloakUp.addOrReplaceChild("cloak_lower", CubeListBuilder.create()
                        .texOffs(104, 26).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 9.0F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 8.8F, 0.0F, 0.12F, 0.0F, 0.0F));

        body.addOrReplaceChild("tasset_left", CubeListBuilder.create()
                        .texOffs(32, 38).addBox(-0.2F, 0.0F, -2.5F, 4.2F, 7.0F, 5.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.4F, 0.5F, 0.0F, 0.05F, 0.0F, -0.10F));
        body.addOrReplaceChild("tasset_right", CubeListBuilder.create()
                        .texOffs(32, 38).mirror().addBox(-4.0F, 0.0F, -2.5F, 4.2F, 7.0F, 5.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(-0.4F, 0.5F, 0.0F, 0.05F, 0.0F, 0.10F));

        body.addOrReplaceChild("wraith_robe", CubeListBuilder.create()
                        .texOffs(52, 38).addBox(-4.5F, 0.0F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.08F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 0.0F, 0.14F, 0.0F, 0.0F));

        // 2. ЧЕРЕП + ОТКРЫТЫЙ КАПЮШОН / БОЕВАЯ КОРОНА
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.2F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, -11.4F, 0.0F));

        PartDefinition hood = head.addOrReplaceChild("open_hood", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-4.5F, -9.0F, -4.6F, 9.0F, 9.0F, 9.0F, new CubeDeformation(0.28F)),
                PartPose.ZERO);
        hood.addOrReplaceChild("hood_tail", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-2.5F, -2.8F, 0.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.8F, 4.0F, -0.34F, 0.0F, 0.0F));

        PartDefinition crown = head.addOrReplaceChild("war_crown", CubeListBuilder.create()
                        .texOffs(72, 12).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.22F)),
                PartPose.ZERO);
        crown.addOrReplaceChild("horn_l", CubeListBuilder.create()
                        .texOffs(110, 12).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(4.4F, -8.0F, -0.6F, -0.35F, 0.14F, 0.42F));
        crown.addOrReplaceChild("horn_r", CubeListBuilder.create()
                        .texOffs(110, 12).mirror().addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(-4.4F, -8.0F, -0.6F, -0.35F, -0.14F, -0.42F));

        // 3. ПРАВАЯ РУКА + СКУЛЬПТУРНОЕ МНОГОДЕТАЛЬНОЕ 3D-ОРУЖИЕ!
        PartDefinition rArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(54, 26).addBox(-4.0F, -2.2F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.14F))
                        .texOffs(0, 38).addBox(-2.2F, 0.6F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(14, 38).addBox(-2.7F, 6.6F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(-5.0F, -9.6F, 0.0F));

        // === ОРУЖИЕ 1: РУННЫЙ ДВУРУЧНИК ПРАХА (10-детальный сужающийся меч с крылатой гардой!) ===
        PartDefinition sword = rArm.addOrReplaceChild("knight_sword", CubeListBuilder.create()
                        // Кожаная рукоять + кристальное навершие-противовес!
                        .texOffs(0, 58).addBox(-0.8F, -0.8F, -0.8F, 1.6F, 5.6F, 1.6F, new CubeDeformation(-0.1F))
                        .texOffs(30, 68).addBox(-1.0F, 4.4F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F))
                        // Центральный узел гарды с сияющей руной
                        .texOffs(10, 58).addBox(-1.4F, -2.8F, -1.4F, 2.8F, 2.8F, 2.8F, new CubeDeformation(-0.1F))
                        // 3-ступенчатый сужающийся к острию клинок с широким долом и тонкой режущей кромкой!
                        .texOffs(0, 68).addBox(-0.5F, -11.4F, -2.0F, 1.0F, 9.0F, 4.0F, new CubeDeformation(-0.12F))
                        .texOffs(12, 68).addBox(-0.45F, -18.8F, -1.5F, 0.9F, 8.0F, 3.0F, new CubeDeformation(-0.12F))
                        .texOffs(22, 68).addBox(-0.35F, -23.0F, -1.0F, 0.7F, 4.8F, 2.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-0.8F, 11.4F, -1.5F, 1.38F, 0.0F, 0.0F));

        // Изогнутые крылья-квиллоны гарды + бритвенное остриё-ромб на самом кончике меча!
        sword.addOrReplaceChild("guard_front", CubeListBuilder.create()
                        .texOffs(24, 58).addBox(-0.75F, -0.9F, -4.6F, 1.5F, 1.8F, 4.6F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -0.6F, 0.34F, 0.0F, 0.0F));
        sword.addOrReplaceChild("guard_back", CubeListBuilder.create()
                        .texOffs(24, 58).mirror().addBox(-0.75F, -0.9F, 0.0F, 1.5F, 1.8F, 4.6F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 0.6F, -0.34F, 0.0F, 0.0F));
        sword.addOrReplaceChild("blade_needle", CubeListBuilder.create()
                        .texOffs(22, 68).addBox(-0.3F, -1.2F, -1.2F, 0.6F, 2.4F, 2.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -22.8F, 0.0F, 0.7854F, 0.0F, 0.0F));

        // === ОРУЖИЕ 2: ИЗОГНУТЫЙ ПОСОХ-КАДИЛО ПЕПЕЛЬНОГО ЖРЕЦА (с качающимся фонарём душ!) ===
        PartDefinition staff = rArm.addOrReplaceChild("acolyte_staff", CubeListBuilder.create()
                        .texOffs(0, 84).addBox(-0.75F, -14.0F, -0.75F, 1.5F, 21.5F, 1.5F, new CubeDeformation(-0.08F))
                        .texOffs(30, 68).addBox(-1.0F, 7.2F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(-0.8F, 11.0F, -1.5F, 1.24F, 0.0F, 0.0F));

        // Изогнутая 3-сегментная готическая дуга-крюк на вершине посоха!
        PartDefinition crook1 = staff.addOrReplaceChild("crook_1", CubeListBuilder.create()
                        .texOffs(70, 84).addBox(-0.85F, -4.6F, -0.85F, 1.7F, 4.8F, 1.7F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -13.6F, 0.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition crook2 = crook1.addOrReplaceChild("crook_2", CubeListBuilder.create()
                        .texOffs(70, 84).addBox(-0.80F, -4.5F, -0.80F, 1.6F, 4.6F, 1.6F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -4.2F, 0.0F, -0.85F, 0.0F, 0.0F));
        crook2.addOrReplaceChild("crook_3", CubeListBuilder.create()
                        .texOffs(70, 84).addBox(-0.70F, -3.6F, -0.70F, 1.4F, 3.8F, 1.4F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -0.95F, 0.0F, 0.0F));

        // Свободно качающийся на цепочке решётчатый готический фонарь душ с кристаллом внутри!
        staff.addOrReplaceChild("hanging_censer", CubeListBuilder.create()
                        .texOffs(80, 84).addBox(-2.0F, 0.8F, -2.0F, 4.0F, 2.2F, 4.0F, new CubeDeformation(-0.1F))
                        .texOffs(80, 94).addBox(-1.8F, 2.8F, -1.8F, 3.6F, 4.8F, 3.6F, new CubeDeformation(0.0F))
                        .texOffs(98, 94).addBox(-1.0F, 3.7F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F))
                        .texOffs(80, 84).addBox(-1.3F, 7.4F, -1.3F, 2.6F, 1.6F, 2.6F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -16.2F, -5.2F, -1.24F, 0.0F, 0.0F));

        // === ОРУЖИЕ 3: СЕКИРА ПАЛАЧА КОСТЯНОГО СТРАЖА (11-детальная алебарда с серповидным лезвием и клевцом!) ===
        PartDefinition halberd = rArm.addOrReplaceChild("dread_halberd", CubeListBuilder.create()
                        .texOffs(0, 84).addBox(-0.85F, -16.5F, -0.85F, 1.7F, 24.0F, 1.7F, new CubeDeformation(0.0F))
                        // Центральный кованый узел с сияющим глазом
                        .texOffs(10, 58).addBox(-1.5F, -17.5F, -1.5F, 3.0F, 3.6F, 3.0F, new CubeDeformation(0.0F))
                        // Верхний ступенчатый копейный наконечник алебарды!
                        .texOffs(12, 68).addBox(-0.45F, -23.0F, -1.4F, 0.9F, 5.8F, 2.8F, new CubeDeformation(-0.12F))
                        .texOffs(22, 68).addBox(-0.35F, -26.5F, -0.95F, 0.7F, 4.0F, 1.9F, new CubeDeformation(-0.12F))
                        // Нижний шип на торце древка
                        .texOffs(22, 68).addBox(-0.4F, 7.2F, -0.9F, 0.8F, 3.2F, 1.8F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(-0.8F, 11.5F, -1.5F, 1.40F, 0.0F, 0.0F));

        // 3-сегментное изогнутое СЕРПОВИДНОЕ ЛЕЗВИЕ СЕКИРЫ (верхний рог + широкое пузо + нижняя борода!)
        halberd.addOrReplaceChild("axe_mid", CubeListBuilder.create()
                        .texOffs(26, 84).addBox(-0.5F, -3.0F, -6.4F, 1.0F, 6.0F, 6.0F, new CubeDeformation(-0.12F)),
                PartPose.offset(0.0F, -15.6F, -0.6F));
        halberd.addOrReplaceChild("axe_horn_up", CubeListBuilder.create()
                        .texOffs(10, 84).addBox(-0.45F, -3.6F, -6.4F, 0.9F, 3.8F, 5.8F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0.0F, -17.4F, -0.4F, 0.42F, 0.0F, 0.0F));
        halberd.addOrReplaceChild("axe_beard_low", CubeListBuilder.create()
                        .texOffs(42, 84).addBox(-0.45F, 0.0F, -5.6F, 0.9F, 3.8F, 5.2F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0.0F, -13.4F, -0.5F, -0.46F, 0.0F, 0.0F));
        // Задний изогнутый бронебойный клевец!
        halberd.addOrReplaceChild("war_pick_rear", CubeListBuilder.create()
                        .texOffs(56, 84).addBox(-0.5F, -1.0F, 0.4F, 1.0F, 2.0F, 5.2F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -16.0F, 0.8F, -0.28F, 0.0F, 0.0F));

        // 4. ЛЕВАЯ РУКА + СКУЛЬПТУРНЫЙ ГОТИЧЕСКИЙ КАПЛЕВИДНЫЙ ЩИТ С 3D-ЧЕРЕПОМ!
        PartDefinition lArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(54, 26).mirror().addBox(-2.0F, -2.2F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.14F))
                        .texOffs(0, 38).mirror().addBox(-0.8F, 0.6F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(14, 38).mirror().addBox(-1.3F, 6.6F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(5.0F, -9.6F, 0.0F));

        lArm.addOrReplaceChild("dread_shield", CubeListBuilder.create()
                        // Сужающийся 3-ярусный каплевидный рыцарский щит + объёмный 3D-череп в центре!
                        .texOffs(40, 58).addBox(2.2F, -0.5F, -4.5F, 2.0F, 10.0F, 9.0F, new CubeDeformation(0.08F))
                        .texOffs(64, 58).addBox(2.3F, 9.2F, -3.5F, 1.8F, 6.0F, 7.0F, new CubeDeformation(0.06F))
                        .texOffs(84, 58).addBox(2.4F, 14.8F, -2.0F, 1.6F, 3.6F, 4.0F, new CubeDeformation(0.04F))
                        .texOffs(98, 58).addBox(3.4F, 3.0F, -2.5F, 1.5F, 5.0F, 5.0F, new CubeDeformation(-0.10F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // 5. КОСТЯНЫЕ НОГИ В ЛАТНЫХ ПОНОЖАХ
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(14, 38).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(-2.2F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 38).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F))
                        .texOffs(14, 38).mirror().addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.08F)),
                PartPose.offset(2.2F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(UndeadServantEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        int v = entity.getVariant();
        boolean isDread = (v == UndeadServantEntity.VARIANT_JUGGERNAUT);
        boolean isAcolyte = (v == UndeadServantEntity.VARIANT_ARCHER);

        this.openHood.visible = isAcolyte;
        this.warCrown.visible = !isAcolyte;
        this.dreadPlate.visible = isDread;
        this.ribCage.visible = !isDread;
        this.knightSword.visible = (v == UndeadServantEntity.VARIANT_KNIGHT);
        this.acolyteStaff.visible = isAcolyte;
        this.dreadHalberd.visible = isDread;
        this.dreadShield.visible = isDread;

        this.wraithRobe.visible = isAcolyte;
        this.rightLeg.visible = !isAcolyte;
        this.leftLeg.visible = !isAcolyte;
        this.tassetLeft.visible = !isAcolyte;
        this.tassetRight.visible = !isAcolyte;

        this.rightArm.x = isDread ? -6.2F : -5.0F;
        this.leftArm.x = isDread ? 6.2F : 5.0F;

        int rise = entity.getRiseTick();
        float riseDrop = (rise / 12.0F) * 24.0F;
        float hover = isAcolyte ? (-1.6F + Mth.sin(ageInTicks * 0.16F) * 1.0F) : 0.0F;
        this.root.y = riseDrop + hover;

        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.05F * walk;
        this.leftLeg.xRot = -Mth.cos(limbSwing * 0.6662F) * 1.05F * walk;

        this.cloakUpper.xRot = 0.16F + walk * 0.42F + Mth.sin(ageInTicks * 0.16F) * 0.06F;
        this.cloakLower.xRot = 0.10F + walk * 0.24F + Mth.sin(ageInTicks * 0.22F - 0.9F) * 0.09F;
        this.wraithRobe.xRot = 0.14F + walk * 0.22F + Mth.sin(ageInTicks * 0.18F) * 0.07F;

        // Маятниковое качание подвесного фонаря-кадила у Пепельного Жреца!
        this.hangingCenser.xRot = -1.24F + Mth.sin(ageInTicks * 0.22F) * (0.14F + walk * 0.22F);
        this.hangingCenser.zRot = Mth.cos(ageInTicks * 0.18F) * (0.12F + walk * 0.18F);

        int atk = entity.getAttackTick();
        if (atk > 0) {
            float p = 1.0F - (atk / 10.0F);
            if (isAcolyte) {
                this.rightArm.xRot = -1.35F - Mth.sin(p * (float) Math.PI) * 0.35F;
            } else {
                this.rightArm.xRot = -2.10F + p * 2.40F;
            }
        } else {
            this.rightArm.xRot = isAcolyte ? -0.62F : (-0.24F + Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 0.80F * walk);
        }
        this.leftArm.xRot = isDread ? -0.46F : (Mth.cos(limbSwing * 0.6662F) * 0.80F * walk);
    }
}
