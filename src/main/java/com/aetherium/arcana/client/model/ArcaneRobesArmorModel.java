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
import net.minecraft.world.phys.Vec3;

/**
 * Полноценная кастомная 3D-модель брони для Шляпы Волшебника и Плаща Архимага (128x128 UV):
 * - Шляпа: широкие фигурные поля с золотой каймой и звёздной подкладкой, золотая лента с 3D-пряжкой и кристаллом,
 *   4-секционный изогнутый остроконечный колпак и качающийся на цепочке золотой полумесяц.
 * - Плащ Архимага: высокий распахнутый воротник, многослойные золотые рунные наплечники, широкие рукава-манжеты,
 *   пояс с 3D-пряжкой и двумя флаконами маны, полы мантии и 2-сегментный развевающийся на ветру и беге звёздный плащ!
 */
public class ArcaneRobesArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("arcane_robes"), "main");

    // Анимируемые дочерние части Шляпы
    private final ModelPart coneTier1;
    private final ModelPart coneTier2;
    private final ModelPart coneTier3;
    private final ModelPart coneTip;
    private final ModelPart moonCharm;

    // Анимируемые дочерние части Плаща и Мантии
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;

    public ArcaneRobesArmorModel(ModelPart root) {
        super(root);
        this.coneTier1 = this.head.getChild("cone_tier1");
        this.coneTier2 = this.coneTier1.getChild("cone_tier2");
        this.coneTier3 = this.coneTier2.getChild("cone_tier3");
        this.coneTip = this.coneTier3.getChild("cone_tip");
        this.moonCharm = this.coneTip.getChild("moon_charm");

        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Обязательные пустые части HumanoidModel (чтобы не рисовать ванильные коробки)
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // =====================================================================
        // 1. 3D ШЛЯПА ВОЛШЕБНИКА (привязана к head, лицо 100% открыто!)
        // =====================================================================
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Плотная внутренняя тулья на макушке (y = -8.6..-6.6, не закрывает глаза!)
                        .texOffs(0, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.05F))
                        // Основная широкая фигурная пола с золотым ободом и звёздной изнанкой
                        .texOffs(37, 0).addBox(-7.0F, -8.3F, -7.0F, 14.0F, 1.0F, 14.0F, new CubeDeformation(0.15F))
                        // Золотая лента-обруч вокруг основания колпака
                        .texOffs(29, 16).addBox(-4.5F, -10.4F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.22F))
                        // Выпуклая 3D золотая пряжка спереди
                        .texOffs(66, 16).addBox(-2.0F, -10.9F, -5.25F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.05F))
                        // Сияющий объёмный аметистово-голубой кристалл в центре пряжки
                        .texOffs(77, 16).addBox(-1.0F, -10.4F, -5.65F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.ZERO);

        // Изогнутые передний и задний козырьки полей (создают мягкую волну шляпы)
        head.addOrReplaceChild("brim_front", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-6.0F, -0.5F, -2.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, -6.9F, 0.14F, 0.0F, 0.0F));
        head.addOrReplaceChild("brim_back", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-6.0F, -0.5F, 0.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.10F)),
                PartPose.offsetAndRotation(0.0F, -7.8F, 6.9F, 0.16F, 0.0F, 0.0F));

        // 4-секционный плавно загнутый остроконечный колпак!
        PartDefinition cone1 = head.addOrReplaceChild("cone_tier1", CubeListBuilder.create()
                        .texOffs(84, 16).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -10.1F, 0.0F, -0.10F, 0.0F, 0.05F));

        PartDefinition cone2 = cone1.addOrReplaceChild("cone_tier2", CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.3F, -0.22F, 0.0F, 0.14F));

        PartDefinition cone3 = cone2.addOrReplaceChild("cone_tier3", CubeListBuilder.create()
                        .texOffs(25, 29).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.2F, -3.5F, 0.4F, -0.34F, 0.0F, 0.24F));

        PartDefinition coneTip = cone3.addOrReplaceChild("cone_tip", CubeListBuilder.create()
                        .texOffs(42, 29).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.4F, -3.4F, 0.4F, -0.28F, 0.0F, 0.42F));

        // Подвесной золотой полумесяц на цепочке с самого кончика шляпы!
        coneTip.addOrReplaceChild("moon_charm", CubeListBuilder.create()
                        .texOffs(51, 29).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.18F))
                        .texOffs(56, 29).addBox(-1.0F, 1.8F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(0.9F, -2.5F, 0.0F, 0.72F, 0.0F, -0.78F));

        // =====================================================================
        // 2. 3D ПЛАЩ И МАНТИЯ АРХИМАГА (body + right_arm + left_arm)
        // =====================================================================
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        // Основная приталенная мантия с золотыми лацканами, звёздным центром и поясом
                        .texOffs(63, 29).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.25F))
                        // Выпуклая 3D золотая застёжка-брошь на груди с кристаллом
                        .texOffs(111, 29).addBox(-1.5F, 1.2F, -3.15F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.02F))
                        // Выпуклая 3D золотая пряжка на поясе
                        .texOffs(92, 29).addBox(-1.5F, 9.2F, -3.15F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
                        // Два подвесных мини-флакона маны на поясе (бирюзовый и аметистовый)
                        .texOffs(101, 29).addBox(-3.6F, 10.2F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
                        .texOffs(106, 29).addBox(-2.2F, 10.5F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F)),
                PartPose.ZERO);

        // Высокий царственный распахнутый воротник Архимага (задняя + 2 боковые створки)
        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(0, 47).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.35F, -0.28F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_left", CubeListBuilder.create()
                        .texOffs(23, 47).addBox(-0.5F, -4.0F, -2.5F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(4.65F, 0.5F, 0.35F, -0.10F, 0.22F, 0.28F));
        body.addOrReplaceChild("collar_right", CubeListBuilder.create()
                        .texOffs(23, 47).mirror().addBox(-0.5F, -4.0F, -2.5F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(-4.65F, 0.5F, 0.35F, -0.10F, -0.22F, -0.28F));

        // Распашные боковые полы мантии ниже пояса (динамически отклоняются при шаге!)
        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(94, 47).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(94, 47).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        // 2-СЕГМЕНТНЫЙ РАЗВЕВАЮЩИЙСЯ ЗВЁЗДНЫЙ ПЛАЩ ЗА СПИНОЙ!
        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(36, 47).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.16F, 0.0F, 0.0F));

        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(63, 47).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // =====================================================================
        // 3. СКУЛЬПТУРНЫЕ ЗОЛОТЫЕ НАПЛЕЧНИКИ И ШИРОКИЕ РУКАВА МАГА
        // =====================================================================
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        // Основной фиолетовый рукав
                        .texOffs(46, 62).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        // Широкая золотая рунная манжета у запястья
                        .texOffs(67, 62).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));

        rightArm.addOrReplaceChild("pauldron_r_top", CubeListBuilder.create()
                        .texOffs(0, 62).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.14F));
        rightArm.addOrReplaceChild("pauldron_r_sub", CubeListBuilder.create()
                        .texOffs(25, 62).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));

        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(46, 62).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(67, 62).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        leftArm.addOrReplaceChild("pauldron_l_top", CubeListBuilder.create()
                        .texOffs(0, 62).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.14F));
        leftArm.addOrReplaceChild("pauldron_l_sub", CubeListBuilder.create()
                        .texOffs(25, 62).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    /**
     * Живая процедурная физика ткани:
     * - Кончик Шляпы и подвесной полумесяц плавно покачиваются на ветру, при беге и прыжках.
     * - 2-сегментный Плащ Архимага реалистично развевается за спиной в зависимости от скорости и полёта!
     */
    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float timeSec = (System.currentTimeMillis() % 120000L) / 1000.0f;

        Vec3 vel = entity.getDeltaMovement();
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float moveFactor = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        float fallLift = entity.onGround() ? 0.0f : Mth.clamp((float) (-vel.y) * 0.85f + 0.25f, 0.0f, 0.65f);
        float crouchOffset = entity.isCrouching() ? 0.22f : 0.0f;

        if (slot == EquipmentSlot.HEAD) {
            float breeze = Mth.sin(timeSec * 2.2f + entity.getId()) * 0.04f;
            float runLag = moveFactor * 0.14f;

            this.coneTier1.xRot = -0.10f - runLag * 0.25f;
            this.coneTier1.zRot = 0.05f + breeze * 0.5f;

            this.coneTier2.xRot = -0.22f - runLag * 0.45f;
            this.coneTier2.zRot = 0.14f + breeze * 0.8f;

            this.coneTier3.xRot = -0.34f - runLag * 0.65f + Mth.sin(timeSec * 3.1f) * 0.04f;
            this.coneTier3.zRot = 0.24f + breeze * 1.1f;

            this.coneTip.xRot = -0.28f - runLag * 0.55f + Mth.cos(timeSec * 3.4f) * 0.06f;
            this.coneTip.zRot = 0.42f + Mth.sin(timeSec * 2.8f) * 0.07f;

            // Маятниковое качание золотого полумесяца на кончике шляпы!
            float pendulum = Mth.sin(timeSec * 4.4f + entity.getId() * 0.7f) * (0.14f + moveFactor * 0.22f);
            this.moonCharm.xRot = 0.72f + runLag * 0.35f + pendulum * 0.5f;
            this.moonCharm.zRot = -0.78f + pendulum;
        } else if (slot == EquipmentSlot.CHEST) {
            float windA = Mth.sin(timeSec * 2.7f + entity.getId()) * (0.045f + moveFactor * 0.06f);
            float windB = Mth.sin(timeSec * 3.8f - 1.1f + entity.getId()) * (0.06f + moveFactor * 0.09f);

            // Верхняя секция плаща поднимается назад на беге и при падении/полёте
            this.capeUpper.xRot = Mth.clamp(0.14f + crouchOffset + moveFactor * 0.52f + fallLift * 0.55f + windA, 0.08f, 1.28f);
            this.capeUpper.zRot = Mth.cos(timeSec * 1.9f) * 0.025f;

            // Нижняя секция плаща запаздывает по фазе -> живая волна ткани!
            this.capeLower.xRot = Mth.clamp(0.08f + moveFactor * 0.28f + fallLift * 0.28f + windB, -0.18f, 0.72f);

            // Боковые полы мантии мягко расходятся при беге
            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + moveFactor * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + moveFactor * 0.14f + Math.max(0.0f, -stride);
            this.skirtLeft.zRot = -0.08f - moveFactor * 0.08f;
            this.skirtRight.zRot = 0.08f + moveFactor * 0.08f;
        }
    }
}
