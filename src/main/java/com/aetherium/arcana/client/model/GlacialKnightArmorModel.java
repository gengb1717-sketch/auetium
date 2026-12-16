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
 * Полностью переработанная 3D-модель 2-частного комплекта «Вечная Зима» (v0.32.0 — 128x128 UV):
 * - Корона Вечной Зимы: изящная серебряно-ледяная диадема (без громоздкого белого обруча!),
 *   гранёный ледяной кристалл во лбу, парящий мини-кристалл выше лба, 2 загнутых назад кристальных
 *   крыла-рога на висках и 2 качающиеся ледяные серьги-подвески!
 * - Одеяние Вечной Зимы: высокий распахнутый воротник Ледяной Королевы, 6 ПАРЯЩИХ ГРАНЁНЫХ 3D-ЛЕДЫШЕК
 *   ВЕЕРОМ ЗА СПИНОЙ (дышат, парят и раскрываются при прыжке и беге!), ледяные наплечники со льдинками,
 *   2 крио-флакона и книга на поясе, распашные сапфировые полы и 2-сегментный шёлковый плащ со снежинкой!
 */
public class GlacialKnightArmorModel<T extends LivingEntity> extends HumanoidModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(AetheriumMod.id("glacial_knight_armor"), "main");

    // Анимируемые части Короны
    private final ModelPart floatGem;
    private final ModelPart earL;
    private final ModelPart earR;

    // 6 парящих 3D-ледышек веером за спиной + живой плащ и аксессуары!
    private final ModelPart shardL1;
    private final ModelPart shardL2;
    private final ModelPart shardL3;
    private final ModelPart shardR1;
    private final ModelPart shardR2;
    private final ModelPart shardR3;
    private final ModelPart capeUpper;
    private final ModelPart capeLower;
    private final ModelPart skirtLeft;
    private final ModelPart skirtRight;
    private final ModelPart hipTome;

    public GlacialKnightArmorModel(ModelPart root) {
        super(root);
        this.floatGem = this.head.getChild("float_gem");
        this.earL = this.head.getChild("ear_l");
        this.earR = this.head.getChild("ear_r");

        this.shardL1 = this.body.getChild("shard_l1");
        this.shardL2 = this.body.getChild("shard_l2");
        this.shardL3 = this.body.getChild("shard_l3");
        this.shardR1 = this.body.getChild("shard_r1");
        this.shardR2 = this.body.getChild("shard_r2");
        this.shardR3 = this.body.getChild("shard_r3");
        this.capeUpper = this.body.getChild("cape_upper");
        this.capeLower = this.capeUpper.getChild("cape_lower");
        this.skirtLeft = this.body.getChild("skirt_left");
        this.skirtRight = this.body.getChild("skirt_right");
        this.hipTome = this.body.getChild("hip_tome");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. КОРОНА ВЕЧНОЙ ЗИМЫ (элегантная открытая диадема, загнутые назад ледяные крылья и парящий алмаз льда!)
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // Тонкий изящный серебряно-ледяной обруч (НЕ закрывает лицо и НЕ выглядит громоздким!)
                        .texOffs(0, 0).addBox(-4.5F, -8.2F, -4.5F, 9.0F, 1.8F, 9.0F, new CubeDeformation(0.22F))
                        // Резная серебряная оправа во лбу + яркий ледяной ромб!
                        .texOffs(38, 0).addBox(-2.0F, -9.4F, -5.15F, 4.0F, 2.8F, 1.0F, new CubeDeformation(-0.10F))
                        .texOffs(50, 0).addBox(-1.0F, -8.9F, -5.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.14F)),
                PartPose.ZERO);

        // Парящий вращающийся мини-кристалл льда прямо над центром диадемы!
        head.addOrReplaceChild("float_gem", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.28F)),
                PartPose.offsetAndRotation(0.0F, -11.6F, -4.4F, 0.7854F, 0.0F, 0.7854F));

        // 2 пары элегантных загнутых НАЗАД ледяных крыльев-диадем по бокам висков!
        PartDefinition wl = head.addOrReplaceChild("wing_l_a", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(0.0F, -2.0F, 0.0F, 1.0F, 2.6F, 5.6F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(4.55F, -7.2F, -2.0F, 0.36F, 0.34F, 0.14F));
        wl.addOrReplaceChild("wing_l_b", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(0.1F, -1.5F, 0.0F, 0.9F, 2.0F, 4.8F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(0.2F, -0.4F, 4.6F, 0.24F, 0.18F, 0.08F));

        PartDefinition wr = head.addOrReplaceChild("wing_r_a", CubeListBuilder.create()
                        .texOffs(58, 0).mirror().addBox(-1.0F, -2.0F, 0.0F, 1.0F, 2.6F, 5.6F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(-4.55F, -7.2F, -2.0F, 0.36F, -0.34F, -0.14F));
        wr.addOrReplaceChild("wing_r_b", CubeListBuilder.create()
                        .texOffs(74, 0).mirror().addBox(-1.0F, -1.5F, 0.0F, 0.9F, 2.0F, 4.8F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(-0.2F, -0.4F, 4.6F, 0.24F, -0.18F, -0.08F));

        // Тонкие качающиеся ледяные подвески у висков!
        head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.6F, 1.0F, new CubeDeformation(-0.18F)),
                PartPose.offset(4.65F, -6.3F, -1.5F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                        .texOffs(88, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.6F, 1.0F, new CubeDeformation(-0.18F)),
                PartPose.offset(-4.65F, -6.3F, -1.5F));

        // 2. ОДЕЯНИЕ ВЕЧНОЙ ЗИМЫ (высокий кристальный воротник + 6 ПАРЯЩИХ 3D-ЛЕДЫШЕК ВЕЕРОМ ЗА СПИНОЙ!)
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.5F, -0.2F, -2.5F, 9.0F, 12.0F, 5.0F, new CubeDeformation(0.25F))
                        .texOffs(66, 14).addBox(-1.6F, 1.5F, -3.15F, 3.2F, 3.2F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(50, 0).addBox(-1.0F, 2.1F, -3.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.20F))
                        .texOffs(76, 14).addBox(-1.5F, 9.2F, -3.18F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.06F))
                        .texOffs(86, 14).addBox(-3.5F, 10.2F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
                        .texOffs(92, 14).addBox(-2.1F, 10.5F, -3.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.10F)),
                PartPose.ZERO);

        body.addOrReplaceChild("hip_tome", CubeListBuilder.create()
                        .texOffs(98, 14).addBox(-1.4F, 0.0F, -0.9F, 2.8F, 3.8F, 1.8F, new CubeDeformation(-0.08F)),
                PartPose.offsetAndRotation(3.3F, 10.2F, -2.5F, 0.08F, -0.22F, -0.10F));

        // Высокий распахнутый воротник Ледяной Королевы (задняя корона + 2 высокие расходящиеся створки!)
        body.addOrReplaceChild("collar_back", CubeListBuilder.create()
                        .texOffs(44, 14).addBox(-4.5F, -4.8F, 0.0F, 9.0F, 4.8F, 1.0F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 2.35F, -0.34F, 0.0F, 0.0F));
        body.addOrReplaceChild("collar_l", CubeListBuilder.create()
                        .texOffs(30, 14).addBox(-0.5F, -5.2F, -2.5F, 1.0F, 5.2F, 5.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(4.55F, 0.5F, 0.45F, -0.14F, 0.24F, 0.34F));
        body.addOrReplaceChild("collar_r", CubeListBuilder.create()
                        .texOffs(30, 14).mirror().addBox(-0.5F, -5.2F, -2.5F, 1.0F, 5.2F, 5.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-4.55F, 0.5F, 0.45F, -0.14F, -0.24F, -0.34F));

        // === 6 СКУЛЬПТУРНЫХ ПАРЯЩИХ 3D-ЛЕДЫШЕК ВЕЕРОМ ЗА СПИНОЙ (по 3 с каждой стороны, заострённые ромбовидные кристаллы!) ===
        addIceShard(body, "shard_l1",  4.8F, -1.6F, 4.6F, 0.16F, -0.24F,  0.34F, 1.05F);
        addIceShard(body, "shard_l2",  7.6F,  2.2F, 4.2F, 0.12F, -0.32F,  0.66F, 0.90F);
        addIceShard(body, "shard_l3",  6.4F,  6.2F, 4.0F, 0.08F, -0.26F,  1.02F, 0.74F);

        addIceShard(body, "shard_r1", -4.8F, -1.6F, 4.6F, 0.16F,  0.24F, -0.34F, 1.05F);
        addIceShard(body, "shard_r2", -7.6F,  2.2F, 4.2F, 0.12F,  0.32F, -0.66F, 0.90F);
        addIceShard(body, "shard_r3", -6.4F,  6.2F, 4.0F, 0.08F,  0.26F, -1.02F, 0.74F);

        // Распашные полы мантии + 2-сегментный шёлковый морозный плащ со снежинкой!
        body.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-0.3F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(0.35F, 11.4F, 0.0F, 0.05F, 0.0F, -0.08F));
        body.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                        .texOffs(0, 34).mirror().addBox(-4.7F, 0.0F, -2.5F, 5.0F, 9.2F, 5.0F, new CubeDeformation(0.16F)),
                PartPose.offsetAndRotation(-0.35F, 11.4F, 0.0F, 0.05F, 0.0F, 0.08F));

        PartDefinition capeUpper = body.addOrReplaceChild("cape_upper", CubeListBuilder.create()
                        .texOffs(22, 34).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 2.55F, 0.15F, 0.0F, 0.0F));
        capeUpper.addOrReplaceChild("cape_lower", CubeListBuilder.create()
                        .texOffs(50, 34).addBox(-7.0F, 0.0F, 0.0F, 14.0F, 9.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 8.85F, 0.0F, 0.10F, 0.0F, 0.0F));

        // 3. СКУЛЬПТУРНЫЕ ЛЕДЯНЫЕ НАПЛЕЧНИКИ С ОСТРЫМИ ЛЬДИНКАМИ И РУКАВА С СЕРЕБРЯНЫМИ МАНЖЕТАМИ!
        PartDefinition rArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 50).addBox(-3.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 50).addBox(-4.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rArm.addOrReplaceChild("p_r_top", CubeListBuilder.create()
                        .texOffs(82, 34).addBox(-3.8F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.3F, -0.3F, 0.0F, 0.0F, 0.0F, -0.16F));
        rArm.addOrReplaceChild("p_r_sub", CubeListBuilder.create()
                        .texOffs(108, 34).addBox(-3.6F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(-0.3F, 0.3F, 0.0F, 0.0F, 0.0F, -0.08F));
        rArm.addOrReplaceChild("p_r_icicle", CubeListBuilder.create()
                        .texOffs(70, 50).addBox(-0.5F, -3.8F, -1.0F, 1.0F, 3.8F, 2.0F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(-3.7F, -2.0F, 0.2F, -0.26F, 0.0F, -0.48F));

        PartDefinition lArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 50).mirror().addBox(-1.5F, -1.8F, -2.5F, 5.0F, 8.0F, 5.0F, new CubeDeformation(0.18F))
                        .texOffs(22, 50).mirror().addBox(-2.0F, 6.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.05F)),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        lArm.addOrReplaceChild("p_l_top", CubeListBuilder.create()
                        .texOffs(82, 34).mirror().addBox(-2.2F, -2.8F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.3F, -0.3F, 0.0F, 0.0F, 0.0F, 0.16F));
        lArm.addOrReplaceChild("p_l_sub", CubeListBuilder.create()
                        .texOffs(108, 34).mirror().addBox(-1.4F, 0.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.28F)),
                PartPose.offsetAndRotation(0.3F, 0.3F, 0.0F, 0.0F, 0.0F, 0.08F));
        lArm.addOrReplaceChild("p_l_icicle", CubeListBuilder.create()
                        .texOffs(70, 50).mirror().addBox(-0.5F, -3.8F, -1.0F, 1.0F, 3.8F, 2.0F, new CubeDeformation(-0.14F)),
                PartPose.offsetAndRotation(3.7F, -2.0F, 0.2F, -0.26F, 0.0F, 0.48F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    /**
     * Строит изящный заострённый 3-сегментный ромбовидный кристалл льда (верхнее остриё + гранёное тело + нижний конус)!
     */
    private static void addIceShard(PartDefinition parent, String name,
                                    float x, float y, float z,
                                    float rx, float ry, float rz, float s) {
        parent.addOrReplaceChild(name, CubeListBuilder.create()
                        // Центральное гранёное тело ледышки
                        .texOffs(48, 50).addBox(-0.9F * s, -3.4F * s, -1.2F * s, 1.8F * s, 6.8F * s, 2.4F * s, new CubeDeformation(-0.18F))
                        // Верхнее острое сужающееся остриё кристалла
                        .texOffs(60, 50).addBox(-0.6F * s, -6.8F * s, -0.8F * s, 1.2F * s, 4.0F * s, 1.6F * s, new CubeDeformation(-0.18F))
                        // Нижнее острое сужающееся остриё кристалла
                        .texOffs(60, 50).addBox(-0.55F * s, 2.8F * s, -0.75F * s, 1.1F * s, 3.2F * s, 1.5F * s, new CubeDeformation(-0.18F)),
                PartPose.offsetAndRotation(x, y, z, rx, ry, rz));
    }

    public void animateFor(LivingEntity entity, EquipmentSlot slot) {
        float t = (System.currentTimeMillis() % 120000L) / 1000.0f;
        float walkSpd = Mth.clamp(entity.walkAnimation.speed(), 0.0f, 1.5f);
        float horizSpd = (float) Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float move = Mth.clamp(Math.max(walkSpd * 0.75f, horizSpd * 3.4f), 0.0f, 1.4f);
        boolean air = !entity.onGround();
        float fallLift = air ? Mth.clamp((float) (-entity.getDeltaMovement().y) * 0.85f + 0.25f, 0.0f, 0.65f) : 0.0f;

        if (slot == EquipmentSlot.HEAD) {
            this.floatGem.y = -11.6f + Mth.sin(t * 3.2f + entity.getId()) * 0.45f;
            this.floatGem.yRot = t * 1.8f;
            float earSw = Mth.sin(t * 3.8f + entity.getId()) * (0.08f + move * 0.16f);
            this.earL.zRot = -0.06f + earSw;
            this.earR.zRot = 0.06f + earSw;
            this.earL.xRot = move * 0.22f;
            this.earR.xRot = move * 0.22f;
        } else if (slot == EquipmentSlot.CHEST) {
            // Плавное независимое парение и раскрытие веера 6 3D-ледышек за спиной!
            float fanExtra = (air ? 0.22f : 0.0f) + move * 0.14f;
            float id = entity.getId();
            this.shardL1.y = -1.6f + Mth.sin(t * 2.6f + id) * 0.65f;
            this.shardL2.y =  2.2f + Mth.sin(t * 2.6f + 1.1f + id) * 0.65f;
            this.shardL3.y =  6.2f + Mth.sin(t * 2.6f + 2.2f + id) * 0.65f;
            this.shardR1.y = -1.6f + Mth.sin(t * 2.6f + 0.5f + id) * 0.65f;
            this.shardR2.y =  2.2f + Mth.sin(t * 2.6f + 1.6f + id) * 0.65f;
            this.shardR3.y =  6.2f + Mth.sin(t * 2.6f + 2.7f + id) * 0.65f;

            this.shardL1.zRot =  0.34f + fanExtra;
            this.shardL2.zRot =  0.66f + fanExtra * 1.15f;
            this.shardL3.zRot =  1.02f + fanExtra * 1.25f;
            this.shardR1.zRot = -0.34f - fanExtra;
            this.shardR2.zRot = -0.66f - fanExtra * 1.15f;
            this.shardR3.zRot = -1.02f - fanExtra * 1.25f;

            // Живая физика плаща, пол и книги на поясе
            float windA = Mth.sin(t * 2.5f + id) * (0.045f + move * 0.06f);
            float windB = Mth.sin(t * 3.5f - 1.0f + id) * (0.06f + move * 0.08f);
            this.capeUpper.xRot = Mth.clamp(0.14f + move * 0.50f + fallLift * 0.52f + windA, 0.08f, 1.24f);
            this.capeLower.xRot = Mth.clamp(0.08f + move * 0.28f + windB, -0.16f, 0.70f);

            float stride = Mth.sin(entity.walkAnimation.position() * 0.6662f) * walkSpd * 0.28f;
            this.skirtLeft.xRot = 0.06f + move * 0.14f + Math.max(0.0f, stride);
            this.skirtRight.xRot = 0.06f + move * 0.14f + Math.max(0.0f, -stride);
            this.hipTome.zRot = -0.10f + Mth.sin(t * 3.8f + id) * (0.06f + move * 0.16f);
        }
    }
}
