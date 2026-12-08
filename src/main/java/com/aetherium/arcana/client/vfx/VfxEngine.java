package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ModShaders;
import com.aetherium.arcana.network.VfxPayload;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class VfxEngine {

    private static final List<VfxEffect> EFFECTS = new ArrayList<>();
    private static final List<Ember> EMBERS = new ArrayList<>();
    private static final List<AltarAuraEntry> ALTAR_AURAS = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long clientTickCounter = 0;

    public static void queueAltarAura(BlockPos pos, boolean hasGrimoire, float r, float g, float b) {
        ALTAR_AURAS.add(new AltarAuraEntry(pos, hasGrimoire, r, g, b));
    }

    public static void spawnEmber(Vec3 pos, Vec3 vel, float size, int maxAge, float r, float g, float b) {
        if (EMBERS.size() > 900) return;
        EMBERS.add(new Ember(pos, vel, size, maxAge, r, g, b));
    }

    public static void spawnFromPacket(VfxPayload p) {
        Vec3 pos = new Vec3(p.x(), p.y(), p.z());
        Vec3 dir = new Vec3(p.dx(), p.dy(), p.dz());
        switch (p.vfxType()) {
            case VfxPayload.TYPE_CAST_SIGIL -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SOLAR_LANCE -> EFFECTS.add(new SolarLanceEffect(pos, dir));
            case VfxPayload.TYPE_SOLAR_IMPACT -> EFFECTS.add(new SolarImpactEffect(pos, p.scale()));
            case VfxPayload.TYPE_INFERNO_VORTEX -> EFFECTS.add(new InfernoVortexEffect(pos));
            case VfxPayload.TYPE_ALTAR_RITUAL -> EFFECTS.add(new AltarRitualEffect(pos, p.scale()));
            case VfxPayload.TYPE_PHOENIX_FAN -> EFFECTS.add(new PhoenixFanEffect(pos, dir));
            case VfxPayload.TYPE_SUPERNOVA_RING -> EFFECTS.add(new SupernovaRingEffect(pos));
            case VfxPayload.TYPE_BLAZING_DASH -> EFFECTS.add(new BlazingDashEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_FIRE_PILLAR -> EFFECTS.add(new FirePillarEffect(pos));
            case VfxPayload.TYPE_METEOR_CALL -> EFFECTS.add(new MeteorCallEffect(pos, dir));
            case VfxPayload.TYPE_METEOR_IMPACT -> EFFECTS.add(new MeteorImpactEffect(pos, p.scale()));
            case VfxPayload.TYPE_SOLAR_CROWN_AURA -> EFFECTS.add(new SolarCrownEffect((int) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_SOLAR_BEAM -> EFFECTS.add(new SolarBeamEffect(pos, dir));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) return;
        clientTickCounter++;

        Iterator<VfxEffect> eit = EFFECTS.iterator();
        while (eit.hasNext()) {
            if (!eit.next().tick()) {
                eit.remove();
            }
        }

        Iterator<Ember> pit = EMBERS.iterator();
        while (pit.hasNext()) {
            if (!pit.next().tick()) {
                pit.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ModShaders.FIRE_PLASMA == null || ModShaders.MAGIC_RING == null || ModShaders.EMBER_GLOW == null) {
            ALTAR_AURAS.clear();
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float timeSec = (clientTickCounter + partialTick) / 20.0f;
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        Quaternionf camRot = new Quaternionf(camera.rotation());

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        // 1. Ауры Алтарей
        if (!ALTAR_AURAS.isEmpty()) {
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (AltarAuraEntry aura : ALTAR_AURAS) {
                Vec3 base = new Vec3(aura.pos.getX() + 0.5, aura.pos.getY() + 0.85, aura.pos.getZ() + 0.5);
                float baseRadius = aura.hasGrimoire ? 1.25f : 0.82f;
                float alpha = aura.hasGrimoire ? 0.92f : 0.45f;
                VfxMeshBuilder.drawMagicRing(poseStack, base, new Vec3(0, 1, 0), baseRadius,
                        timeSec * 0.7f, aura.r, aura.g, aura.b, alpha);
                if (aura.hasGrimoire) {
                    VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.52, 0), new Vec3(0, 1, 0), 0.72f,
                            -timeSec * 1.4f, 1.0f, 0.78f, 0.25f, 0.78f);
                }
            }
            VfxMeshBuilder.endAdditive();
            ALTAR_AURAS.clear();
        }

        // 2. Все активные потоковые эффекты заклинаний
        for (VfxEffect effect : EFFECTS) {
            effect.render(poseStack, camPos, partialTick, timeSec);
        }

        // 3. Потоковые светящиеся искры (Ember Stream)
        if (!EMBERS.isEmpty()) {
            VfxMeshBuilder.beginAdditive(ModShaders.EMBER_GLOW);
            Matrix4f mat = poseStack.last().pose();
            BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (Ember e : EMBERS) {
                float life = (e.age + partialTick) / e.maxAge;
                float fade = Math.max(0f, 1f - life * life);
                Vec3 pos = e.prevPos.lerp(e.pos, partialTick);
                VfxMeshBuilder.addBillboardQuad(bb, mat, pos, camRot, e.size * (0.4f + 0.6f * fade),
                        e.r, e.g, e.b, fade);
            }
            VfxMeshBuilder.flush(bb);
            VfxMeshBuilder.endAdditive();
        }

        poseStack.popPose();
    }

    // -------------------------------------------------------------------------
    // Вспомогательные структуры
    // -------------------------------------------------------------------------

    private record AltarAuraEntry(BlockPos pos, boolean hasGrimoire, float r, float g, float b) {}

    private static class Ember {
        Vec3 prevPos;
        Vec3 pos;
        Vec3 vel;
        float size;
        int age = 0;
        int maxAge;
        float r, g, b;

        Ember(Vec3 pos, Vec3 vel, float size, int maxAge, float r, float g, float b) {
            this.prevPos = pos;
            this.pos = pos;
            this.vel = vel;
            this.size = size;
            this.maxAge = maxAge;
            this.r = r;
            this.g = g;
            this.b = b;
        }

        boolean tick() {
            prevPos = pos;
            double curlX = Math.sin(pos.y * 3.1 + age * 0.4) * 0.012;
            double curlZ = Math.cos(pos.x * 3.1 + age * 0.4) * 0.012;
            vel = vel.scale(0.95).add(curlX, 0.008, curlZ);
            pos = pos.add(vel);
            age++;
            return age < maxAge;
        }
    }

    private interface VfxEffect {
        boolean tick();
        void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec);
    }

    // -------------------------------------------------------------------------
    // 1. Руническая печать каста
    // -------------------------------------------------------------------------
    private static class CastSigilEffect implements VfxEffect {
        final Vec3 origin;
        final Vec3 normal;
        final float maxScale;
        int age = 0;
        final int maxAge = 20;

        CastSigilEffect(Vec3 origin, Vec3 normal, float scale) {
            this.origin = origin;
            this.normal = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
            this.maxScale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float easeOut = 1f - (1f - t) * (1f - t);
            float alpha = (float) Math.sin(t * Math.PI) * 1.15f;
            float radius = (0.35f + 0.95f * easeOut) * maxScale;

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.5f, 1.0f, 0.55f, 0.12f, Math.min(1f, alpha));
            VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.65f,
                    -t * 4.2f, 1.0f, 0.9f, 0.45f, Math.min(1f, alpha * 0.85f));
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 2. Солнечное Копьё
    // -------------------------------------------------------------------------
    private static class SolarLanceEffect implements VfxEffect {
        Vec3 prevPos;
        Vec3 pos;
        final Vec3 vel;
        final Vec3 uAxis;
        final Vec3 vAxis;
        final List<Vec3> centerTrail = new ArrayList<>();
        final List<Vec3> spiralTrailA = new ArrayList<>();
        final List<Vec3> spiralTrailB = new ArrayList<>();
        int age = 0;
        final int maxAge = 46;

        SolarLanceEffect(Vec3 start, Vec3 velocity) {
            this.prevPos = start;
            this.pos = start;
            this.vel = velocity;
            Vec3 dir = velocity.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.uAxis = dir.cross(ref).normalize();
            this.vAxis = dir.cross(uAxis).normalize();
            centerTrail.add(start);
            spiralTrailA.add(start);
            spiralTrailB.add(start);
        }

        @Override
        public boolean tick() {
            prevPos = pos;
            pos = pos.add(vel);
            age++;

            for (int sub = 1; sub <= 3; sub++) {
                double f = sub / 3.0;
                Vec3 p = prevPos.lerp(pos, f);
                double angle = (age + f) * 1.45;
                double rad = 0.28;
                Vec3 offset = uAxis.scale(Math.cos(angle) * rad).add(vAxis.scale(Math.sin(angle) * rad));

                centerTrail.add(p);
                spiralTrailA.add(p.add(offset));
                spiralTrailB.add(p.subtract(offset));
            }
            while (centerTrail.size() > 36) centerTrail.remove(0);
            while (spiralTrailA.size() > 32) spiralTrailA.remove(0);
            while (spiralTrailB.size() > 32) spiralTrailB.remove(0);

            for (int i = 0; i < 3; i++) {
                Vec3 spread = new Vec3((RNG.nextDouble() - 0.5) * 0.16,
                        (RNG.nextDouble() - 0.5) * 0.16,
                        (RNG.nextDouble() - 0.5) * 0.16);
                spawnEmber(pos, spread, 0.11f + RNG.nextFloat() * 0.08f, 12 + RNG.nextInt(10),
                        1.0f, 0.65f, 0.18f);
            }

            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) {
                return false;
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 interp = prevPos.lerp(pos, partialTick);

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawRibbon(poseStack, centerTrail, camPos, 0.26f, 1.0f, 0.72f, 0.22f, 0.95f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailA, camPos, 0.14f, 1.0f, 0.45f, 0.08f, 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailB, camPos, 0.14f, 1.0f, 0.90f, 0.40f, 0.85f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.34f, 10, 14, -timeSec * 2.5f, 1.0f, 0.95f, 0.7f, 1.0f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.56f, 10, 14, timeSec * 1.8f, 1.0f, 0.42f, 0.06f, 0.65f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 3. Объёмный взрыв Солнечного Копья
    // -------------------------------------------------------------------------
    private static class SolarImpactEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;
        final int maxAge = 26;

        SolarImpactEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 42; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                double phi = (RNG.nextDouble() - 0.3) * Math.PI;
                double spd = 0.20 + RNG.nextDouble() * 0.42;
                Vec3 v = new Vec3(Math.cos(th) * Math.cos(phi) * spd,
                        Math.sin(phi) * spd + 0.12,
                        Math.sin(th) * Math.cos(phi) * spd);
                spawnEmber(center, v, 0.14f + RNG.nextFloat() * 0.12f, 18 + RNG.nextInt(18),
                        1.0f, 0.55f + RNG.nextFloat() * 0.35f, 0.12f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float ease = 1f - (float) Math.pow(1f - t, 3.0);
            float alpha = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.5f + 2.8f * ease) * scale,
                    12, 18, timeSec * 2.2f, 1.0f, 0.48f, 0.08f, alpha * 0.9f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.35f + 1.7f * ease) * scale,
                    10, 14, -timeSec * 3.0f, 1.0f, 0.95f, 0.65f, alpha);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            float ringRad = (0.6f + 3.6f * ease) * scale;
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), ringRad,
                    t * 3.0f, 1.0f, 0.60f, 0.15f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.4, 0.85, 0.3), ringRad * 0.82f,
                    -t * 4.5f, 1.0f, 0.85f, 0.35f, alpha * 0.75f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 4. Вихрь Инферно
    // -------------------------------------------------------------------------
    private static class InfernoVortexEffect implements VfxEffect {
        final Vec3 base;
        int age = 0;
        final int maxAge = 84;

        InfernoVortexEffect(Vec3 base) {
            this.base = base;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 12) {
                for (int i = 0; i < 4; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double rad = 0.6 + RNG.nextDouble() * 2.2;
                    Vec3 p = base.add(Math.cos(ang) * rad, RNG.nextDouble() * 1.2, Math.sin(ang) * rad);
                    Vec3 tang = new Vec3(-Math.sin(ang) * 0.25, 0.24 + RNG.nextDouble() * 0.18, Math.cos(ang) * 0.25);
                    spawnEmber(p, tang, 0.14f + RNG.nextFloat() * 0.10f, 20 + RNG.nextInt(16),
                            1.0f, 0.55f + RNG.nextFloat() * 0.35f, 0.10f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float fadeIn = Math.min(1f, (age + partialTick) / 10f);
            float fadeOut = Math.min(1f, (maxAge - (age + partialTick)) / 14f);
            float env = Math.max(0f, Math.min(fadeIn, fadeOut));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 4.4f * env,
                    timeSec * 1.6f, 1.0f, 0.45f, 0.08f, env * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.25, 0), new Vec3(0, 1, 0), 2.8f * env,
                    -timeSec * 2.8f, 1.0f, 0.85f, 0.35f, env * 0.85f);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 6.2f * env, 0), new Vec3(0, 1, 0), 3.3f * env,
                    timeSec * 2.2f, 1.0f, 0.52f, 0.10f, env * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.8f * env, 0.55f, 2.75f, timeSec,
                    1.0f, 0.46f, 0.08f, env * 0.72f);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.2f * env, 0.28f, 1.35f, -timeSec * 1.4f,
                    1.0f, 0.92f, 0.55f, env * 0.68f);

            int ribbonCount = 6;
            for (int rIdx = 0; rIdx < ribbonCount; rIdx++) {
                List<Vec3> pts = new ArrayList<>(26);
                double phaseOffset = (Math.PI * 2.0 * rIdx) / ribbonCount + timeSec * 4.2;
                for (int s = 0; s <= 24; s++) {
                    float f = s / 24.0f;
                    double h = f * 7.2 * env;
                    double rad = (0.75 + 2.65 * Math.pow(f, 1.35)) * env;
                    double ang = phaseOffset + f * 6.8;
                    double swayX = Math.sin(timeSec * 3.0 + f * 3.5) * 0.32 * f;
                    double swayZ = Math.cos(timeSec * 2.6 + f * 3.5) * 0.32 * f;
                    pts.add(new Vec3(base.x + swayX + Math.cos(ang) * rad, base.y + h,
                            base.z + swayZ + Math.sin(ang) * rad));
                }
                boolean hot = (rIdx % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, hot ? 0.34f : 0.24f,
                        1.0f, hot ? 0.75f : 0.38f, hot ? 0.25f : 0.06f, env * 0.82f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 5. Ритуал Алтаря
    // -------------------------------------------------------------------------
    private static class AltarRitualEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;
        final int maxAge = 44;

        AltarRitualEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 36; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                double spd = 0.08 + RNG.nextDouble() * 0.16;
                spawnEmber(center.add(Math.cos(ang) * 0.4, 0, Math.sin(ang) * 0.4),
                        new Vec3(Math.cos(ang) * spd, 0.14 + RNG.nextDouble() * 0.18, Math.sin(ang) * spd),
                        0.13f, 24 + RNG.nextInt(16), 1.0f, 0.72f, 0.20f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float alpha = (float) Math.sin(t * Math.PI);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.2 + t * 2.4, 0), new Vec3(0, 1, 0),
                    (1.2f + 1.8f * t) * scale, timeSec * 3.5f, 1.0f, 0.65f, 0.15f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.8f + 2.4f * t) * scale, -timeSec * 4.5f, 1.0f, 0.92f, 0.50f, alpha * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawVortexFunnel(poseStack, center.add(0, -0.35, 0), 3.6f * scale,
                    0.35f * scale, 1.15f * scale, timeSec * 1.5f, 1.0f, 0.62f, 0.16f, alpha * 0.75f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center.add(0, 0.35, 0), (0.35f + 0.55f * alpha) * scale,
                    10, 14, timeSec * 2.0f, 1.0f, 0.92f, 0.55f, alpha * 0.9f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 6. ВЕЕР ФЕНИКСА (5 летящих огненных полумесяцев с потоковыми лентами)
    // -------------------------------------------------------------------------
    private static class PhoenixFanEffect implements VfxEffect {
        final Vec3 origin;
        final List<Vec3> dirs = new ArrayList<>();
        final List<List<Vec3>> trails = new ArrayList<>();
        int age = 0;
        final int maxAge = 18;
        final double speed = 1.15;

        PhoenixFanEffect(Vec3 origin, Vec3 look) {
            this.origin = origin;
            Vec3 fwd = look.normalize();
            Vec3 right = fwd.cross(new Vec3(0, 1, 0));
            if (right.lengthSqr() < 1e-4) right = new Vec3(1, 0, 0);
            else right = right.normalize();

            double[] angles = {-0.52, -0.26, 0.0, 0.26, 0.52};
            for (double a : angles) {
                Vec3 d = fwd.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize();
                dirs.add(d);
                List<Vec3> tr = new ArrayList<>();
                tr.add(origin);
                trails.add(tr);
            }
        }

        @Override
        public boolean tick() {
            age++;
            for (int i = 0; i < dirs.size(); i++) {
                Vec3 tip = origin.add(dirs.get(i).scale(age * speed));
                List<Vec3> tr = trails.get(i);
                tr.add(tip);
                while (tr.size() > 14) tr.remove(0);

                if (age < maxAge - 3) {
                    spawnEmber(tip, new Vec3((RNG.nextDouble() - 0.5) * 0.14, 0.06 + RNG.nextDouble() * 0.08,
                                    (RNG.nextDouble() - 0.5) * 0.14),
                            0.12f, 14 + RNG.nextInt(10), 1.0f, 0.65f, 0.15f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float fade = Math.max(0f, 1f - t * t);
            double curDist = (age + partialTick) * speed;

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            for (int i = 0; i < dirs.size(); i++) {
                Vec3 d = dirs.get(i);
                Vec3 tip = origin.add(d.scale(curDist));
                // Яркий золотой клинок + внешняя огненная оболочка
                VfxMeshBuilder.drawCrescentBlade(poseStack, tip, d, 0.95f + 0.55f * t, 0.72f,
                        1.0f, 0.52f, 0.08f, fade * 0.95f);
                VfxMeshBuilder.drawCrescentBlade(poseStack, tip.add(0, 0.05, 0), d, 0.72f + 0.38f * t, 0.42f,
                        1.0f, 0.95f, 0.55f, fade);
                VfxMeshBuilder.drawRibbon(poseStack, trails.get(i), camPos, 0.18f,
                        1.0f, 0.68f, 0.18f, fade * 0.78f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 7. КОЛЬЦО СВЕРХНОВОЙ (ударный купол + 3 рунических кольца + 8 лучей-лент)
    // -------------------------------------------------------------------------
    private static class SupernovaRingEffect implements VfxEffect {
        final Vec3 center;
        int age = 0;
        final int maxAge = 28;

        SupernovaRingEffect(Vec3 center) {
            this.center = center;
            for (int i = 0; i < 65; i++) {
                double ang = (Math.PI * 2.0 * i) / 65.0 + RNG.nextDouble() * 0.1;
                double spd = 0.32 + RNG.nextDouble() * 0.36;
                spawnEmber(center.add(Math.cos(ang) * 0.7, 0.25, Math.sin(ang) * 0.7),
                        new Vec3(Math.cos(ang) * spd, 0.08 + RNG.nextDouble() * 0.22, Math.sin(ang) * spd),
                        0.15f + RNG.nextFloat() * 0.10f, 20 + RNG.nextInt(16),
                        1.0f, 0.62f + RNG.nextFloat() * 0.32f, 0.14f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float ease = 1f - (float) Math.pow(1f - t, 3.0);
            float alpha = Math.max(0f, 1f - t * t);
            float radius = 0.8f + 7.4f * ease;

            // Тройная руническая волна по земле
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), radius,
                    t * 2.4f, 1.0f, 0.50f, 0.08f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.28, 0), new Vec3(0, 1, 0), radius * 0.78f,
                    -t * 3.8f, 1.0f, 0.90f, 0.42f, alpha * 0.88f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.75 + t * 1.4, 0), new Vec3(0, 1, 0), radius * 0.55f,
                    t * 4.5f, 1.0f, 0.70f, 0.20f, alpha * 0.65f);
            VfxMeshBuilder.endAdditive();

            // Расширяющийся купол ударной волны + 8 радиальных огненных хвостов
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, radius * 0.92f, 0.45f,
                    -timeSec * 3.0f, 1.0f, 0.58f, 0.12f, alpha * 0.72f);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, radius * 0.64f, 0.35f,
                    timeSec * 4.0f, 1.0f, 0.95f, 0.60f, alpha * 0.80f);

            for (int i = 0; i < 8; i++) {
                double baseAng = (Math.PI * 2.0 * i) / 8.0 + t * 1.2;
                List<Vec3> pts = new ArrayList<>(10);
                for (int s = 0; s < 10; s++) {
                    float f = s / 9.0f;
                    double r = (0.35 + f * radius * 0.95);
                    double ang = baseAng + f * 0.55;
                    double y = Math.sin(f * Math.PI) * 0.85;
                    pts.add(center.add(Math.cos(ang) * r, y, Math.sin(ang) * r));
                }
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.26f, 1.0f, 0.75f, 0.22f, alpha * 0.75f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 8. ОГНЕННЫЙ РЫВОК (двойная спиральная лента за игроком + рунические врата)
    // -------------------------------------------------------------------------
    private static class BlazingDashEffect implements VfxEffect {
        final int entityId;
        final int activeDuration;
        final List<Vec3> coreTrail = new ArrayList<>();
        final List<Vec3> helixA = new ArrayList<>();
        final List<Vec3> helixB = new ArrayList<>();
        final List<GateRing> gates = new ArrayList<>();
        Vec3 lastPos;
        int age = 0;
        final int totalLife;

        private record GateRing(Vec3 pos, Vec3 normal, int spawnAge) {}

        BlazingDashEffect(int entityId, int activeDuration, Vec3 startPos) {
            this.entityId = entityId;
            this.activeDuration = activeDuration;
            this.totalLife = activeDuration + 18;
            this.lastPos = startPos;
            coreTrail.add(startPos);
            helixA.add(startPos);
            helixB.add(startPos);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (age <= activeDuration && mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    Vec3 cur = ent.position().add(0, 0.9, 0);
                    Vec3 move = cur.subtract(lastPos);
                    Vec3 dir = move.lengthSqr() > 1e-4 ? move.normalize() : ent.getLookAngle().normalize();
                    Vec3 ref = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    Vec3 u = dir.cross(ref).normalize();
                    Vec3 v = dir.cross(u).normalize();

                    for (int sub = 1; sub <= 2; sub++) {
                        double f = sub / 2.0;
                        Vec3 p = lastPos.lerp(cur, f);
                        double ang = (age + f) * 1.7;
                        Vec3 off = u.scale(Math.cos(ang) * 0.55).add(v.scale(Math.sin(ang) * 0.55));
                        coreTrail.add(p);
                        helixA.add(p.add(off));
                        helixB.add(p.subtract(off));
                    }
                    if (age % 3 == 1) {
                        gates.add(new GateRing(cur, dir, age));
                    }
                    for (int i = 0; i < 4; i++) {
                        spawnEmber(cur, new Vec3((RNG.nextDouble() - 0.5) * 0.2, (RNG.nextDouble() - 0.3) * 0.16,
                                        (RNG.nextDouble() - 0.5) * 0.2),
                                0.14f, 16 + RNG.nextInt(12), 1.0f, 0.72f, 0.18f);
                    }
                    lastPos = cur;
                }
            }
            while (coreTrail.size() > 30) coreTrail.remove(0);
            while (helixA.size() > 30) helixA.remove(0);
            while (helixB.size() > 30) helixB.remove(0);
            return age < totalLife;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float fade = age <= activeDuration ? 1.0f : Math.max(0f, 1f - ((age - activeDuration + partialTick) / 18.0f));

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawRibbon(poseStack, coreTrail, camPos, 0.42f, 1.0f, 0.78f, 0.25f, fade * 0.90f);
            VfxMeshBuilder.drawRibbon(poseStack, helixA, camPos, 0.20f, 1.0f, 0.45f, 0.08f, fade * 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, helixB, camPos, 0.20f, 1.0f, 0.94f, 0.50f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            if (!gates.isEmpty()) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                for (GateRing g : gates) {
                    float gAge = (age - g.spawnAge + partialTick) / 18.0f;
                    if (gAge >= 0f && gAge < 1f) {
                        float ga = (float) Math.sin(gAge * Math.PI);
                        VfxMeshBuilder.drawMagicRing(poseStack, g.pos, g.normal, 0.85f + gAge * 0.75f,
                                timeSec * 4.0f, 1.0f, 0.65f, 0.15f, ga * 0.85f);
                    }
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 9. СТОЛП ГЕЕННЫ (телеграф-печать -> мощная извергающаяся колонна плазмы)
    // -------------------------------------------------------------------------
    private static class FirePillarEffect implements VfxEffect {
        final Vec3 base;
        int age = 0;
        final int eruptTick = 8;
        final int maxAge = 34;

        FirePillarEffect(Vec3 base) {
            this.base = base;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < eruptTick) {
                for (int i = 0; i < 2; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double rad = 0.5 + RNG.nextDouble() * 1.2;
                    spawnEmber(base.add(Math.cos(ang) * rad, 0.15, Math.sin(ang) * rad),
                            new Vec3(0, 0.15, 0), 0.11f, 12, 1.0f, 0.55f, 0.12f);
                }
            } else if (age < maxAge - 6) {
                for (int i = 0; i < 5; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double rad = 0.3 + RNG.nextDouble() * 1.4;
                    spawnEmber(base.add(Math.cos(ang) * rad, RNG.nextDouble() * 2.5, Math.sin(ang) * rad),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.12, 0.38 + RNG.nextDouble() * 0.32, (RNG.nextDouble() - 0.5) * 0.12),
                            0.14f + RNG.nextFloat() * 0.08f, 18 + RNG.nextInt(12),
                            1.0f, 0.68f + RNG.nextFloat() * 0.25f, 0.15f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float ringFade = cur < eruptTick
                    ? Math.min(1f, cur / 4f)
                    : Math.max(0f, 1f - (cur - eruptTick) / (maxAge - eruptTick));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 2.15f,
                    timeSec * 3.2f, 1.0f, 0.48f, 0.08f, ringFade);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.22, 0), new Vec3(0, 1, 0), 1.35f,
                    -timeSec * 4.8f, 1.0f, 0.90f, 0.42f, ringFade * 0.85f);
            VfxMeshBuilder.endAdditive();

            if (cur >= eruptTick) {
                float p = (cur - eruptTick) / (maxAge - eruptTick);
                float rise = Math.min(1f, (cur - eruptTick) / 3.5f);
                float fade = Math.max(0f, 1f - p * p);
                float height = 8.6f * rise;

                VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, base, height, 1.35f * (0.7f + 0.3f * fade),
                        timeSec, 1.0f, 0.48f, 0.08f, fade * 0.82f);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, base, height * 0.94f, 0.68f * (0.7f + 0.3f * fade),
                        -timeSec * 1.4f, 1.0f, 0.95f, 0.60f, fade * 0.95f);

                // 3 быстрые восходящие ленты вокруг колонны
                for (int rIdx = 0; rIdx < 3; rIdx++) {
                    List<Vec3> pts = new ArrayList<>(16);
                    double off = (Math.PI * 2.0 * rIdx) / 3.0 + timeSec * 7.0;
                    for (int s = 0; s <= 15; s++) {
                        float f = s / 15.0f;
                        double ang = off + f * 5.2;
                        double rad = 1.45 * (1.0 - f * 0.2);
                        pts.add(base.add(Math.cos(ang) * rad, f * height, Math.sin(ang) * rad));
                    }
                    VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.24f, 1.0f, 0.78f, 0.22f, fade * 0.85f);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, height * 0.85, 0), new Vec3(0, 1, 0),
                        1.85f * rise, timeSec * 4.0f, 1.0f, 0.70f, 0.18f, fade * 0.7f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // -------------------------------------------------------------------------
    // 10. ПРИЗЫВ МЕТЕОРА (гигантская мишень + падающее ядро с 5 лентами)
    // -------------------------------------------------------------------------
    private static class MeteorCallEffect implements VfxEffect {
        final Vec3 target;
        final Vec3 start;
        final List<List<Vec3>> cometTrails = new ArrayList<>();
        int age = 0;
        final int fallTicks = 22;

        MeteorCallEffect(Vec3 target, Vec3 skyOffset) {
            this.target = target;
            this.start = target.add(skyOffset);
            for (int i = 0; i < 5; i++) {
                List<Vec3> l = new ArrayList<>();
                l.add(start);
                cometTrails.add(l);
            }
        }

        @Override
        public boolean tick() {
            age++;
            float t = Math.min(1f, (float) age / fallTicks);
            // Ускорение падения (t^1.45)
            double eased = Math.pow(t, 1.45);
            Vec3 cur = start.lerp(target, eased);

            for (int i = 0; i < 5; i++) {
                double ang = age * 0.75 + (Math.PI * 2.0 * i) / 5.0;
                double rad = (i == 0) ? 0.0 : 1.05;
                Vec3 pt = cur.add(Math.cos(ang) * rad, Math.sin(ang) * rad * 0.4, Math.sin(ang) * rad);
                List<Vec3> tr = cometTrails.get(i);
                tr.add(pt);
                while (tr.size() > 20) tr.remove(0);
            }

            for (int i = 0; i < 6; i++) {
                spawnEmber(cur.add((RNG.nextDouble() - 0.5) * 2.0, (RNG.nextDouble() - 0.5) * 2.0, (RNG.nextDouble() - 0.5) * 2.0),
                        new Vec3((RNG.nextDouble() - 0.5) * 0.25, 0.15 + RNG.nextDouble() * 0.25, (RNG.nextDouble() - 0.5) * 0.25),
                        0.22f + RNG.nextFloat() * 0.12f, 16 + RNG.nextInt(12), 1.0f, 0.58f, 0.12f);
            }
            return age < fallTicks;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = Math.min(1f, (age + partialTick) / fallTicks);
            double eased = Math.pow(t, 1.45);
            Vec3 cur = start.lerp(target, eased);

            // Огромная пульсирующая печать цели на земле
            float pulse = 0.85f + 0.15f * (float) Math.sin(timeSec * 14.0);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.1, 0), new Vec3(0, 1, 0), 6.2f * (0.4f + 0.6f * t),
                    timeSec * 2.0f, 1.0f, 0.35f, 0.06f, 0.92f * pulse);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.25, 0), new Vec3(0, 1, 0), 3.9f * (1.2f - 0.35f * t),
                    -timeSec * 3.8f, 1.0f, 0.88f, 0.38f, 0.88f);
            VfxMeshBuilder.endAdditive();

            // Пылающий шар метеора + 5 густых хвостов плазмы
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            for (int i = 0; i < cometTrails.size(); i++) {
                float w = (i == 0) ? 0.95f : 0.42f;
                VfxMeshBuilder.drawRibbon(poseStack, cometTrails.get(i), camPos, w,
                        1.0f, i % 2 == 0 ? 0.68f : 0.36f, i % 2 == 0 ? 0.18f : 0.05f, 0.88f);
            }
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 1.55f, 12, 18, timeSec * 3.0f, 1.0f, 0.42f, 0.06f, 0.90f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 1.05f, 10, 14, -timeSec * 4.2f, 1.0f, 0.96f, 0.68f, 1.0f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 11. УДАР МЕТЕОРА (колоссальная сверхновая + 3 ударных кольца + выжженная печать)
    // -------------------------------------------------------------------------
    private static class MeteorImpactEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;
        final int maxAge = 46;

        MeteorImpactEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 95; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0;
                double phi = (RNG.nextDouble() * 0.85) * Math.PI * 0.5;
                double spd = 0.25 + RNG.nextDouble() * 0.65;
                spawnEmber(center.add(0, 0.4, 0),
                        new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.18, Math.sin(th) * Math.cos(phi) * spd),
                        0.18f + RNG.nextFloat() * 0.16f, 24 + RNG.nextInt(26),
                        1.0f, 0.48f + RNG.nextFloat() * 0.45f, 0.10f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10) {
                for (int i = 0; i < 3; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double rad = RNG.nextDouble() * 4.8;
                    spawnEmber(center.add(Math.cos(ang) * rad, 0.15, Math.sin(ang) * rad),
                            new Vec3(0, 0.18 + RNG.nextDouble() * 0.14, 0), 0.14f, 18, 1.0f, 0.60f, 0.12f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float ease = 1f - (float) Math.pow(1f - t, 3.2);
            float alpha = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, (1.2f + 4.4f * ease) * scale, 0.72f,
                    -timeSec * 2.5f, 1.0f, 0.44f, 0.06f, alpha * 0.88f);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, (0.8f + 2.8f * ease) * scale, 0.85f,
                    timeSec * 3.5f, 1.0f, 0.95f, 0.62f, alpha * 0.95f);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, center, (2.0f + 7.5f * ease), 1.6f * (1f - t * 0.5f),
                    timeSec * 1.4f, 1.0f, 0.68f, 0.18f, alpha * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            float ringRad = (1.0f + 4.5f * ease) * scale;
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0), ringRad,
                    t * 2.5f, 1.0f, 0.48f, 0.08f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.45, 0), new Vec3(0.32, 0.9, -0.28), ringRad * 0.85f,
                    -t * 4.0f, 1.0f, 0.86f, 0.36f, alpha * 0.82f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.45, 0), new Vec3(-0.32, 0.9, 0.28), ringRad * 0.72f,
                    t * 5.0f, 1.0f, 0.65f, 0.16f, alpha * 0.72f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 12. КОРОНА СОЛНЦА (нимб + 4 орбитальных плазменных солнца со шлейфами)
    // -------------------------------------------------------------------------
    private static class SolarCrownEffect implements VfxEffect {
        final int entityId;
        final int maxAge;
        final List<List<Vec3>> orbTrails = new ArrayList<>();
        int age = 0;

        SolarCrownEffect(int entityId, int duration) {
            this.entityId = entityId;
            this.maxAge = duration;
            for (int i = 0; i < 4; i++) {
                orbTrails.add(new ArrayList<>());
            }
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return false;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return false;

            Vec3 center = ent.position().add(0, 1.35, 0);
            for (int i = 0; i < 4; i++) {
                double ang = (age / 20.0) * 2.4 + (i * Math.PI * 0.5);
                Vec3 orbPos = center.add(Math.cos(ang) * 1.45, 0.35 + Math.sin(age * 0.15 + i) * 0.22, Math.sin(ang) * 1.45);
                List<Vec3> tr = orbTrails.get(i);
                tr.add(orbPos);
                while (tr.size() > 14) tr.remove(0);

                if (age % 3 == 0 && i == (age / 3) % 4) {
                    spawnEmber(orbPos, new Vec3(0, 0.04, 0), 0.09f, 10, 1.0f, 0.85f, 0.30f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return;

            float fadeIn = Math.min(1f, (age + partialTick) / 10f);
            float fadeOut = Math.min(1f, (maxAge - (age + partialTick)) / 14f);
            float env = Math.max(0f, Math.min(fadeIn, fadeOut));

            Vec3 center = ent.getPosition(partialTick).add(0, 1.35, 0);

            // Тонкий солнечный рунический нимб вокруг мага
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.35, 0), new Vec3(0, 1, 0), 1.52f * env,
                    timeSec * 1.8f, 1.0f, 0.72f, 0.18f, env * 0.65f);
            VfxMeshBuilder.endAdditive();

            // 4 орбитальных мини-солнца и их золотые ленты
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            double curT = (age + partialTick) / 20.0;
            for (int i = 0; i < 4; i++) {
                double ang = curT * 2.4 + (i * Math.PI * 0.5);
                Vec3 orbPos = center.add(Math.cos(ang) * 1.45,
                        0.35 + Math.sin((age + partialTick) * 0.15 + i) * 0.22,
                        Math.sin(ang) * 1.45);
                VfxMeshBuilder.drawRibbon(poseStack, orbTrails.get(i), camPos, 0.11f,
                        1.0f, 0.75f, 0.22f, env * 0.72f);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, orbPos, 0.21f * env, 8, 12, timeSec * 3.0f + i,
                        1.0f, 0.96f, 0.65f, env);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, orbPos, 0.34f * env, 8, 12, -timeSec * 2.0f + i,
                        1.0f, 0.52f, 0.08f, env * 0.55f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // 13. ЛУЧ КОРОНЫ СОЛНЦА (объёмный плазменный луч от орба к цели)
    // -------------------------------------------------------------------------
    private static class SolarBeamEffect implements VfxEffect {
        final Vec3 start;
        final Vec3 end;
        int age = 0;
        final int maxAge = 12;

        SolarBeamEffect(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
            for (int i = 0; i < 16; i++) {
                Vec3 v = new Vec3((RNG.nextDouble() - 0.5) * 0.25, (RNG.nextDouble() - 0.3) * 0.25, (RNG.nextDouble() - 0.5) * 0.25);
                spawnEmber(end, v, 0.12f, 14, 1.0f, 0.80f, 0.25f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.22f * fade, 1.0f, 0.55f, 0.10f, fade * 0.9f);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.10f * fade, 1.0f, 0.98f, 0.78f, fade);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, end, 0.45f + 0.55f * t, 8, 12, timeSec * 4.0f,
                    1.0f, 0.85f, 0.35f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, end, end.subtract(start), 0.45f + 0.65f * t,
                    timeSec * 6.0f, 1.0f, 0.78f, 0.25f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }
}
