package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientTimeStatusManager;
import com.aetherium.arcana.client.ModShaders;
import com.aetherium.arcana.magic.TimeSpells;
import com.aetherium.arcana.network.VfxPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Автономный клиентский рендерер всех эффектов и статусов Тайной Школы Времени (v0.49.0).
 * Подключается через ClientVfxHooks и собственный RenderLevelStageEvent (без правки VfxEngine.java).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class TimeVfx {

    private interface TimeEffect {
        boolean tick();
        void render(PoseStack poseStack, Vec3 camPos, Quaternionf camRot, float partialTick, float timeSec);
    }

    private static final List<TimeEffect> EFFECTS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long tickCounter = 0;

    public static boolean handlePacket(VfxPayload p) {
        int t = p.vfxType();
        if (t < VfxPayload.TYPE_CAST_SIGIL_TIME || t > VfxPayload.TYPE_TIME_ZERO_SECOND_END) {
            return false;
        }
        Vec3 pos = new Vec3(p.x(), p.y(), p.z());
        Vec3 d = new Vec3(p.dx(), p.dy(), p.dz());
        switch (t) {
            case VfxPayload.TYPE_CAST_SIGIL_TIME -> EFFECTS.add(new TimeSigilEffect(pos, d, p.scale()));
            case VfxPayload.TYPE_ALTAR_RITUAL_TIME -> EFFECTS.add(new TimeAltarRitualEffect(pos, p.scale()));
            case VfxPayload.TYPE_TIME_BURST -> EFFECTS.add(new TimeBurstEffect(pos, p.scale()));
            case VfxPayload.TYPE_DEJA_VU_RIFT -> EFFECTS.add(new DejaVuRiftEffect(pos, p.scale()));
            case VfxPayload.TYPE_TIME_PENDULUM -> EFFECTS.add(new PendulumEffect((int) p.dx(), pos, (int) p.dy(), (float) p.dz(), p.scale()));
            case VfxPayload.TYPE_TIME_PENDULUM_UPDATE -> updatePendulum((int) p.dx(), pos, p.dy() > 0.5, p.scale() > 0.5f);
            case VfxPayload.TYPE_TIME_DASH_AFTERIMAGE -> EFFECTS.add(new DashAfterimageEffect(pos, (float) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_TIME_LOOP_ANCHOR -> EFFECTS.add(new LoopAnchorEffect((int) p.dx(), pos, (int) p.dy(), (int) p.dz()));
            case VfxPayload.TYPE_TIME_LOOP_REWIND -> {
                removeLoopAnchor((int) p.scale());
                EFFECTS.add(new LoopRewindEffect(pos, d));
            }
            case VfxPayload.TYPE_TIME_MOMENT_DOME -> EFFECTS.add(new MomentDomeEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_TIME_MOMENT_SHATTER -> {
                removeMomentDome((int) p.dx());
                EFFECTS.add(new MomentShatterEffect(pos, p.scale()));
            }
            case VfxPayload.TYPE_TIME_CHRONOS_SHEARS -> EFFECTS.add(new ChronosShearsEffect(pos, new Vec3(p.dx(), 0.0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_TIME_FATE_GEARS -> EFFECTS.add(new FateGearsEffect((int) p.dx(), (int) p.dy(), pos, (int) p.dz(), p.scale()));
            case VfxPayload.TYPE_TIME_FATE_GEARS_UPDATE -> launchFateGears((int) p.dx(), pos);
            case VfxPayload.TYPE_TIME_FATE_GEARS_CLASH -> {
                removeFateGears((int) p.dx());
                EFFECTS.add(new FateGearsClashEffect(pos, p.scale()));
            }
            case VfxPayload.TYPE_TIME_RIVER -> EFFECTS.add(new TimeRiverEffect((int) p.scale(), pos, new Vec3(p.dx(), 0.0, p.dz()), (int) p.dy()));
            case VfxPayload.TYPE_TIME_RIVER_REVERSE -> reverseTimeRiver((int) p.dx(), p.dy() > 0.5);
            case VfxPayload.TYPE_TIME_ZERO_SECOND -> EFFECTS.add(new ZeroSecondEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_TIME_ZERO_SECOND_END -> {
                removeZeroSecond((int) p.dx());
                EFFECTS.add(new ZeroSecondEndEffect(pos, p.scale()));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void updatePendulum(int id, Vec3 pos, boolean rewinding, boolean endNow) {
        for (TimeEffect e : EFFECTS) {
            if (e instanceof PendulumEffect pe && pe.vfxId == id) {
                pe.targetPos = pos;
                pe.rewinding = rewinding;
                if (endNow) pe.forceEnd = true;
                return;
            }
        }
    }

    private static void removeLoopAnchor(int id) {
        EFFECTS.removeIf(e -> e instanceof LoopAnchorEffect la && la.vfxId == id);
    }

    private static void removeMomentDome(int id) {
        EFFECTS.removeIf(e -> e instanceof MomentDomeEffect md && md.vfxId == id);
    }

    private static void launchFateGears(int id, Vec3 clashTarget) {
        for (TimeEffect e : EFFECTS) {
            if (e instanceof FateGearsEffect fg && fg.vfxId == id) {
                fg.startLaunch(clashTarget);
                return;
            }
        }
    }

    private static void removeFateGears(int id) {
        EFFECTS.removeIf(e -> e instanceof FateGearsEffect fg && fg.vfxId == id);
    }

    private static void reverseTimeRiver(int id, boolean reversed) {
        for (TimeEffect e : EFFECTS) {
            if (e instanceof TimeRiverEffect tr && tr.vfxId == id) {
                tr.reversed = reversed;
                tr.flashTimer = 14;
                return;
            }
        }
    }

    private static void removeZeroSecond(int id) {
        EFFECTS.removeIf(e -> e instanceof ZeroSecondEffect zs && zs.vfxId == id);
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

        Iterator<TimeEffect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            if (!it.next().tick()) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ModShaders.CHRONO_GLASS == null || ModShaders.CHRONO_DIAL == null || ModShaders.CHRONO_SAND == null) return;
        if (EFFECTS.isEmpty() && ClientTimeStatusManager.getAll().isEmpty()) return;

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float timeSec = (tickCounter + partialTick) / 20.0f;
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        Quaternionf camRot = new Quaternionf(camera.rotation());

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        renderStatuses(poseStack, partialTick, timeSec);
        for (TimeEffect eff : EFFECTS) {
            eff.render(poseStack, camPos, camRot, partialTick, timeSec);
        }

        poseStack.popPose();
    }

    private static void renderStatuses(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (ClientTimeStatusManager.TimeClientEntry te : ClientTimeStatusManager.getAll()) {
            Entity ent = mc.level.getEntity(te.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(partialTick);
            float w = Math.max(0.65f, living.getBbWidth());
            float h = Math.max(1.2f, living.getBbHeight());

            // 1. Стазис времени: наклонный циферблат под ногами + замершие стрелки + оболочка временного стекла
            if (te.stasisTicks > 0) {
                float fade = Math.min(1.0f, te.stasisTicks / 6.0f);
                TimeMeshBuilder.drawClockDial(poseStack, base.add(0.0, 0.08, 0.0), new Vec3(0.0, 1.0, 0.0),
                        w * 1.45f, 0.0f, 1.0f, 0.88f, 0.56f, 0.90f * fade);
                TimeMeshBuilder.drawClockHand3D(poseStack, base.add(0.0, 0.12, 0.0), new Vec3(0.0, 1.0, 0.0),
                        1.57f, w * 1.25f, 0.09f, 0.04f, 0.96f, 0.82f, 0.44f, 0.92f * fade);
                if (te.zeroSecond) {
                    float glow = Math.min(1.0f, 0.35f + te.storedDamage * 0.015f);
                    TimeMeshBuilder.drawOrnateGear3D(poseStack, base.add(0.0, h * 0.55, 0.0),
                            new Vec3(0.3, 0.9, 0.2), w * 1.2f, w * 0.85f, 0.05f, 10, 4,
                            0.4f + te.entityId, 0.98f, 0.82f, 0.42f, glow * fade);
                }
            }

            // 2. Эффект «Дежавю»: вращающееся расколотое кольцо-циферблат над головой + 2 3D-осколка!
            if (te.dejaVuTicks > 0) {
                float fade = Math.min(1.0f, te.dejaVuTicks / 10.0f);
                Vec3 crown = base.add(0.0, h + 0.58 + Math.sin(timeSec * 3.4 + te.entityId) * 0.08, 0.0);
                TimeMeshBuilder.drawClockDial(poseStack, crown, new Vec3(0.0, 1.0, 0.0),
                        0.68f * fade, timeSec * 1.6f, 0.36f, 0.94f, 0.90f, 0.95f * fade);
                TimeMeshBuilder.drawClockHand3D(poseStack, crown.add(0.0, 0.03, 0.0), new Vec3(0.0, 1.0, 0.0),
                        -timeSec * 4.2f, 0.58f * fade, 0.06f, 0.03f, 0.98f, 0.86f, 0.48f, fade);
                if (ModShaders.MAGIC_RING != null) {
                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(poseStack, base.add(0.0, 0.12, 0.0), new Vec3(0.0, 1.0, 0.0),
                            w * 1.18f, -timeSec * 2.2f, 0.36f, 0.92f, 0.88f, 0.72f * fade);
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3. Временной Долг: вращающаяся вертикальная шестерня за спиной цели
            if (te.debtTicks > 0 && te.stasisTicks <= 0) {
                float fade = Math.min(1.0f, te.debtTicks / 8.0f);
                TimeMeshBuilder.drawOrnateGear3D(poseStack, base.add(0.0, h * 0.62, 0.0),
                        new Vec3(Math.cos(timeSec * 1.4), 0.25, Math.sin(timeSec * 1.4)),
                        w * 0.95f, w * 0.65f, 0.045f, 8, 4, -timeSec * 2.6f,
                        0.96f, 0.78f, 0.36f, 0.82f * fade);
            }
        }
    }

    // -------------------------------------------------------------------------
    // SHARED SIGIL, RITUAL, BURST & DEJA VU RIFT
    // -------------------------------------------------------------------------
    private static class TimeSigilEffect implements TimeEffect {
        final Vec3 origin, normal;
        final float scale;
        int age = 0;

        TimeSigilEffect(Vec3 origin, Vec3 normal, float scale) {
            this.origin = origin;
            this.normal = normal.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
            this.scale = scale;
        }

        @Override public boolean tick() { return ++age < 18; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 18.0f;
            float a = Math.min(1.0f, (float) Math.sin(t * Math.PI) * 1.15f);
            float r = (0.45f + 0.95f * (1.0f - (1.0f - t) * (1.0f - t))) * scale;
            TimeMeshBuilder.drawClockDial(ps, origin, normal, r, timeSec * 1.2f, 0.96f, 0.82f, 0.44f, a * 0.92f);
            TimeMeshBuilder.drawClockHand3D(ps, origin.add(normal.scale(0.04)), normal, timeSec * 7.5f, r * 0.82f, 0.08f * scale, 0.03f, 0.36f, 0.94f, 0.90f, a);
        }
    }

    private static class TimeAltarRitualEffect implements TimeEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        TimeAltarRitualEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 36; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0, spd = 0.08 + RNG.nextDouble() * 0.16;
                boolean teal = i % 3 == 0;
                VfxEngine.spawnEmber(center.add(Math.cos(ang) * 0.4, 0.0, Math.sin(ang) * 0.4),
                        new Vec3(Math.cos(ang) * spd, 0.14 + RNG.nextDouble() * 0.18, Math.sin(ang) * spd),
                        0.13f, 24 + RNG.nextInt(14),
                        teal ? 0.36f : 0.98f, teal ? 0.94f : 0.84f, teal ? 0.90f : 0.42f);
            }
        }

        @Override public boolean tick() { return ++age < 44; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 44.0f;
            float a = (float) Math.sin(t * Math.PI);
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 0.08, 0.0), new Vec3(0.0, 1.0, 0.0),
                    (1.2f + 2.0f * t) * scale, timeSec * 1.8f, 0.98f, 0.84f, 0.44f, a * 0.95f);
            TimeMeshBuilder.drawOrnateGear3D(ps, center.add(0.0, t * 2.6, 0.0), new Vec3(0.0, 1.0, 0.0),
                    1.65f * scale, 1.15f * scale, 0.08f, 12, 5, -timeSec * 3.0f, 0.94f, 0.78f, 0.38f, a * 0.92f);
        }
    }

    private static class TimeBurstEffect implements TimeEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        TimeBurstEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            int cnt = Math.min(48, (int) (18 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.3) * Math.PI;
                double spd = (0.14 + RNG.nextDouble() * 0.28) * Math.min(2.0, scale);
                boolean teal = i % 2 == 0;
                VfxEngine.spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.1, Math.sin(th) * Math.cos(phi) * spd),
                        0.12f, 16 + RNG.nextInt(10),
                        teal ? 0.36f : 0.98f, teal ? 0.94f : 0.84f, teal ? 0.90f : 0.44f);
            }
        }

        @Override public boolean tick() { return ++age < 18; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 18.0f;
            float a = Math.max(0.0f, 1.0f - t * t);
            float r = (0.5f + 2.2f * t) * scale;
            TimeMeshBuilder.drawClockDial(ps, center, new Vec3(0.0, 1.0, 0.0), r, timeSec * 2.5f, 0.98f, 0.84f, 0.44f, a * 0.85f);
            if (ModShaders.MAGIC_RING != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(ps, center, new Vec3(0.2, 0.95, -0.2), r * 1.15f, -timeSec * 4.0f, 0.36f, 0.94f, 0.90f, a * 0.85f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class DejaVuRiftEffect implements TimeEffect {
        final Vec3 center;
        final float scale;
        final float seed;
        int age = 0;

        DejaVuRiftEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            this.seed = RNG.nextFloat() * 10.0f;
            for (int i = 0; i < 30; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.5) * Math.PI;
                double spd = (0.18 + RNG.nextDouble() * 0.34) * scale;
                boolean teal = i % 2 == 0;
                VfxEngine.spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd, Math.sin(th) * Math.cos(phi) * spd),
                        0.14f, 18 + RNG.nextInt(10),
                        teal ? 0.42f : 1.0f, teal ? 0.98f : 0.88f, teal ? 0.96f : 0.48f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 24.0f;
            float open = t < 0.25f ? (t / 0.25f) : (1.0f - (t - 0.25f) / 0.75f);
            float a = Math.max(0.0f, 1.0f - t * t);
            TimeMeshBuilder.drawTemporalRiftCross3D(ps, center, camRot, scale, open, a * 0.96f);
            TimeMeshBuilder.drawShatterShards3D(ps, center, 0.45f * scale, t, seed, 10, a * 0.92f);
            TimeMeshBuilder.drawClockDial(ps, center, new Vec3(0.0, 1.0, 0.0), (0.8f + 2.4f * t) * scale,
                    -timeSec * 3.5f, 0.40f, 0.94f, 0.92f, a * 0.80f);
        }
    }

    // -------------------------------------------------------------------------
    // 1. МАЯТНИК СЕКУНД
    // -------------------------------------------------------------------------
    private static class PendulumEffect implements TimeEffect {
        final int vfxId, maxAge;
        final float yaw, radius;
        Vec3 pos, prevPos, targetPos;
        boolean rewinding = false;
        boolean forceEnd = false;
        int age = 0;

        PendulumEffect(int vfxId, Vec3 start, int maxAge, float yaw, float radius) {
            this.vfxId = vfxId;
            this.pos = start;
            this.prevPos = start;
            this.targetPos = start;
            this.maxAge = maxAge;
            this.yaw = yaw;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.58);
            if (age % 2 == 0) {
                VfxEngine.spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 1.4, (RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 1.4),
                        new Vec3(0.0, 0.04, 0.0), 0.12f, 12,
                        rewinding ? 0.36f : 0.98f, rewinding ? 0.94f : 0.84f, rewinding ? 0.90f : 0.44f);
            }
            return !forceEnd && age < maxAge + 8;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, pt);
            float spinYaw = yaw + (rewinding ? -(age + pt) * 0.52f : (age + pt) * 0.42f);
            Vec3 fwd = new Vec3(Math.cos(spinYaw), 0.0, Math.sin(spinYaw));
            float roll = (float) Math.sin(timeSec * 9.0) * 0.18f;
            TimeMeshBuilder.drawPendulumCrescent3D(ps, cur, fwd, radius, 2.35f, 0.72f, roll,
                    rewinding ? 0.42f : 0.94f, rewinding ? 0.94f : 0.76f, rewinding ? 0.90f : 0.36f, 0.95f);
            TimeMeshBuilder.drawOrnateGear3D(ps, cur, new Vec3(0.0, 1.0, 0.0),
                    radius * 0.38f, radius * 0.22f, 0.06f, 8, 4, spinYaw * 1.5f,
                    0.96f, 0.80f, 0.40f, 0.90f);
        }
    }

    // -------------------------------------------------------------------------
    // 2. СТРЕЛКА УСКОРЕНИЯ (АФТЕРИМИДЖ)
    // -------------------------------------------------------------------------
    private static class DashAfterimageEffect implements TimeEffect {
        final Vec3 feet;
        final float yawRad;
        final int maxAge;
        int age = 0;

        DashAfterimageEffect(Vec3 feet, float yawRad, int maxAge) {
            this.feet = feet;
            this.yawRad = yawRad;
            this.maxAge = Math.max(8, maxAge);
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / maxAge;
            float a = Math.max(0.0f, 1.0f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
            VfxMeshBuilder.drawPhantomClone(ps, feet, yawRad, 0.6f, 1.0f, 0.55f, 0.92f, 0.88f, a * 0.72f);
            VfxMeshBuilder.endAdditive();
            TimeMeshBuilder.drawClockDial(ps, feet.add(0.0, 0.06, 0.0), new Vec3(0.0, 1.0, 0.0),
                    0.95f * (0.8f + 0.4f * t), -timeSec * 3.0f, 0.96f, 0.82f, 0.44f, a * 0.70f);
        }
    }

    // -------------------------------------------------------------------------
    // 3. ПЕТЛЯ КАДРА
    // -------------------------------------------------------------------------
    private static class LoopAnchorEffect implements TimeEffect {
        final int vfxId, targetId, maxAge;
        final Vec3 anchor;
        int age = 0;

        LoopAnchorEffect(int vfxId, Vec3 anchor, int targetId, int maxAge) {
            this.vfxId = vfxId;
            this.anchor = anchor;
            this.targetId = targetId;
            this.maxAge = Math.max(20, maxAge);
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float env = Math.min(1.0f, cur / 6.0f);
            float sandFrac = cur / maxAge;
            TimeMeshBuilder.drawClockDial(ps, anchor.add(0.0, 0.08, 0.0), new Vec3(0.0, 1.0, 0.0),
                    1.35f * env, timeSec * 1.4f, 0.96f, 0.82f, 0.42f, 0.90f * env);
            TimeMeshBuilder.drawHourglass3D(ps, anchor.add(0.0, 0.45 + Math.sin(timeSec * 3.0) * 0.12, 0.0),
                    0.46f * env, 1.35f * env, sandFrac, timeSec, 0.92f * env);

            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && ModShaders.CHRONO_SAND != null) {
                Entity ent = mc.level.getEntity(targetId);
                if (ent instanceof LivingEntity living && living.isAlive()) {
                    Vec3 tp = living.getPosition(pt).add(0.0, living.getBbHeight() * 0.55, 0.0);
                    Vec3 ap = anchor.add(0.0, 1.1, 0.0);
                    List<Vec3> pts = new ArrayList<>(12);
                    for (int i = 0; i <= 10; i++) {
                        float f = i / 10.0f;
                        pts.add(ap.lerp(tp, f).add(0.0, Math.sin(f * Math.PI) * 0.55, 0.0));
                    }
                    VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_SAND);
                    VfxMeshBuilder.drawRibbon(ps, pts, camPos, 0.14f, 0.96f, 0.84f, 0.46f, 0.82f * env);
                    VfxMeshBuilder.endAdditive();
                }
            }
        }
    }

    private static class LoopRewindEffect implements TimeEffect {
        final Vec3 from, to;
        int age = 0;

        LoopRewindEffect(Vec3 from, Vec3 to) {
            this.from = from;
            this.to = to;
            for (int i = 0; i < 20; i++) {
                Vec3 p = from.lerp(to, RNG.nextDouble());
                VfxEngine.spawnEmber(p, new Vec3(0.0, 0.06, 0.0), 0.13f, 16, 0.38f, 0.94f, 0.90f);
            }
        }

        @Override public boolean tick() { return ++age < 18; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 18.0f;
            float a = Math.max(0.0f, 1.0f - t * t);
            List<Vec3> pts = new ArrayList<>(14);
            for (int i = 0; i <= 12; i++) {
                float f = i / 12.0f;
                pts.add(from.lerp(to, f).add(0.0, Math.sin(f * Math.PI) * 0.7, 0.0));
            }
            VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_SAND);
            VfxMeshBuilder.drawRibbon(ps, pts, camPos, 0.34f * a, 0.38f, 0.94f, 0.90f, a * 0.92f);
            VfxMeshBuilder.endAdditive();
            TimeMeshBuilder.drawClockDial(ps, to, new Vec3(0.0, 1.0, 0.0), 1.6f + 1.4f * t, -timeSec * 6.0f, 0.98f, 0.84f, 0.44f, a);
        }
    }

    // -------------------------------------------------------------------------
    // 4. ЗАХВАТ МГНОВЕНИЯ (купол временного стекла с трещинами -> разлёт осколков!)
    // -------------------------------------------------------------------------
    private static class MomentDomeEffect implements TimeEffect {
        final int vfxId, maxAge;
        final Vec3 center;
        final float radius;
        int age = 0;

        MomentDomeEffect(int vfxId, Vec3 center, int maxAge, float radius) {
            this.vfxId = vfxId;
            this.center = center;
            this.maxAge = Math.max(16, maxAge);
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 3 == 0) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                VfxEngine.spawnEmber(center.add(Math.cos(ang) * radius, 0.25 + RNG.nextDouble() * 1.8, Math.sin(ang) * radius),
                        new Vec3(0.0, 0.02, 0.0), 0.11f, 18, 0.36f, 0.94f, 0.90f);
            }
            return age < maxAge + 2;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float open = Math.min(1.0f, cur / 5.0f);
            float ease = 1.0f - (1.0f - open) * (1.0f - open);
            float frac = Math.min(1.0f, cur / maxAge);
            // Трещины резко нарастают во второй половине перед взрывом!
            float crackFrac = frac < 0.45f ? (0.12f + frac * 0.25f) : (0.24f + ((frac - 0.45f) / 0.55f) * 0.76f);
            float rNow = radius * ease;

            // Циферблат на земле и парящая шестерня на вершине купола
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 0.08, 0.0), new Vec3(0.0, 1.0, 0.0),
                    rNow * 1.02f, 0.0f, 0.96f, 0.82f, 0.44f, 0.92f * ease);
            TimeMeshBuilder.drawClockHand3D(ps, center.add(0.0, 0.13, 0.0), new Vec3(0.0, 1.0, 0.0),
                    frac * (float) (Math.PI * 2.0), rNow * 0.88f, 0.14f, 0.05f, 0.98f, 0.84f, 0.44f, 0.95f * ease);
            TimeMeshBuilder.drawOrnateGear3D(ps, center.add(0.0, rNow * 0.96f, 0.0), new Vec3(0.0, 1.0, 0.0),
                    rNow * 0.34f, rNow * 0.22f, 0.06f, 10, 4, timeSec * 1.8f, 0.94f, 0.78f, 0.38f, 0.90f * ease);

            // Прозрачный гранёный купол временного стекла с нарастающими трещинами Вороного!
            TimeMeshBuilder.drawChronoDome3D(ps, center, rNow, 10, 20, crackFrac, 0.88f * ease);
        }
    }

    private static class MomentShatterEffect implements TimeEffect {
        final Vec3 center;
        final float radius;
        final float seed;
        int age = 0;

        MomentShatterEffect(Vec3 center, float radius) {
            this.center = center;
            this.radius = radius;
            this.seed = RNG.nextFloat() * 12.0f;
            for (int i = 0; i < 42; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = RNG.nextDouble() * Math.PI * 0.45;
                double spd = 0.22 + RNG.nextDouble() * 0.38;
                boolean teal = i % 2 == 0;
                VfxEngine.spawnEmber(center.add(0.0, 1.2, 0.0),
                        new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.12, Math.sin(th) * Math.cos(phi) * spd),
                        0.15f, 20 + RNG.nextInt(12),
                        teal ? 0.38f : 1.0f, teal ? 0.96f : 0.86f, teal ? 0.94f : 0.46f);
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 26.0f;
            float a = Math.max(0.0f, 1.0f - t * t);
            TimeMeshBuilder.drawShatterShards3D(ps, center.add(0.0, 0.4, 0.0), radius, t, seed, 24, a * 0.95f);
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 0.10, 0.0), new Vec3(0.0, 1.0, 0.0),
                    radius * (1.0f + 0.45f * t), t * 2.5f, 0.40f, 0.94f, 0.90f, a * 0.82f);
        }
    }

    // -------------------------------------------------------------------------
    // 5. НОЖНИЦЫ ХРОНОСА
    // -------------------------------------------------------------------------
    private static class ChronosShearsEffect implements TimeEffect {
        final Vec3 origin, dir;
        final float baseYaw, length;
        final int snapTick;
        int age = 0;

        ChronosShearsEffect(Vec3 origin, Vec3 dir, int snapTick, float length) {
            this.origin = origin;
            Vec3 f = new Vec3(dir.x, 0.0, dir.z);
            this.dir = f.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
            this.baseYaw = (float) Math.atan2(this.dir.z, this.dir.x);
            this.snapTick = Math.max(8, snapTick);
            this.length = length;
        }

        @Override public boolean tick() { return ++age < snapTick + 14; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float a = cur <= snapTick ? Math.min(1.0f, cur / 4.0f) : Math.max(0.0f, 1.0f - (cur - snapTick) / 14.0f);
            float spread;
            Vec3 cutEnd = origin.add(dir.scale(length));
            if (cur < snapTick) {
                float p = cur / snapTick;
                spread = 0.78f * (1.0f - p * p * p);
                VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
                VfxMeshBuilder.drawVoidRiftTear(ps, origin, cutEnd, camPos, 0.14f, 0.45f + 0.55f * p, 2.3f, 0.45f, 0.94f, 0.90f, a * (0.28f + 0.35f * p));
                VfxMeshBuilder.endAdditive();
            } else {
                spread = 0.0f;
            }
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            TimeMeshBuilder.drawClockDial(ps, origin.add(0.0, -0.1, 0.0), up, 2.2f * a, timeSec * 1.5f, 0.96f, 0.82f, 0.44f, a * 0.85f);
            TimeMeshBuilder.drawClockHand3D(ps, origin, up, baseYaw + spread, length, 0.48f, 0.14f, 0.96f, 0.82f, 0.42f, a * 0.96f);
            TimeMeshBuilder.drawClockHand3D(ps, origin.add(0.0, 0.08, 0.0), up, baseYaw - spread, length, 0.48f, 0.14f, 0.36f, 0.92f, 0.88f, a * 0.96f);

            if (cur >= snapTick - 0.5f) {
                float ft = Math.max(0.0f, Math.min(1.0f, 1.0f - (cur - snapTick) / 10.0f));
                VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
                VfxMeshBuilder.drawVoidRiftTear(ps, origin, cutEnd, camPos, 0.68f, ft, 2.3f, 1.0f, 0.96f, 0.94f, ft);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 6. ШЕСТЕРНИ СУДЬБЫ
    // -------------------------------------------------------------------------
    private static class FateGearsEffect implements TimeEffect {
        final int vfxId, casterId, maxAge;
        final float radius;
        Vec3 lastBase;
        Vec3 leftPos, rightPos;
        Vec3 launchStartL, launchStartR, clashTarget;
        boolean launched = false;
        int launchAge = 0;
        int age = 0;

        FateGearsEffect(int vfxId, int casterId, Vec3 start, int maxAge, float radius) {
            this.vfxId = vfxId;
            this.casterId = casterId;
            this.lastBase = start.add(0.0, 1.35, 0.0);
            this.leftPos = this.lastBase;
            this.rightPos = this.lastBase;
            this.maxAge = maxAge;
            this.radius = radius;
        }

        void startLaunch(Vec3 target) {
            this.launched = true;
            this.launchAge = 0;
            this.launchStartL = this.leftPos;
            this.launchStartR = this.rightPos;
            this.clashTarget = target;
        }

        @Override
        public boolean tick() {
            age++;
            if (launched) {
                launchAge++;
                return launchAge < 14;
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float env = Math.min(1.0f, (age + pt) / 6.0f);
            Vec3 nL, nR;
            if (!launched) {
                Minecraft mc = Minecraft.getInstance();
                Vec3 fwd = new Vec3(0.0, 0.0, 1.0);
                if (mc.level != null) {
                    Entity ent = mc.level.getEntity(casterId);
                    if (ent != null) {
                        lastBase = ent.getPosition(pt).add(0.0, 1.35, 0.0);
                        Vec3 lk = ent.getViewVector(pt);
                        Vec3 f = new Vec3(lk.x, 0.0, lk.z);
                        if (f.lengthSqr() > 1e-4) fwd = f.normalize();
                    }
                }
                Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                leftPos = lastBase.subtract(right.scale(2.15)).add(fwd.scale(0.35)).add(0.0, Math.sin(timeSec * 3.5) * 0.14, 0.0);
                rightPos = lastBase.add(right.scale(2.15)).add(fwd.scale(0.35)).add(0.0, -Math.sin(timeSec * 3.5) * 0.14, 0.0);
                nL = right;
                nR = right.scale(-1.0);
            } else {
                float p = Math.min(1.0f, (launchAge + pt) / 9.0f);
                float ease = p * p;
                Vec3 midL = launchStartL.lerp(clashTarget, 0.5).add(0.0, 1.8, 0.0);
                Vec3 midR = launchStartR.lerp(clashTarget, 0.5).add(0.0, 1.8, 0.0);
                leftPos = launchStartL.lerp(midL, ease).lerp(midL.lerp(clashTarget, ease), ease);
                rightPos = launchStartR.lerp(midR, ease).lerp(midR.lerp(clashTarget, ease), ease);
                nL = clashTarget.subtract(leftPos);
                if (nL.lengthSqr() < 1e-4) nL = new Vec3(0.0, 1.0, 0.0);
                nR = clashTarget.subtract(rightPos);
                if (nR.lengthSqr() < 1e-4) nR = new Vec3(0.0, 1.0, 0.0);
            }

            float spin = timeSec * (launched ? 14.0f : 4.2f);
            TimeMeshBuilder.drawOrnateGear3D(ps, leftPos, nL, radius * env, radius * 0.66f * env, 0.12f, 12, 5, spin, 0.96f, 0.80f, 0.38f, 0.96f * env);
            TimeMeshBuilder.drawOrnateGear3D(ps, rightPos, nR, radius * env, radius * 0.66f * env, 0.12f, 12, 5, -spin, 0.96f, 0.80f, 0.38f, 0.96f * env);
            TimeMeshBuilder.drawClockDial(ps, leftPos, nL, radius * 0.58f * env, -spin * 0.5f, 0.36f, 0.94f, 0.90f, 0.78f * env);
            TimeMeshBuilder.drawClockDial(ps, rightPos, nR, radius * 0.58f * env, spin * 0.5f, 0.36f, 0.94f, 0.90f, 0.78f * env);
        }
    }

    private static class FateGearsClashEffect implements TimeEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        FateGearsClashEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 38; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.35) * Math.PI;
                double spd = 0.20 + RNG.nextDouble() * 0.42;
                boolean teal = i % 3 == 0;
                VfxEngine.spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.12, Math.sin(th) * Math.cos(phi) * spd),
                        0.15f, 20 + RNG.nextInt(10),
                        teal ? 0.38f : 1.0f, teal ? 0.94f : 0.84f, teal ? 0.90f : 0.40f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 24.0f;
            float a = Math.max(0.0f, 1.0f - t * t);
            TimeMeshBuilder.drawOrnateGear3D(ps, center, new Vec3(0.0, 1.0, 0.0), scale * (0.6f + 0.5f * t), scale * 0.4f, 0.10f, 14, 6, timeSec * 6.0f, 0.98f, 0.82f, 0.42f, a);
            TimeMeshBuilder.drawClockDial(ps, center, new Vec3(0.3, 0.9, -0.2), scale * (0.7f + 0.6f * t), -timeSec * 5.0f, 0.38f, 0.94f, 0.90f, a * 0.85f);
            TimeMeshBuilder.drawShatterShards3D(ps, center, 0.8f, t, 4.7f, 14, a * 0.88f);
        }
    }

    // -------------------------------------------------------------------------
    // 7. РЕКА ВРЕМЕНИ (извилистая 26-бл. 3D-река, плавно обращающая течение!)
    // -------------------------------------------------------------------------
    private static class TimeRiverEffect implements TimeEffect {
        final int vfxId, maxAge;
        final Vec3 origin, fwd, right;
        final Vec3[] centers = new Vec3[39];
        final Vec3[] rights = new Vec3[39];
        boolean reversed = false;
        float scrollOffset = 0.0f;
        int flashTimer = 0;
        int age = 0;

        TimeRiverEffect(int vfxId, Vec3 origin, Vec3 fwd, int maxAge) {
            this.vfxId = vfxId;
            this.origin = origin;
            Vec3 f = new Vec3(fwd.x, 0.0, fwd.z);
            this.fwd = f.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
            this.right = this.fwd.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            this.maxAge = maxAge;

            Minecraft mc = Minecraft.getInstance();
            for (int i = 0; i < centers.length; i++) {
                double frac = (double) i / (centers.length - 1);
                Vec3 raw = TimeSpells.riverCenterPoint(origin, this.fwd, this.right, frac);
                if (mc.level != null) {
                    BlockHitResult hit = mc.level.clip(new ClipContext(
                            new Vec3(raw.x, raw.y + 4.5, raw.z),
                            new Vec3(raw.x, raw.y - 7.0, raw.z),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                    if (hit.getType() != HitResult.Type.MISS) {
                        raw = hit.getLocation();
                    }
                }
                centers[i] = raw;
                Vec3 tang = TimeSpells.riverTangent(this.fwd, this.right, frac);
                rights[i] = tang.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (flashTimer > 0) flashTimer--;
            scrollOffset += reversed ? -0.18f : 0.18f;
            if (age % 2 == 0) {
                int idx = RNG.nextInt(centers.length);
                Vec3 p = centers[idx].add(rights[idx].scale((RNG.nextDouble() - 0.5) * 4.8)).add(0.0, 0.25, 0.0);
                boolean gold = RNG.nextBoolean();
                VfxEngine.spawnEmber(p, new Vec3(0.0, 0.05, 0.0), 0.11f, 18,
                        gold ? 0.98f : 0.36f, gold ? 0.86f : 0.94f, gold ? 0.44f : 0.90f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float cur = age + pt;
            float fadeIn = Math.min(1.0f, cur / 8.0f);
            float fadeOut = cur > maxAge - 14.0f ? Math.max(0.0f, 1.0f - (cur - (maxAge - 14.0f)) / 14.0f) : 1.0f;
            float env = fadeIn * fadeOut;
            float smoothScroll = scrollOffset + (reversed ? -0.18f : 0.18f) * pt;

            TimeMeshBuilder.drawTimeRiverMesh3D(ps, centers, rights, TimeSpells.RIVER_HALF_WIDTH, smoothScroll, 0.92f * env);

            // 3 вращающихся водяных колеса-шестерни вдоль русла (крутятся по течению!)
            float dirSign = reversed ? -1.0f : 1.0f;
            int[] wheelIdx = {6, 19, 32};
            for (int wi : wheelIdx) {
                Vec3 wp = centers[wi].add(0.0, 0.95, 0.0);
                TimeMeshBuilder.drawOrnateGear3D(ps, wp, rights[wi], 1.15f * env, 0.78f * env, 0.08f, 10, 4,
                        timeSec * 3.8f * dirSign + wi, 0.96f, 0.80f, 0.40f, 0.88f * env);
            }
            if (flashTimer > 0) {
                float fa = flashTimer / 14.0f;
                TimeMeshBuilder.drawClockDial(ps, centers[0].add(0.0, 0.22, 0.0), new Vec3(0.0, 1.0, 0.0), 3.6f, -timeSec * 5.0f, 0.40f, 0.96f, 0.92f, fa);
                TimeMeshBuilder.drawClockDial(ps, centers[centers.length - 1].add(0.0, 0.22, 0.0), new Vec3(0.0, 1.0, 0.0), 3.6f, timeSec * 5.0f, 0.40f, 0.96f, 0.92f, fa);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 8. НУЛЕВАЯ СЕКУНДА (Ульта — исполинские 3D-часы над ареной!)
    // -------------------------------------------------------------------------
    private static class ZeroSecondEffect implements TimeEffect {
        final int vfxId, maxAge;
        final Vec3 center;
        final float radius;
        int age = 0;

        ZeroSecondEffect(int vfxId, Vec3 center, int maxAge, float radius) {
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
            float frac = Math.min(1.0f, cur / maxAge);
            float rNow = radius * ease;
            Vec3 up = new Vec3(0.0, 1.0, 0.0);

            // Огромный циферблат на земле и зеркальный циферблат высоко в небе (+11 бл.)
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 0.12, 0.0), up, rNow, 0.0f, 0.98f, 0.84f, 0.44f, 0.86f * ease);
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 11.2, 0.0), up, rNow * 0.85f, 0.0f, 0.36f, 0.94f, 0.90f, 0.82f * ease);

            // 2 гигантские 3D-стрелки, тикающие к 12 часам
            float minAng = -1.5707963f + frac * (float) (Math.PI * 2.0);
            float hourAng = -1.5707963f + frac * (float) (Math.PI * 0.5);
            TimeMeshBuilder.drawClockHand3D(ps, center.add(0.0, 11.0, 0.0), up, minAng, rNow * 0.72f, 0.65f, 0.18f, 0.98f, 0.86f, 0.48f, 0.95f * ease);
            TimeMeshBuilder.drawClockHand3D(ps, center.add(0.0, 10.7, 0.0), up, hourAng, rNow * 0.48f, 0.82f, 0.22f, 0.36f, 0.94f, 0.90f, 0.95f * ease);

            // 3 исполинские замершие шестерни в небе
            TimeMeshBuilder.drawOrnateGear3D(ps, center.add(0.0, 12.6, 0.0), up, rNow * 0.42f, rNow * 0.30f, 0.22f, 16, 6, 0.2f, 0.92f, 0.76f, 0.36f, 0.88f * ease);
            TimeMeshBuilder.drawOrnateGear3D(ps, center.add(rNow * 0.48f, 10.2, 0.0), up, rNow * 0.24f, rNow * 0.16f, 0.18f, 12, 4, -0.4f, 0.82f, 0.66f, 0.32f, 0.82f * ease);
            TimeMeshBuilder.drawOrnateGear3D(ps, center.add(-rNow * 0.48f, 10.2, 0.0), up, rNow * 0.24f, rNow * 0.16f, 0.18f, 12, 4, 0.4f, 0.82f, 0.66f, 0.32f, 0.82f * ease);

            // Едва заметный стеклянный купол границы остановки времени
            TimeMeshBuilder.drawChronoDome3D(ps, center, rNow, 10, 24, 0.18f + frac * 0.55f, 0.34f * ease);
        }
    }

    private static class ZeroSecondEndEffect implements TimeEffect {
        final Vec3 center;
        final float radius;
        int age = 0;

        ZeroSecondEndEffect(Vec3 center, float radius) {
            this.center = center;
            this.radius = radius;
            for (int i = 0; i < 60; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                double spd = 0.45 + RNG.nextDouble() * 0.55;
                boolean teal = i % 2 == 0;
                VfxEngine.spawnEmber(center.add(0.0, 1.5, 0.0),
                        new Vec3(Math.cos(th) * spd, 0.15 + RNG.nextDouble() * 0.45, Math.sin(th) * spd),
                        0.18f, 24 + RNG.nextInt(14),
                        teal ? 0.40f : 1.0f, teal ? 0.96f : 0.88f, teal ? 0.94f : 0.48f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack ps, Vec3 camPos, Quaternionf camRot, float pt, float timeSec) {
            float t = (age + pt) / 28.0f;
            float a = Math.max(0.0f, 1.0f - t * t);
            TimeMeshBuilder.drawClockDial(ps, center.add(0.0, 0.20, 0.0), new Vec3(0.0, 1.0, 0.0),
                    radius * (0.4f + 0.9f * t), t * 3.0f, 1.0f, 0.90f, 0.52f, a);
            TimeMeshBuilder.drawShatterShards3D(ps, center.add(0.0, 2.0, 0.0), radius * 0.55f, t, 9.1f, 36, a * 0.92f);
        }
    }
}
