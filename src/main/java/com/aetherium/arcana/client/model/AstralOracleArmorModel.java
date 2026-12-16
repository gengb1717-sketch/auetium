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
 * 3D-броня «Астральный Звездочёт» (Astral Oracle — 128x128 UV):
 * - Голова: золотая лунная тиара-полумесяц, боковые вуали + НАКЛОННОЕ ВРАЩАЮЩЕЕСЯ КОЛЬЦО САТУРНА вокруг головы!
 * - Грудь: восточное звёздное кимоно с широкими рукавами-колоколами, поясом-оби + ВРАЩАЮЩАЯСЯ 3D-АСТРОЛЯБИЯ за спиной!
 * - Поножи: широкие струящиеся шаровары-хакама со звёздной вышивкой.
 * - Обувь: лёгкие сандалии/сапожки звездочёта.
 */
public class AstralOracleArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("astral_oracle_armor"), "main");

    private final ModelPart saturnRing;
    private final ModelPart chestGroup;
    private final ModelPart legsBodyGroup;
    private final ModelPart astroOuter;
    private final ModelPart astroInner;
    private final ModelPart rightThigh;
    private final ModelPart leftThigh;
    private final ModelPart rightBoot;
    private final ModelPart leftBoot;

    public AstralOracleArmorModel(ModelPart root) {
        super(root);
        this.saturnRing = this.head.getChild("saturn_ring");
        this.chestGroup = this.body.getChild("chest_group");
        this.legsBodyGroup = this.body.getChild("legs_body_group");
        this.astroOuter = this.chestGroup.getChild("astro_outer");
        this.astroInner = this.astroOuter.getChild("astro_inner");
        this.rightThigh = this.rightLeg.getChild("right_thigh");
        this.leftThigh = this.leftLeg.getChild("left_thigh");
        this.rightBoot = this.rightLeg.getChild("right_boot");
        this.leftBoot = this.leftLeg.getChild("left_boot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        // 1. HEAD: Золотая лунная тиара + боковые вуали + наклонное Кольцо Сатурна!
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -8.3F, -4.5F, 9.0F, 2.2F, 9.0F, new CubeDeformation(0.22F))
                        .texOffs(38, 0).addBox(-2.5F, -11.4F, -5.0F, 5.0F, 4.0F, 1.0F, new CubeDeformation(-0.10F)),
                PartPose.ZERO);

        head.addOrReplaceChild("veil_l", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(4.6F, -6.5F, -1.5F, 1.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);
        head.addOrReplaceChild("veil_r", CubeListBuilder.create()
                        .texOffs(52, 0).mirror().addBox(-5.6F, -6.5F, -1.5F, 1.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        // Наклонное орбитальное Кольцо Сатурна вокруг головы!
        PartDefinition saturn = head.addOrReplaceChild("saturn_ring", CubeListBuilder.create()
                        .texOffs(62, 0).addBox(-3.5F, -0.5F, -6.8F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(62, 0).addBox(-3.5F, -0.5F, 5.8F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(22, 34).addBox(-1.5F, -1.5F, -7.8F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.45F)),
                PartPose.offsetAndRotation(0.0F, -9.8F, 0.0F, 0.24F, 0.0F, -0.22F));
        saturn.addOrReplaceChild("saturn_sides", CubeListBuilder.create()
                        .texOffs(62, 0).addBox(-3.5F, -0.5F, -6.8F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(62, 0).addBox(-3.5F, -0.5F, 5.8F, 7.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.rotation(0.0F, 1.5708F, 0.0F));

        // 2. BODY: Кимоно + Пояс-Оби + ВРАЩАЮЩАЯСЯ 2-ОСНАЯ 3D-АСТРОЛЯБИЯ ЗА СПИНОЙ!
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition chest = body.addOrReplaceChild("chest_group", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.28F))
                        .texOffs(84, 34).addBox(-5.5F, -0.4F, -3.0F, 11.0F, 3.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        // Вращающаяся 3D-Астролябия (внешнее золотое кольцо + внутреннее контр-вращающееся кольцо + звезда!)
        PartDefinition astroOuter = chest.addOrReplaceChild("astro_outer", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -8.5F, -0.5F, 9.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 34).addBox(-4.5F, 6.9F, -0.5F, 9.0F, 1.6F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 5.0F, 4.6F));
        astroOuter.addOrReplaceChild("astro_outer_v", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -8.5F, -0.5F, 9.0F, 1.6F, 1.0F, new CubeDeformation(0.0F))
                        .texOffs(0, 34).addBox(-4.5F, 6.9F, -0.5F, 9.0F, 1.6F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.rotation(0.0F, 0.0F, 1.5708F));

        PartDefinition astroInner = astroOuter.addOrReplaceChild("astro_inner", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -5.5F, -0.5F, 9.0F, 1.4F, 1.0F, new CubeDeformation(-0.2F))
                        .texOffs(0, 34).addBox(-4.5F, 4.1F, -0.5F, 9.0F, 1.4F, 1.0F, new CubeDeformation(-0.2F))
                        .texOffs(22, 34).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);
        astroInner.addOrReplaceChild("astro_inner_v", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -5.5F, -0.5F, 9.0F, 1.4F, 1.0F, new CubeDeformation(-0.2F))
                        .texOffs(0, 34).addBox(-4.5F, 4.1F, -0.5F, 9.0F, 1.4F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.rotation(0.0F, 0.0F, 1.5708F));

        // Широкий пояс-оби (для слота LEGS!)
        body.addOrReplaceChild("legs_body_group", CubeListBuilder.create()
                        .texOffs(30, 14).addBox(-5.0F, 8.6F, -3.0F, 10.0F, 4.0F, 6.0F, new CubeDeformation(0.24F)),
                PartPose.ZERO);

        // 3. ARMS: Широкие трапециевидные рукава-колокола кимоно!
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(64, 14).addBox(-4.2F, -1.5F, -3.0F, 6.0F, 10.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(64, 14).mirror().addBox(-1.8F, -1.5F, -3.0F, 6.0F, 10.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // 4. LEGS (широкие шаровары-хакама!) & BOOTS
        PartDefinition rLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        rLeg.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(36, 34).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 8.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.ZERO);
        rLeg.addOrReplaceChild("right_boot", CubeListBuilder.create()
                        .texOffs(62, 34).addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.26F)),
                PartPose.ZERO);

        PartDefinition lLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        lLeg.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(36, 34).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 8.0F, 6.0F, new CubeDeformation(0.18F)),
                PartPose.ZERO);
        lLeg.addOrReplaceChild("left_boot", CubeListBuilder.create()
                        .texOffs(62, 34).mirror().addBox(-2.5F, 7.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.26F)),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        this.chestGroup.visible = (slot == EquipmentSlot.CHEST);
        this.legsBodyGroup.visible = (slot == EquipmentSlot.LEGS);
        this.rightThigh.visible = (slot == EquipmentSlot.LEGS);
        this.leftThigh.visible = (slot == EquipmentSlot.LEGS);
        this.rightBoot.visible = (slot == EquipmentSlot.FEET);
        this.leftBoot.visible = (slot == EquipmentSlot.FEET);

        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        if (slot == EquipmentSlot.HEAD) {
            this.saturnRing.yRot = t * 1.35f;
        } else if (slot == EquipmentSlot.CHEST) {
            this.astroOuter.zRot = t * 0.72f;
            this.astroInner.zRot = -t * 1.65f;
            this.astroInner.yRot = Mth.sin(t * 1.1f) * 0.55f;
        }
    }
}
