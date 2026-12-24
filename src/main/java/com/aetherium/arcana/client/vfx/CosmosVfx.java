package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientCosmosStatusManager;
import com.aetherium.arcana.client.ModShaders;
import com.aetherium.arcana.network.VfxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Автономный клиентский рендерер всех эффектов и статусов «Первозданного Космоса» (v0.50.0).
 * Использует CopyOnWriteArrayList для полной защиты от гонок между сетью и рендером.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class CosmosVfx {

    private interface CosmosEffect {
        boolean tick();
        void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec);
    }

    private static final List<CosmosEffect> EFFECTS = new CopyOnWriteArrayList<>();
    private static final Random RNG = new Random();
    private static long tickCounter = 0;

    public static boolean handlePacket(VfxPayload p) {
        int t = p.vfxType();
        if (t < VfxPayload.TYPE_CAST_SIGIL_COSMOS || t > VfxPayload.TYPE_GARGANTUA_BIG_BANG) {
            return false;
        }
        Vec3 pos = new Vec3(p.x(), p.y(), p.z());
        Vec3 d = new Vec3(p.dx(), p.dy(), p.dz());
        switch (t) {
            case VfxPayload.TYPE_CAST_SIGIL_COSMOS -> EFFECTS.add(new CosmosSigilEffect(pos, d, p.scale()));
            case VfxPayload.TYPE_ALTAR_RITUAL_COSMOS -> EFFECTS.add(new CosmosRitualEffect(pos, 46, p.scale()));
            case VfxPayload.TYPE_COSMOS_AWAKENING_RITUAL -> EFFECTS.add(new CosmosRitualEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_COSMOS_BURST -> EFFECTS.add(new CosmosBurstEffect(pos, (int) p.dx(), p.scale()));
            case VfxPayload.TYPE_WHITE_DWARF_PROJ -> EFFECTS.add(new StellarProjEffect(pos, d, 3, 0.55f));
            case VfxPayload.TYPE_MICRO_SINGULARITY -> EFFECTS.add(new MicroSingularityEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_MICRO_SINGULARITY_END -> {
                int id = (int) p.dx();
                EFFECTS.removeIf(e -> e instanceof MicroSingularityEffect ms && ms.vfxId == id);
                EFFECTS.add(new CosmosBurstEffect(pos, 1, 2.2f));
            }
            case VfxPayload.TYPE_VACUUM_WINGS -> EFFECTS.add(new VacuumWingsEffect((int) p.dx(), (int) p.dy(), pos, (int) p.dz(), p.scale()));
            case VfxPayload.TYPE_VACUUM_SLAM -> {
                int id = (int) p.dx();
                EFFECTS.removeIf(e -> e instanceof VacuumWingsEffect vw && vw.vfxId == id);
                EFFECTS.add(new CosmosBurstEffect(pos, 4, p.scale() * 0.42f));
            }
            case VfxPayload.TYPE_FEROCIOUS_TIGER -> EFFECTS.add(new FerociousTigerEffect((int) p.dy(), pos, new Vec3(p.dx(), 0.0, p.dz()), p.scale()));
            case VfxPayload.TYPE_FEROCIOUS_TIGER_INVERT -> {
                int id = (int) p.dx();
                for (CosmosEffect e : EFFECTS) {
                    if (e instanceof FerociousTigerEffect ft && ft.vfxId == id) ft.inverted = true;
                }
                EFFECTS.add(new CosmosBurstEffect(pos, 4, 3.2f));
            }
            case VfxPayload.TYPE_THREE_STARS_ORBIT -> EFFECTS.add(new ThreeStarsOrbitEffect((int) p.dx(), (int) p.dy(), pos, (int) p.dz()));
            case VfxPayload.TYPE_THREE_STARS_LAUNCH -> {
                int id = (int) p.dx();
                int kind = (int) p.dy();
                for (CosmosEffect e : EFFECTS) {
                    if (e instanceof ThreeStarsOrbitEffect ts && ts.vfxId == id) ts.markLaunched(kind);
                }
            }
            case VfxPayload.TYPE_STELLAR_PROJ -> {
                int kind = (int) p.scale();
                float rad = kind == 0 ? 2.15f : (kind == 1 ? 1.75f : (kind == 2 ? 1.15f : 0.95f));
                EFFECTS.add(new StellarProjEffect(pos, d, kind, rad));
            }
            case VfxPayload.TYPE_NEUTRON_BEACON -> EFFECTS.add(new NeutronBeaconEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_METEOR_RIFT_PORTAL -> EFFECTS.add(new MeteorRiftPortalEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_METEOR_PLANETOID -> EFFECTS.add(new MeteorPlanetoidEffect((int) p.scale(), pos, d));
            case VfxPayload.TYPE_METEOR_RIFT_SPLIT -> {
                int id = (int) p.dx();
                EFFECTS.removeIf(e -> e instanceof MeteorPlanetoidEffect mp && mp.vfxId == id);
                EFFECTS.add(new CosmosBurstEffect(pos, 1, 3.6f));
            }
            case VfxPayload.TYPE_VACUUM_DOME -> EFFECTS.add(new VacuumDomeEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_VACUUM_DOME_COLLAPSE -> {
                int id = (int) p.dx();
                EFFECTS.removeIf(e -> e instanceof VacuumDomeEffect vd && vd.vfxId == id);
                EFFECTS.add(new CosmosBurstEffect(pos, 6, p.scale()));
            }
            case VfxPayload.TYPE_GALAXY_IMPACT_CHARGE -> EFFECTS.add(new GalaxyImpactChargeEffect((int) p.dx(), (int) p.dy(), pos, (int) p.dz()));
            case VfxPayload.TYPE_GALAXY_IMPACT_STRIKE -> {
                EFFECTS.removeIf(e -> e instanceof GalaxyImpactChargeEffect);
                EFFECTS.add(new GalaxyImpactStrikeEffect(pos, d, p.scale()));
            }
            case VfxPayload.TYPE_GARGANTUA_ULT -> EFFECTS.add(new GargantuaUltEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_GARGANTUA_UPDATE -> {
                // Stationary in v0.50.1 — no rubber-banding movement
            }
            case VfxPayload.TYPE_GARGANTUA_BIG_BANG -> {
                int id = (int) p.dx();
                EFFECTS.removeIf(e -> e instanceof GargantuaUltEffect gu && gu.vfxId == id);
                EFFECTS.add(new GargantuaBigBangEffect(pos, p.scale()));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            return;
        }
        if (mc.isPaused()) return;
        tickCounter++;

        for (CosmosEffect eff : EFFECTS) {
            if (!eff.tick()) {
                EFFECTS.remove(eff);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ModShaders.COSMOS_SKY == null || ModShaders.SINGULARITY_LENS == null
                || ModShaders.GALAXY_IMPACT == null || ModShaders.STELLAR_SURFACE == null) return;
        if (EFFECTS.isEmpty() && ClientCosmosStatusManager.getAll().isEmpty()) return;

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float timeSec = (tickCounter + pt) / 20.0f;
        Camera cam = event.getCamera();
        Vec3 camPos = cam.getPosition();
        Quaternionf camRot = new Quaternionf(cam.rotation());

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-camPos.x, -camPos.y, -camPos.z);

        renderStatuses(ps, camRot, pt, timeSec);
        for (CosmosEffect eff : EFFECTS) {
            eff.render(ps, camPos, camRot, pt, timeSec);
        }

        ps.popPose();
    }

    private static void renderStatuses(PoseStack ps, Quaternionf camRot, float pt, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (ClientCosmosStatusManager.CosmosClientEntry ce : ClientCosmosStatusManager.getAll()) {
            Entity ent = mc.level.getEntity(ce.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(pt);
            float w = Math.max(0.65f, living.getBbWidth());
            float h = Math.max(1.2f, living.getBbHeight());
            float fade = Math.min(1.0f, ce.riftTicks / 10.0f);
            int stacks = Math.min(3, ce.riftStacks);

            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, base.add(0.0, 0.10, 0.0), new Vec3(0.0, 1.0, 0.0),
                        w * (1.1f + stacks * 0.16f), timeSec * (1.4f + stacks * 0.6f),
                        0.76f, 0.34f, 1.0f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }
            for (int i = 0; i < stacks; i++) {
                double ang = timeSec * 2.8 + i * (Math.PI * 2.0 / stacks) + ce.entityId;
                Vec3 sp = base.add(Math.cos(ang) * (w + 0.35), h * 0.58 + Math.sin(timeSec * 3.4 + i) * 0.18, Math.sin(ang) * (w + 0.35));
                VfxMeshBuilder.beginTranslucent(ModShaders.SINGULARITY_LENS);
                VfxMeshBuilder.drawCameraBillboard(ps, sp, camRot, 0.38f * fade, 0.92f, 0.72f, 1.0f, 0.92f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // SIGIL, RITUAL, BURST
    // -------------------------------------------------------------------------
    private static class CosmosSigilEffect implements CosmosEffect {
        final Vec3 origin, normal;
        final float scale;
        int age = 0;

        CosmosSigilEffect(Vec3 origin, Vec3 normal, float scale) {
            this.origin = origin;
            this.normal = normal.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
            this.scale = scale;
        }

        @Override public boolean tick() { return ++age < 18; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 18.0f;
            float a = Math.min(1.0f, (float) Math.sin(t * Math.PI) * 1.15f);
            float r = (0.45f + 1.05f * (1.0f - (1.0f - t) * (1.0f - t))) * scale;
            CosmosMeshBuilder.drawCosmosPortalDisc3D(ps, origin, normal, r * 0.78f, 20, 0.85f, 0.65f, 1.0f, a * 0.75f);
            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, origin.add(normal.scale(0.04)), normal, r, timeSec * 2.8f, 0.78f, 0.36f, 1.0f, a);
                VfxMeshBuilder.drawMagicRing(ps, origin.add(normal.scale(0.08)), normal, r * 0.65f, -timeSec * 4.5f, 1.0f, 0.88f, 0.50f, a * 0.9f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class CosmosRitualEffect implements CosmosEffect {
        final Vec3 center;
        final int maxAge;
        final float scale;
        int age = 0;

        CosmosRitualEffect(Vec3 center, int maxAge, float scale) {
            this.center = center;
            this.maxAge = Math.max(36, maxAge);
            this.scale = scale;
            for (int i = 0; i < 48; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0, spd = 0.10 + RNG.nextDouble() * 0.22;
                boolean gold = i % 3 == 0;
                VfxEngine.spawnEmber(center.add(Math.cos(ang) * 0.6, 0.0, Math.sin(ang) * 0.6),
                        new Vec3(Math.cos(ang) * spd, 0.16 + RNG.nextDouble() * 0.24, Math.sin(ang) * spd),
                        0.15f, 28 + RNG.nextInt(14),
                        gold ? 1.0f : 0.76f, gold ? 0.90f : 0.34f, gold ? 0.52f : 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / maxAge;
            float a = (float) Math.sin(t * Math.PI);
            Vec3 sky = center.add(0.0, 5.2, 0.0);
            CosmosMeshBuilder.drawSpiralGalaxy4Arms3D(ps, sky, new Vec3(0.0, 1.0, 0.0), camPos, 4.8f * scale * (0.4f + 0.6f * a), 4, timeSec * 1.4f, timeSec, a);
            CosmosMeshBuilder.drawBlackHoleGargantua3D(ps, sky, camRot, 0.95f * scale * a, 2.8f * scale * a, false, timeSec, a);
            CosmosMeshBuilder.drawGravityTorusRing3D(ps, ModShaders.COSMOS_SKY, center.add(0.0, 0.2, 0.0), new Vec3(0.0, 1.0, 0.0),
                    (1.4f + 2.4f * t) * scale, 0.18f, 28, 6, timeSec * 2.0f, 0.92f, 0.72f, 1.0f, a);
        }
    }

    /**
     * Уникальные разнотипные взрывы для разных способностей (без однотипного розового пузыря!):
     * 0 = Осколок Белого Карлика (резкая двойная ударная волна + вспышка звезды)
     * 1 = Микро-сингулярность / осколок метеора / комета (схлопывание линзы + 2 наклонных диска)
     * 2 = Сверхновая Красного Гиганта (огненно-золотой экваториальный диск + плазменный столб + ядро)
     * 3 = Голубой Сверхгигант (цианово-белые кольца + вертикальный джет-вспышка)
     * 4 = Тяжёлый гравитационный удар (Крылья Вакуума / инверсия Тигра — ударный диск + 10 3D-обломков)
     * 5 = Катаклизм Метеорного Разлома (раскалённо-космический столб + волна + 14 3D-глыб)
     * 6 = Декомпрессия Купола Вакуума (резкая имплозия внутрь -> вспышка сингулярности -> обратная волна)
     */
    private static class CosmosBurstEffect implements CosmosEffect {
        final Vec3 center;
        final int mode;
        final float scale;
        final int maxAge;
        int age = 0;

        CosmosBurstEffect(Vec3 center, int mode, float scale) {
            this.center = center;
            this.mode = mode;
            this.scale = scale;
            this.maxAge = switch (mode) {
                case 5 -> 38;
                case 6 -> 30;
                case 2, 4 -> 28;
                default -> 18;
            };
            int cnt = mode == 5 ? 95 : (mode == 6 ? 75 : Math.min(72, (int) (20 * scale)));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                double phi = (mode == 4 || mode == 5)
                        ? RNG.nextDouble() * Math.PI * 0.42
                        : (RNG.nextDouble() - 0.3) * Math.PI;
                if (mode == 6) {
                    // Имплозия: искры сначала летят ВНУТРЬ к центру!
                    double dist = scale * (0.45 + RNG.nextDouble() * 0.55);
                    Vec3 p = center.add(Math.cos(th) * dist, 1.0 + RNG.nextDouble() * (scale * 0.55), Math.sin(th) * dist);
                    Vec3 vel = center.add(0.0, 2.8, 0.0).subtract(p).normalize().scale(0.65 + RNG.nextDouble() * 0.55);
                    boolean gold = i % 3 == 0;
                    VfxEngine.spawnEmber(p, vel, 0.22f, 18 + RNG.nextInt(10),
                            gold ? 1.0f : 0.62f, gold ? 0.90f : 0.34f, gold ? 0.54f : 1.0f);
                } else {
                    double spd = (0.20 + RNG.nextDouble() * 0.46) * (mode == 5 ? 2.2 : Math.min(2.2, scale));
                    boolean gold = i % 3 == 0;
                    float er = (mode == 2 || (mode == 5 && !gold)) ? 1.0f : (mode == 3 ? 0.32f : (gold ? 1.0f : 0.72f));
                    float eg = (mode == 2 || (mode == 5 && !gold)) ? (gold ? 0.78f : 0.36f) : (mode == 3 ? 0.86f : (gold ? 0.88f : 0.30f));
                    float eb = (mode == 2) ? 0.14f : (mode == 5 && !gold ? 0.22f : (mode == 3 ? 1.0f : (gold ? 0.50f : 1.0f)));
                    VfxEngine.spawnEmber(center.add(0.0, 0.4, 0.0),
                            new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.14, Math.sin(th) * Math.cos(phi) * spd),
                            mode == 5 ? 0.28f : 0.17f, 18 + RNG.nextInt(14), er, eg, eb);
                }
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float t = Math.min(1.0f, cur / maxAge);
            float ease = 1.0f - (float) Math.pow(1.0f - t, 3.0);
            float a = Math.max(0.0f, 1.0f - t * t);
            Vec3 up = new Vec3(0.0, 1.0, 0.0);

            if (mode == 6) {
                // Декомпрессия купола: сначала схлопывание внутрь (0..0.38), затем резкий выброс волны (0.38..1.0)!
                Vec3 mid = center.add(0.0, 2.8, 0.0);
                if (t < 0.38f) {
                    float p = t / 0.38f;
                    float inEase = p * p;
                    float r = scale * (1.0f - 0.94f * inEase);
                    CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.COSMOS_SKY, center, r, 0.92f, 0.5f, 1.0f, 18, 36, false, 0.85f, 0.78f, 1.0f, 0.88f);
                    if (ModShaders.GRAVITY_WARP != null) {
                        VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                        VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.2, 0.0), up, r * 0.72f, r * 1.05f, -timeSec * 6.0f, 48, 0.62f, 0.30f, 1.0f, 0.95f);
                        VfxMeshBuilder.endAdditive();
                    }
                    if (ModShaders.SINGULARITY_LENS != null) {
                        VfxMeshBuilder.beginTranslucent(ModShaders.SINGULARITY_LENS);
                        VfxMeshBuilder.drawCameraBillboard(ps, mid, camRot, 1.2f + inEase * 4.5f, 1.0f, 0.92f, 1.0f, 0.98f);
                        VfxMeshBuilder.endAdditive();
                    }
                } else {
                    float p = (t - 0.38f) / 0.62f;
                    float outEase = 1.0f - (float) Math.pow(1.0f - p, 3.0);
                    float outA = Math.max(0.0f, 1.0f - p * p);
                    float r = 1.5f + scale * 1.15f * outEase;
                    if (ModShaders.GRAVITY_WARP != null) {
                        VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                        VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.22, 0.0), up, r * 0.68f, r, timeSec * 4.5f, 52, 0.74f, 0.38f, 1.0f, outA * 0.92f);
                        VfxMeshBuilder.drawAccretionDisk(ps, mid, new Vec3(0.28, 0.92, -0.22), r * 0.52f, r * 0.82f, -timeSec * 5.2f, 44, 1.0f, 0.88f, 0.56f, outA * 0.85f);
                        VfxMeshBuilder.endAdditive();
                    }
                    if (ModShaders.STAR_LIGHT != null) {
                        VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                        VfxMeshBuilder.drawStar3D(ps, mid, (4.2f + 5.0f * outEase) * outA, timeSec * 4.0f, 0.96f, 0.90f, 1.0f, outA);
                        VfxMeshBuilder.endAdditive();
                    }
                    if (ModShaders.MAGIC_RING != null) {
                        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                        VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.25, 0.0), up, r * 1.05f, p * 4.0f, 0.78f, 0.42f, 1.0f, outA);
                        VfxMeshBuilder.endAdditive();
                    }
                }
                return;
            }

            if (mode == 5) {
                // Катаклизм Метеорного Разлома: огненно-космическая волна, столб магмы и 14 летящих 3D-глыб!
                float r = 2.0f + (scale - 2.0f) * ease;
                if (ModShaders.GRAVITY_WARP != null) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                    VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.22, 0.0), up, r * 0.58f, r * 1.08f, timeSec * 2.6f, 56, 1.0f, 0.50f, 0.16f, a * 0.95f);
                    VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.35, 0.0), up, r * 0.74f, r * 1.18f, -timeSec * 3.2f, 56, 0.78f, 0.24f, 0.96f, a * 0.82f);
                    VfxMeshBuilder.endAdditive();
                }
                // Низкий гладкий купол ударной волны (с обновлённым шейдером без розовой сетки!)
                CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.GALAXY_IMPACT, center, r * 0.86f, 0.52f, 0.5f, 1.0f, 18, 36, false, 1.0f, 0.58f, 0.26f, a * 0.78f);
                // Восходящий столб раскалённого пламени и космоса
                float colH = 26.0f * (0.35f + 0.65f * ease);
                CosmosMeshBuilder.drawTaperedJet3D(ps, center, center.add(0.0, colH, 0.0), 4.4f * (1.0f - t * 0.45f), 1.4f, 14, 0.84f, 0.24f, 0.92f, a * 0.76f, false);
                CosmosMeshBuilder.drawTaperedJet3D(ps, center, center.add(0.0, colH * 0.92f, 0.0), 2.2f * (1.0f - t * 0.45f), 0.5f, 12, 1.0f, 0.74f, 0.28f, a * 0.95f, true);
                if (ModShaders.MAGIC_RING != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.20, 0.0), up, r * 1.04f, t * 2.8f, 1.0f, 0.62f, 0.22f, a * 0.92f);
                    VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.42, 0.0), up, r * 0.68f, -t * 4.2f, 0.86f, 0.36f, 1.0f, a * 0.80f);
                    VfxMeshBuilder.endAdditive();
                }
                // 14 разлетающихся по параболе твёрдых 3D-обломков планетоида
                if (ModShaders.METEOR_CRUST != null && t < 0.88f) {
                    float dt = t / 0.88f;
                    float szScale = 1.0f - dt * 0.72f;
                    for (int i = 0; i < 14; i++) {
                        double ang = i * 2.39996 + 0.4;
                        double dist = (2.2 + (i % 4) * 1.4) + ease * (scale * 0.78);
                        double peakH = 4.5 + (i % 5) * 2.1;
                        double y = Math.sin(dt * Math.PI) * peakH + 0.4;
                        float sz = (0.72f + (i % 3) * 0.28f) * szScale;
                        if (sz > 0.14f) {
                            CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST,
                                    center.add(Math.cos(ang) * dist, y, Math.sin(ang) * dist),
                                    sz, timeSec * 5.0f + i, timeSec * 3.6f + i * 1.3f, i * 1.7f, 1.25f, 7, 10, 1.0f, 1.0f, 1.0f);
                        }
                    }
                }
                return;
            }

            if (mode == 4) {
                // Тяжёлый гравитационный удар (Крылья Вакуума / инверсия Тигра)
                float r = (0.9f + 2.4f * ease) * scale;
                if (ModShaders.GRAVITY_WARP != null) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                    VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.18, 0.0), up, r * 0.62f, r * 1.06f, timeSec * 3.4f, 44, 0.76f, 0.34f, 1.0f, a * 0.94f);
                    VfxMeshBuilder.endAdditive();
                }
                CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.GALAXY_IMPACT, center, r * 0.78f, 0.40f, 0.5f, 1.0f, 14, 28, false, 0.76f, 0.38f, 1.0f, a * 0.68f);
                if (ModShaders.MAGIC_RING != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.16, 0.0), up, r * 1.08f, t * 3.4f, 0.82f, 0.40f, 1.0f, a);
                    VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.32, 0.0), new Vec3(0.22, 0.95, -0.2), r * 0.72f, -t * 4.8f, 1.0f, 0.88f, 0.56f, a * 0.75f);
                    VfxMeshBuilder.endAdditive();
                }
                if (ModShaders.METEOR_CRUST != null && t < 0.82f) {
                    float dt = t / 0.82f;
                    for (int i = 0; i < 10; i++) {
                        double ang = i * (Math.PI * 2.0 / 10.0) + 0.25;
                        double dist = 1.0 + ease * r * 0.82;
                        double y = Math.sin(dt * Math.PI) * (2.6 + (i % 3) * 1.1) + 0.3;
                        float sz = (0.42f + (i % 2) * 0.18f) * (1.0f - dt * 0.7f);
                        if (sz > 0.12f) {
                            CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST,
                                    center.add(Math.cos(ang) * dist, y, Math.sin(ang) * dist),
                                    sz, timeSec * 4.8f + i, timeSec * 3.2f, i * 2.1f, 1.3f, 6, 8, 0.8f, 0.6f, 1.0f);
                        }
                    }
                }
                return;
            }

            if (mode == 2) {
                // Сверхновая Красного Гиганта: огненный экваториальный диск + вертикальный выброс + гладкая сфера
                float r = (0.8f + 2.5f * ease) * scale;
                if (ModShaders.GRAVITY_WARP != null) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                    VfxMeshBuilder.drawAccretionDisk(ps, center, up, r * 0.52f, r * 1.15f, timeSec * 3.8f, 44, 1.0f, 0.42f, 0.10f, a * 0.94f);
                    VfxMeshBuilder.drawAccretionDisk(ps, center, new Vec3(0.32, 0.90, 0.28), r * 0.38f, r * 0.85f, -timeSec * 4.8f, 36, 1.0f, 0.84f, 0.36f, a * 0.86f);
                    VfxMeshBuilder.endAdditive();
                }
                CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.GALAXY_IMPACT, center, r * 0.68f, 0.88f, 0.0f, 1.0f, 14, 24, false, 1.0f, 0.38f, 0.10f, a * 0.72f);
                CosmosMeshBuilder.drawTaperedJet3D(ps, center, center.add(0.0, r * 1.45f, 0.0), 1.6f * a, 0.25f, 10, 1.0f, 0.68f, 0.22f, a * 0.9f, true);
                if (ModShaders.STAR_LIGHT != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    VfxMeshBuilder.drawStar3D(ps, center, r * 0.95f * a, timeSec * 3.5f, 1.0f, 0.82f, 0.38f, a);
                    VfxMeshBuilder.endAdditive();
                }
                return;
            }

            if (mode == 3) {
                // Вспышка Голубого Сверхгиганта: циановые кольца + высокий звёздный луч
                float r = (0.6f + 2.4f * ease) * scale;
                if (ModShaders.GRAVITY_WARP != null) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                    VfxMeshBuilder.drawAccretionDisk(ps, center, up, r * 0.60f, r * 1.10f, -timeSec * 5.0f, 36, 0.26f, 0.84f, 1.0f, a * 0.92f);
                    VfxMeshBuilder.endAdditive();
                }
                CosmosMeshBuilder.drawTaperedJet3D(ps, center.add(0.0, -0.5, 0.0), center.add(0.0, r * 2.1f, 0.0), 1.15f * a, 0.15f, 10, 0.38f, 0.92f, 1.0f, a * 0.95f, true);
                if (ModShaders.STAR_LIGHT != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    VfxMeshBuilder.drawStar3D(ps, center, r * 1.05f * a, timeSec * 5.0f, 0.56f, 0.96f, 1.0f, a);
                    VfxMeshBuilder.endAdditive();
                }
                return;
            }

            if (mode == 1) {
                // Микро-сингулярность / осколок метеора / комета: щелчок линзы + 2 наклонных ударных диска (без пузыря!)
                float r = (0.5f + 2.2f * ease) * scale;
                if (ModShaders.SINGULARITY_LENS != null && t < 0.65f) {
                    float la = 1.0f - t / 0.65f;
                    VfxMeshBuilder.beginTranslucent(ModShaders.SINGULARITY_LENS);
                    VfxMeshBuilder.drawCameraBillboard(ps, center, camRot, scale * (1.25f - 0.55f * (t / 0.65f)), 1.0f, 0.88f, 1.0f, la);
                    VfxMeshBuilder.endAdditive();
                }
                if (ModShaders.GRAVITY_WARP != null) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                    VfxMeshBuilder.drawAccretionDisk(ps, center, new Vec3(0.35, 0.88, -0.32), r * 0.56f, r, timeSec * 5.5f, 32, 0.82f, 0.34f, 1.0f, a * 0.90f);
                    VfxMeshBuilder.drawAccretionDisk(ps, center, new Vec3(-0.35, 0.88, 0.32), r * 0.44f, r * 0.78f, -timeSec * 6.5f, 32, 1.0f, 0.86f, 0.52f, a * 0.82f);
                    VfxMeshBuilder.endAdditive();
                }
                if (ModShaders.STAR_LIGHT != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    VfxMeshBuilder.drawStar3D(ps, center, r * 0.85f * a, timeSec * 6.0f, 1.0f, 0.90f, 0.62f, a);
                    VfxMeshBuilder.endAdditive();
                }
                return;
            }

            // mode == 0: быстрое попадание Осколка Белого Карлика (чистая вспышка + двойное кольцо)
            float r = (0.4f + 2.1f * ease) * scale;
            if (ModShaders.STAR_LIGHT != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawStar3D(ps, center, r * 1.1f * a, timeSec * 6.5f, 0.82f, 0.96f, 1.0f, a);
                VfxMeshBuilder.endAdditive();
            }
            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, center, up, r, t * 4.5f, 0.76f, 0.42f, 1.0f, a);
                VfxMeshBuilder.drawMagicRing(ps, center, new Vec3(0.4, 0.85, 0.3), r * 0.72f, -t * 6.0f, 0.65f, 0.95f, 1.0f, a * 0.85f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 1 & 4. ЗВЁЗДНЫЙ СНАРЯД + МИКРО-СИНГУЛЯРНОСТЬ + НЕЙТРОННЫЙ МАЯК
    // -------------------------------------------------------------------------
    private static class StellarProjEffect implements CosmosEffect {
        Vec3 pos, prevPos;
        final Vec3 vel;
        final int kind;
        final float radius;
        int age = 0;

        StellarProjEffect(Vec3 start, Vec3 vel, int kind, float radius) {
            this.pos = start;
            this.prevPos = start;
            this.vel = vel;
            this.kind = kind;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            if (age % 2 == 0) {
                VfxEngine.spawnEmber(pos, vel.scale(-0.08), 0.14f, 12,
                        kind == 0 ? 1.0f : (kind == 1 ? 0.35f : 0.88f),
                        kind == 0 ? 0.40f : (kind == 1 ? 0.85f : 0.72f),
                        kind == 0 ? 0.15f : 1.0f);
            }
            return age < 24;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, pt);
            float a = Math.max(0.0f, 1.0f - (age + pt) / 24.0f);
            CosmosMeshBuilder.drawStarWithCorona3D(ps, cur, radius, kind, timeSec, Math.min(1.0f, a * 1.6f));
        }
    }

    private static class MicroSingularityEffect implements CosmosEffect {
        final int vfxId, maxAge;
        final Vec3 center;
        final float pullR;
        int age = 0;

        MicroSingularityEffect(int vfxId, Vec3 center, int maxAge, float pullR) {
            this.vfxId = vfxId;
            this.center = center;
            this.maxAge = maxAge;
            this.pullR = pullR;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                Vec3 p = center.add(Math.cos(th) * pullR * 0.75, (RNG.nextDouble() - 0.5) * 1.6, Math.sin(th) * pullR * 0.75);
                Vec3 toC = center.subtract(p).normalize().scale(0.24);
                VfxEngine.spawnEmber(p, toC, 0.11f, 14, 0.80f, 0.38f, 1.0f);
            }
            return age < maxAge + 2;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float env = Math.min(1.0f, (age + pt) / 6.0f);
            CosmosMeshBuilder.drawBlackHoleGargantua3D(ps, center, camRot, 0.72f * env, 2.15f * env, false, timeSec * 1.8f, 0.96f * env);
        }
    }

    private static class ThreeStarsOrbitEffect implements CosmosEffect {
        final int vfxId, casterId, maxAge;
        final boolean[] launched = new boolean[3];
        Vec3 lastPos;
        int age = 0;

        ThreeStarsOrbitEffect(int vfxId, int casterId, Vec3 start, int maxAge) {
            this.vfxId = vfxId;
            this.casterId = casterId;
            this.lastPos = start;
            this.maxAge = maxAge;
        }

        void markLaunched(int kind) {
            if (kind >= 0 && kind < 3) launched[kind] = true;
        }

        @Override
        public boolean tick() {
            age++;
            if (launched[0] && launched[1] && launched[2]) return false;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null) lastPos = ent.getPosition(pt);
            }
            float env = Math.min(1.0f, (age + pt) / 8.0f);
            double t = (age + pt) / 20.0;
            for (int i = 0; i < 3; i++) {
                if (launched[i]) continue;
                double ang = t * 1.4 + i * (Math.PI * 2.0 / 3.0);
                Vec3 sp = lastPos.add(Math.cos(ang) * 3.4, 3.8 + Math.sin(t * 2.8 + i) * 0.28, Math.sin(ang) * 3.4);
                float rad = i == 0 ? 1.25f : (i == 1 ? 1.05f : 0.78f);
                CosmosMeshBuilder.drawStarWithCorona3D(ps, sp, rad * env, i, timeSec, env);
            }
        }
    }

    private static class NeutronBeaconEffect implements CosmosEffect {
        final Vec3 center;
        final int maxAge;
        final float jetLen;
        int age = 0;

        NeutronBeaconEffect(Vec3 center, int maxAge, float jetLen) {
            this.center = center;
            this.maxAge = maxAge;
            this.jetLen = jetLen;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float env = Math.min(1.0f, Math.min(cur / 6.0f, (maxAge - cur) / 8.0f));
            CosmosMeshBuilder.drawStarWithCorona3D(ps, center, 1.35f * env, 2, timeSec * 3.2f, env);
            double ang = (cur / 20.0) * 3.8;
            Vec3 jet = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
            Vec3 side = new Vec3(-jet.z, 0.0, jet.x);
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            Vec3 pA = center.add(jet.scale(jetLen * env));
            Vec3 pB = center.subtract(jet.scale(jetLen * env));

            // Два круглых 3D сужающихся релятивистских джета (без плоских прямоугольных досок!)
            CosmosMeshBuilder.drawTaperedJet3D(ps, center, pA, 0.78f * env, 0.12f * env, 12, 0.64f, 0.32f, 1.0f, 0.82f * env, false);
            CosmosMeshBuilder.drawTaperedJet3D(ps, center, pA, 0.34f * env, 0.04f * env, 10, 0.56f, 0.96f, 1.0f, env, true);
            CosmosMeshBuilder.drawTaperedJet3D(ps, center, pB, 0.78f * env, 0.12f * env, 12, 0.64f, 0.32f, 1.0f, 0.82f * env, false);
            CosmosMeshBuilder.drawTaperedJet3D(ps, center, pB, 0.34f * env, 0.04f * env, 10, 0.56f, 0.96f, 1.0f, env, true);

            // Спиральная энергетическая лента, обвивающая оба джета
            if (ModShaders.STAR_LIGHT != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                for (int sgn : new int[]{-1, 1}) {
                    List<Vec3> helix = new ArrayList<>(20);
                    for (int s = 0; s <= 18; s++) {
                        float f = s / 18.0f;
                        double ha = f * Math.PI * 6.0 - timeSec * 14.0;
                        double hr = (0.72 * (1.0 - f) + 0.18) * env;
                        helix.add(center.add(jet.scale(sgn * f * jetLen * env))
                                .add(side.scale(Math.cos(ha) * hr)).add(up.scale(Math.sin(ha) * hr)));
                    }
                    VfxMeshBuilder.drawRibbon(ps, helix, camPos, 0.18f * env, 0.72f, 0.94f, 1.0f, 0.78f * env);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 2. КРЫЛЬЯ ВАКУУМА
    // -------------------------------------------------------------------------
    private static class VacuumWingsEffect implements CosmosEffect {
        final int vfxId, casterId, maxAge;
        final float halfSpan;
        Vec3 lastPos;
        int age = 0;

        VacuumWingsEffect(int vfxId, int casterId, Vec3 start, int maxAge, float halfSpan) {
            this.vfxId = vfxId;
            this.casterId = casterId;
            this.lastPos = start;
            this.maxAge = maxAge;
            this.halfSpan = halfSpan;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 fwd = new Vec3(0.0, 0.0, 1.0);
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null) {
                    if (ent == mc.player && mc.options.getCameraType().isFirstPerson()) return;
                    lastPos = ent.getPosition(pt);
                    Vec3 lk = ent.getViewVector(pt);
                    Vec3 f = new Vec3(lk.x, 0.0, lk.z);
                    if (f.lengthSqr() > 1e-4) fwd = f.normalize();
                }
            }
            float cur = age + pt;
            float env = Math.min(1.0f, Math.min(cur / 5.0f, (maxAge - cur) / 8.0f));
            CosmosMeshBuilder.drawCosmosWings3D(ps, lastPos.add(0.0, 1.35, 0.0), fwd, halfSpan * env, timeSec * 5.2f, env);
        }
    }

    // -------------------------------------------------------------------------
    // 3. ЯРОСТНЫЙ ТИГР (7 сжимающихся 3D-колец + чёрные молнии + камни)
    // -------------------------------------------------------------------------
    private static class FerociousTigerEffect implements CosmosEffect {
        final int vfxId;
        final Vec3 origin, dir;
        final float length;
        boolean inverted = false;
        int age = 0;

        FerociousTigerEffect(int vfxId, Vec3 origin, Vec3 dir, float length) {
            this.vfxId = vfxId;
            this.origin = origin;
            Vec3 f = new Vec3(dir.x, 0.0, dir.z);
            this.dir = f.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
            this.length = length;
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float prog = Math.min(1.0f, cur / 20.0f);
            float a = cur <= 18.0f ? Math.min(1.0f, cur / 3.0f) : Math.max(0.0f, 1.0f - (cur - 18.0f) / 8.0f);
            double frontDist = prog * length;

            for (int i = 0; i < 7; i++) {
                double d = frontDist - i * 2.1;
                if (d < 0.0) continue;
                float r = (float) (2.2 + (d / length) * 3.4);
                Vec3 rp = origin.add(dir.scale(d));
                CosmosMeshBuilder.drawGravityTorusRing3D(ps, i % 2 == 0 ? ModShaders.GALAXY_IMPACT : ModShaders.COSMOS_SKY,
                        rp, inverted ? new Vec3(0.0, 1.0, 0.0) : dir, r, 0.34f * a, 28, 6, timeSec * 4.5f + i,
                        0.92f, 0.56f, 1.0f, a * (1.0f - i * 0.11f));
            }
            if (ModShaders.LIGHTNING_ARC != null) {
                Vec3 front = origin.add(dir.scale(frontDist));
                VfxMeshBuilder.beginTranslucent(ModShaders.GALAXY_IMPACT);
                VfxMeshBuilder.drawLightningBolt(ps, origin, front, camPos, 0.36f * a, 12, (long) (age * 17L), 0.18f, 0.04f, 0.25f, a);
                VfxMeshBuilder.endAdditive();
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                VfxMeshBuilder.drawLightningBolt(ps, origin, front, camPos, 0.16f * a, 12, (long) (age * 17L), 0.96f, 0.20f, 0.65f, a);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 5. МЕТЕОРНЫЙ РАЗЛОМ
    // -------------------------------------------------------------------------
    private static class MeteorRiftPortalEffect implements CosmosEffect {
        final int vfxId, maxAge;
        final Vec3 center;
        final float radius;
        int age = 0;

        MeteorRiftPortalEffect(int vfxId, Vec3 center, int maxAge, float radius) {
            this.vfxId = vfxId;
            this.center = center;
            this.maxAge = maxAge;
            this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float env = Math.min(1.0f, Math.min(cur / 7.0f, (maxAge - cur) / 12.0f));
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            CosmosMeshBuilder.drawCosmosPortalDisc3D(ps, center, up, radius * env, 48, 0.98f, 0.94f, 1.0f, 0.98f * env);
            CosmosMeshBuilder.drawGravityTorusRing3D(ps, ModShaders.GALAXY_IMPACT, center, up, radius * env, 0.72f * env, 44, 8, timeSec * 1.6f, 1.0f, 0.72f, 1.0f, env);
            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, -0.35, 0.0), up, radius * 1.18f * env, -timeSec * 1.4f, 0.84f, 0.42f, 1.0f, 0.90f * env);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class MeteorPlanetoidEffect implements CosmosEffect {
        final int vfxId;
        final Vec3 start, target;
        int age = 0;

        MeteorPlanetoidEffect(int vfxId, Vec3 start, Vec3 target) {
            this.vfxId = vfxId;
            this.start = start;
            this.target = target;
        }

        @Override
        public boolean tick() {
            age++;
            double t = Math.pow(Math.min(1.0, age / 32.0), 1.45);
            Vec3 cur = start.lerp(target, t);
            for (int i = 0; i < 4; i++) {
                VfxEngine.spawnEmber(cur.add((RNG.nextDouble() - 0.5) * 4.2, (RNG.nextDouble() - 0.5) * 4.2, (RNG.nextDouble() - 0.5) * 4.2),
                        new Vec3(0.0, 0.25, 0.0), 0.28f, 16, i % 2 == 0 ? 0.92f : 1.0f, i % 2 == 0 ? 0.28f : 0.72f, i % 2 == 0 ? 1.0f : 0.25f);
            }
            return age < 32;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = Math.min(1.0f, (age + pt) / 32.0f);
            Vec3 cur = start.lerp(target, Math.pow(t, 1.45));
            // 1. Твёрдый (opaque) 18x28 исполинский планетоид с кратерами и трещинами магмы
            if (ModShaders.METEOR_CRUST != null) {
                CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST, cur, 5.2f, timeSec * 1.2f, timeSec * 0.85f, 2.7f, 1.0f, 18, 28, 1.0f, 1.0f, 1.0f);
                for (int i = 0; i < 8; i++) {
                    double ang = timeSec * 2.2 + i * (Math.PI * 0.25);
                    Vec3 ap = cur.add(Math.cos(ang) * (7.2 + (i % 2) * 1.4), Math.sin(ang * 1.4 + i) * 3.4, Math.sin(ang) * (7.2 + (i % 2) * 1.4));
                    CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST, ap, 1.15f + (i % 3) * 0.35f, timeSec * 3.2f + i, timeSec * 2.4f, i * 2.3f, 1.2f, 10, 14, 1.0f, 1.0f, 1.0f);
                }
            }
            // 2. Пылающий конус входа в атмосферу (Mach cone) вокруг падающего планетоида
            CosmosMeshBuilder.drawReentryCone3D(ps, cur, 5.6f, 18.0f, timeSec * 2.8f, 1.0f, 0.42f, 0.14f, 0.72f);
            CosmosMeshBuilder.drawReentryCone3D(ps, cur, 6.2f, 22.0f, -timeSec * 2.1f, 0.88f, 0.22f, 0.92f, 0.48f);

            // 3. 6 спиральных кометных хвостов вверх к разлому
            if (ModShaders.STAR_LIGHT != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                for (int rIdx = 0; rIdx < 6; rIdx++) {
                    List<Vec3> pts = new ArrayList<>(14);
                    double baseA = timeSec * 4.2 + rIdx * (Math.PI / 3.0);
                    for (int s = 0; s <= 12; s++) {
                        float f = s / 12.0f;
                        double rad = 3.8 + f * 3.2;
                        double a = baseA + f * 3.6;
                        pts.add(cur.add(Math.cos(a) * rad, f * 18.0, Math.sin(a) * rad));
                    }
                    boolean hot = rIdx % 2 == 0;
                    VfxMeshBuilder.drawRibbon(ps, pts, camPos, 0.65f, 1.0f, hot ? 0.56f : 0.26f, hot ? 0.16f : 0.92f, 0.78f);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 4. Чёткие рунические кольца прицела на земле (без мутного серого круга!)
            if (ModShaders.MAGIC_RING != null) {
                Vec3 up = new Vec3(0.0, 1.0, 0.0);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, target.add(0.0, 0.14, 0.0), up, 16.0f * (0.4f + 0.6f * t), timeSec * 1.8f, 0.88f, 0.28f, 1.0f, 0.92f);
                VfxMeshBuilder.drawMagicRing(ps, target.add(0.0, 0.28, 0.0), up, 9.5f * (1.25f - 0.35f * t), -timeSec * 3.2f, 1.0f, 0.72f, 0.26f, 0.88f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 6. КУПОЛ АБСОЛЮТНОГО ВАКУУМА (16 бл. — ночной космос днём!)
    // -------------------------------------------------------------------------
    private static class VacuumDomeEffect implements CosmosEffect {
        final int vfxId, maxAge;
        final Vec3 center;
        final float radius;
        int age = 0;

        VacuumDomeEffect(int vfxId, Vec3 center, int maxAge, float radius) {
            this.vfxId = vfxId;
            this.center = center;
            this.maxAge = maxAge;
            this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge + 2; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float open = Math.min(1.0f, cur / 10.0f);
            float ease = 1.0f - (1.0f - open) * (1.0f - open);
            float rNow = radius * ease;

            // 1. Высокополигональный купол (24x48) — глубочайшее ночное звёздное небо с параллаксом днём!
            CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.COSMOS_SKY, center, rNow, 0.95f, 0.5f, 1.0f, 24, 48, false, 1.0f, 1.0f, 1.0f, 0.96f * ease);

            // 2. Изящное двойное светящееся основание вместо толстого квадратного тора
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            if (ModShaders.GRAVITY_WARP != null) {
                VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.12, 0.0), up, rNow * 0.92f, rNow * 1.04f, timeSec * 0.65f, 64, 0.56f, 0.28f, 0.96f, 0.88f * ease);
                VfxMeshBuilder.endAdditive();
            }
            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.16, 0.0), up, rNow * 1.02f, -timeSec * 0.45f, 0.68f, 0.42f, 1.0f, 0.85f * ease);
                VfxMeshBuilder.drawMagicRing(ps, center.add(0.0, 0.22, 0.0), up, rNow * 0.64f, timeSec * 0.75f, 1.0f, 0.88f, 0.54f, 0.42f * ease);
                VfxMeshBuilder.endAdditive();
            }

            // 3. Парящие 24 тонкие 3D-звёздочки и 12 твёрдых обсидиановых осколков внутри вакуума
            if (ModShaders.STAR_LIGHT != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                for (int i = 0; i < 24; i++) {
                    double ang = timeSec * 0.22 + i * 2.39996;
                    double rad = rNow * (0.28 + (i % 5) * 0.14);
                    double y = 1.6 + (i % 6) * 1.7 + Math.sin(timeSec * 1.4 + i) * 0.4;
                    boolean gold = i % 3 == 0;
                    VfxMeshBuilder.drawStar3D(ps, center.add(Math.cos(ang) * rad, y, Math.sin(ang) * rad),
                            0.20f * ease, timeSec * 1.8f + i, gold ? 1.0f : 0.68f, gold ? 0.90f : 0.90f, gold ? 0.56f : 1.0f, 0.85f * ease);
                }
                VfxMeshBuilder.endAdditive();
            }
            if (ModShaders.METEOR_CRUST != null) {
                for (int i = 0; i < 12; i++) {
                    double ang = timeSec * 0.32 + i * (Math.PI * 2.0 / 12.0);
                    double rad = rNow * (0.48 + (i % 3) * 0.16);
                    double y = 2.4 + (i % 4) * 2.3 + Math.sin(timeSec * 1.2 + i) * 0.55;
                    CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST, center.add(Math.cos(ang) * rad, y, Math.sin(ang) * rad),
                            0.58f * ease, timeSec * 0.8f + i, timeSec * 0.5f, i * 2.3f, 1.3f, 8, 12, 0.6f, 0.5f, 0.8f);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 7. ГАЛАКТИЧЕСКИЙ УДАР (зарядка с чёрно-малиновыми молниями -> 26-бл. сфера!)
    // -------------------------------------------------------------------------
    private static class GalaxyImpactChargeEffect implements CosmosEffect {
        final int vfxId, casterId, maxAge;
        Vec3 lastPos;
        int age = 0;

        GalaxyImpactChargeEffect(int vfxId, int casterId, Vec3 start, int maxAge) {
            this.vfxId = vfxId;
            this.casterId = casterId;
            this.lastPos = start;
            this.maxAge = maxAge;
        }

        @Override public boolean tick() { return ++age < maxAge + 2; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null) lastPos = ent.getPosition(pt);
            }
            float p = Math.min(1.0f, (age + pt) / maxAge);
            Vec3 core = lastPos.add(0.0, 1.5, 0.0);
            CosmosMeshBuilder.drawBlackHoleGargantua3D(ps, core, camRot, 0.65f + p * 0.95f, 2.2f + p * 3.8f, false, timeSec * 3.0f, 0.95f);

            // Чёрно-малиновые молнии Хаки, бьющие к точке заряда!
            long seed = (long) (age * 29L);
            for (int i = 0; i < 6; i++) {
                double ang = timeSec * 4.2 + i * (Math.PI / 3.0);
                double elev = (i % 2 == 0 ? 0.55 : -0.45);
                Vec3 outer = core.add(Math.cos(ang) * 7.5, elev * 6.0, Math.sin(ang) * 7.5);
                VfxMeshBuilder.beginTranslucent(ModShaders.GALAXY_IMPACT);
                VfxMeshBuilder.drawLightningBolt(ps, outer, core, camPos, 0.28f * p, 9, seed + i * 11L, 0.12f, 0.02f, 0.22f, 0.96f);
                VfxMeshBuilder.endAdditive();
                if (ModShaders.LIGHTNING_ARC != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                    VfxMeshBuilder.drawLightningBolt(ps, outer, core, camPos, 0.12f * p, 9, seed + i * 11L, 0.98f, 0.16f, 0.56f, 0.96f);
                    VfxMeshBuilder.endAdditive();
                }
            }
        }
    }

    private static class GalaxyImpactStrikeEffect implements CosmosEffect {
        final Vec3 target, fist;
        final float maxRadius;
        int age = 0;

        GalaxyImpactStrikeEffect(Vec3 target, Vec3 fist, float maxRadius) {
            this.target = target;
            this.fist = fist;
            this.maxRadius = maxRadius;
            for (int i = 0; i < 95; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = RNG.nextDouble() * Math.PI * 0.45;
                double spd = 0.42 + RNG.nextDouble() * 0.68;
                int c = i % 3;
                VfxEngine.spawnEmber(target.add(0.0, 1.2, 0.0),
                        new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.18, Math.sin(th) * Math.cos(phi) * spd),
                        0.26f, 28 + RNG.nextInt(18),
                        c == 0 ? 0.98f : (c == 1 ? 0.78f : 1.0f),
                        c == 0 ? 0.16f : (c == 1 ? 0.34f : 0.90f),
                        c == 0 ? 0.56f : (c == 1 ? 1.0f : 0.48f));
            }
        }

        @Override public boolean tick() { return ++age < 46; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 46.0f;
            float ease = 1.0f - (float) Math.pow(1.0f - t, 3.6);
            float a = Math.max(0.0f, 1.0f - t * t);
            float r = 1.8f + (maxRadius - 1.8f) * ease;
            Vec3 up = new Vec3(0.0, 1.0, 0.0);

            // 1. Внутренняя 24x48 сфера чистого чёрного звёздного космоса (видна днём!)
            CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.COSMOS_SKY, target, r * 0.90f, 0.92f, 0.5f, 1.0f, 24, 48, false, 1.0f, 0.94f, 1.0f, a * 0.90f);
            // 2. Внешняя гладкая оболочка гравитационной ударной волны (чёрно-малиново-золотой Френель)
            CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.GALAXY_IMPACT, target, r, 0.96f, 0.5f, 1.0f, 24, 48, false, 0.96f, 0.20f, 0.54f, a * 0.92f);
            // 3. Три гигантских плоских галактических ударных диска (без квадратных торов!)
            if (ModShaders.GRAVITY_WARP != null) {
                VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                VfxMeshBuilder.drawAccretionDisk(ps, target.add(0.0, 0.28, 0.0), up, r * 0.72f, r * 1.24f, timeSec * 2.4f, 64, 0.96f, 0.22f, 0.56f, a * 0.95f);
                VfxMeshBuilder.drawAccretionDisk(ps, target.add(0.0, r * 0.32, 0.0), new Vec3(0.26, 0.93, -0.22), r * 0.62f, r * 1.05f, -timeSec * 3.2f, 52, 0.72f, 0.30f, 1.0f, a * 0.88f);
                VfxMeshBuilder.drawAccretionDisk(ps, target.add(0.0, r * 0.32, 0.0), new Vec3(-0.26, 0.93, 0.22), r * 0.50f, r * 0.88f, timeSec * 3.8f, 48, 1.0f, 0.88f, 0.52f, a * 0.85f);
                VfxMeshBuilder.endAdditive();
            }
            if (ModShaders.METEOR_CRUST != null && t < 0.82f) {
                float dt = t / 0.82f;
                for (int i = 0; i < 12; i++) {
                    double ang = i * (Math.PI * 2.0 / 12.0) + 0.15;
                    double dist = 2.0 + ease * r * 1.05;
                    double y = Math.sin(dt * Math.PI) * (5.2 + (i % 4) * 2.0) + 0.5;
                    float sz = (0.65f + (i % 3) * 0.22f) * (1.0f - dt * 0.72f);
                    if (sz > 0.14f) {
                        CosmosMeshBuilder.drawPlanetoid3D(ps, ModShaders.METEOR_CRUST,
                                target.add(Math.cos(ang) * dist, y, Math.sin(ang) * dist),
                                sz, timeSec * 5.2f + i, timeSec * 3.4f, i * 1.9f, 1.3f, 6, 9, 0.9f, 0.4f, 0.8f);
                    }
                }
            }

            // 4. Столб расколотого неба + луч удара от кулака
            VfxMeshBuilder.beginTranslucent(ModShaders.COSMOS_SKY);
            VfxMeshBuilder.drawPlasmaPillar(ps, target, 34.0f * (0.4f + 0.6f * ease), 3.6f * (1.0f - t * 0.45f), timeSec * 1.8f, 0.92f, 0.62f, 1.0f, a * 0.78f);
            VfxMeshBuilder.endAdditive();

            if (age < 16) {
                float ba = 1.0f - (age + pt) / 16.0f;
                CosmosMeshBuilder.drawTaperedJet3D(ps, fist, target.add(0.0, 1.5, 0.0), 1.25f * ba, 2.25f * ba, 12, 0.96f, 0.22f, 0.62f, ba * 0.88f, false);
                CosmosMeshBuilder.drawTaperedJet3D(ps, fist, target.add(0.0, 1.5, 0.0), 0.45f * ba, 0.85f * ba, 10, 1.0f, 0.92f, 0.72f, ba, true);
            }

            // 5. Разлетающиеся 8 чёрно-малиновых молний от купола
            long seed = (long) (age * 31L);
            for (int i = 0; i < 8; i++) {
                double ang = i * (Math.PI * 0.25) + 0.3;
                Vec3 start = target.add(Math.cos(ang) * r * 0.45, r * 0.35, Math.sin(ang) * r * 0.45);
                Vec3 end = target.add(Math.cos(ang) * r * 1.38, r * (0.15 + (i % 3) * 0.25), Math.sin(ang) * r * 1.38);
                VfxMeshBuilder.beginTranslucent(ModShaders.GALAXY_IMPACT);
                VfxMeshBuilder.drawLightningBolt(ps, start, end, camPos, 0.42f * a, 10, seed + i * 19L, 0.12f, 0.02f, 0.22f, a);
                VfxMeshBuilder.endAdditive();
                if (ModShaders.LIGHTNING_ARC != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                    VfxMeshBuilder.drawLightningBolt(ps, start, end, camPos, 0.18f * a, 10, seed + i * 19L, 1.0f, 0.18f, 0.58f, a);
                    VfxMeshBuilder.endAdditive();
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 8. РОЖДЕНИЕ ГАРГАНТЮА (48-бл. спиральная галактика + 10-бл. чёрная дыра!)
    // -------------------------------------------------------------------------
    private static class GargantuaUltEffect implements CosmosEffect {
        final int vfxId, maxAge;
        final float radius;
        Vec3 pos, prevPos, targetPos;
        int age = 0;

        GargantuaUltEffect(int vfxId, Vec3 start, int maxAge, float radius) {
            this.vfxId = vfxId;
            this.pos = start;
            this.prevPos = start;
            this.targetPos = start;
            this.maxAge = maxAge;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.18);
            if (age % 2 == 0) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                double r = 4.0 + RNG.nextDouble() * radius;
                Vec3 p = pos.add(Math.cos(th) * r, 22.0 + (RNG.nextDouble() - 0.5) * 4.5, Math.sin(th) * r);
                boolean gold = RNG.nextInt(3) == 0;
                VfxEngine.spawnEmber(p, new Vec3(-Math.sin(th) * 0.22, -0.02, Math.cos(th) * 0.22), 0.22f, 24,
                        gold ? 1.0f : 0.72f, gold ? 0.90f : 0.36f, gold ? 0.50f : 1.0f);
            }
            return age < maxAge + 2;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Vec3 base = prevPos.lerp(pos, pt);
            Vec3 sky = base.add(0.0, 22.0, 0.0);
            float cur = age + pt;
            float open = Math.min(1.0f, cur / 18.0f);
            float collapse = cur > (maxAge - 20.0f) ? Math.max(0.08f, 1.0f - (cur - (maxAge - 20.0f)) / 20.0f) : 1.0f;
            float s = open * collapse;
            Vec3 tilt = new Vec3(0.18, 0.96, -0.14).normalize();

            // 1. 48-блоковая 4-рукавная спиральная галактика + 44 3D-звезды
            CosmosMeshBuilder.drawSpiralGalaxy4Arms3D(ps, sky, tilt, camPos, radius * s, 4, timeSec * 0.48f, timeSec, 0.96f * open);
            // 2. 10-блоковая Чёрная Дыра «Гаргантюа» с двойным фотонным кольцом, диском и джетами
            CosmosMeshBuilder.drawBlackHoleGargantua3D(ps, sky, camRot, 5.0f * s, 14.5f * s, true, timeSec, 0.98f * open);
            // 3. Отражение гравитационного круга на земле
            CosmosMeshBuilder.drawCosmosPortalDisc3D(ps, base.add(0.0, 0.14, 0.0), new Vec3(0.0, 1.0, 0.0), radius * 0.75f * s, 40, 0.78f, 0.52f, 1.0f, 0.52f * open);
            CosmosMeshBuilder.drawGravityTorusRing3D(ps, ModShaders.GALAXY_IMPACT, base.add(0.0, 0.25, 0.0), new Vec3(0.0, 1.0, 0.0), radius * 0.92f * s, 0.65f * s, 44, 6, -timeSec * 0.8f, 0.96f, 0.72f, 1.0f, 0.85f * open);
        }
    }

    private static class GargantuaBigBangEffect implements CosmosEffect {
        final Vec3 center;
        final float radius;
        int age = 0;

        GargantuaBigBangEffect(Vec3 center, float radius) {
            this.center = center;
            this.radius = radius;
            for (int i = 0; i < 120; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.3) * Math.PI;
                double spd = 0.55 + RNG.nextDouble() * 0.85;
                boolean gold = i % 2 == 0;
                VfxEngine.spawnEmber(center.add(0.0, 16.0, 0.0),
                        new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd, Math.sin(th) * Math.cos(phi) * spd),
                        0.32f, 34 + RNG.nextInt(18),
                        gold ? 1.0f : 0.72f, gold ? 0.92f : 0.36f, gold ? 0.58f : 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < 52; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 52.0f;
            float ease = 1.0f - (float) Math.pow(1.0f - t, 3.2);
            float a = Math.max(0.0f, 1.0f - t * t);
            Vec3 core = center.add(0.0, 14.0 * (1.0 - t * 0.55), 0.0);
            float r = 2.5f + radius * ease;

            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.COSMOS_SKY, core, r * 0.94f, 1.0f, 0.0f, 1.0f, 24, 48, false, 1.0f, 0.96f, 1.0f, a * 0.86f);
            CosmosMeshBuilder.drawSphereDome3D(ps, ModShaders.GALAXY_IMPACT, core, r, 1.0f, 0.0f, 1.0f, 24, 48, false, 1.0f, 0.86f, 0.48f, a * 0.84f);
            if (ModShaders.GRAVITY_WARP != null) {
                VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
                VfxMeshBuilder.drawAccretionDisk(ps, core, up, r * 0.65f, r * 1.28f, timeSec * 2.2f, 64, 1.0f, 0.88f, 0.52f, a * 0.95f);
                VfxMeshBuilder.drawAccretionDisk(ps, center.add(0.0, 0.30, 0.0), up, r * 0.72f, r * 1.22f, -timeSec * 2.8f, 64, 0.74f, 0.34f, 1.0f, a * 0.90f);
                VfxMeshBuilder.endAdditive();
            }
            if (ModShaders.STAR_LIGHT != null && t < 0.45f) {
                float fa = 1.0f - t / 0.45f;
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawStar3D(ps, core, r * 1.15f * fa, timeSec * 3.0f, 1.0f, 0.96f, 0.82f, fa);
                VfxMeshBuilder.endAdditive();
            }
        }
    }
}
