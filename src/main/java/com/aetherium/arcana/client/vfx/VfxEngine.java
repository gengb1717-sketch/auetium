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
        if (EMBERS.size() > 600) return;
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

        // 1. Ауры Алтарей (рунические круги и потоковые ленты)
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

        // 3. Потоковые светящиеся искры (Ember Stream) одним батчем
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
            // Лёгкая процедурная турбулентность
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
    // ЭФФЕКТ 1: Руническая печать каста перед игроком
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
    // ЭФФЕКТ 2: Солнечное Копьё (плазменное ядро + двойная спиральная лента)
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

            // Потоковая генерация 3 точек за тик для идеальной плавности спиралей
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

            // Поток горячих искр за снарядом
            for (int i = 0; i < 3; i++) {
                Vec3 spread = new Vec3((RNG.nextDouble() - 0.5) * 0.16,
                        (RNG.nextDouble() - 0.5) * 0.16,
                        (RNG.nextDouble() - 0.5) * 0.16);
                spawnEmber(pos, spread, 0.11f + RNG.nextFloat() * 0.08f, 12 + RNG.nextInt(10),
                        1.0f, 0.65f, 0.18f);
            }

            // Остановка, если в мире встретился твёрдый блок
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
            // Центральная лента плазмы + две закрученные спиральные ленты
            VfxMeshBuilder.drawRibbon(poseStack, centerTrail, camPos, 0.26f, 1.0f, 0.72f, 0.22f, 0.95f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailA, camPos, 0.14f, 1.0f, 0.45f, 0.08f, 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailB, camPos, 0.14f, 1.0f, 0.90f, 0.40f, 0.85f);

            // Двухслойное объёмное плазменное ядро
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.34f, 10, 14, -timeSec * 2.5f, 1.0f, 0.95f, 0.7f, 1.0f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.56f, 10, 14, timeSec * 1.8f, 1.0f, 0.42f, 0.06f, 0.65f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // ЭФФЕКТ 3: Объёмный шейдерный взрыв Солнечного Копья
    // -------------------------------------------------------------------------
    private static class SolarImpactEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;
        final int maxAge = 26;

        SolarImpactEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;

            // Залп из 42 светящихся искр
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

            // Расширяющаяся двухслойная сфера плазмы
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.5f + 2.8f * ease) * scale,
                    12, 18, timeSec * 2.2f, 1.0f, 0.48f, 0.08f, alpha * 0.9f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.35f + 1.7f * ease) * scale,
                    10, 14, -timeSec * 3.0f, 1.0f, 0.95f, 0.65f, alpha);
            VfxMeshBuilder.endAdditive();

            // Две пересекающиеся ударные рунические волны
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
    // ЭФФЕКТ 4: Вихрь Инферно (многослойный потоковый торнадо + 6 спиральных лент)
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
            // Постоянный поток восходящих спиральных искр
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
            float progress = (age + partialTick) / maxAge;
            float fadeIn = Math.min(1f, (age + partialTick) / 10f);
            float fadeOut = Math.min(1f, (maxAge - (age + partialTick)) / 14f);
            float env = Math.max(0f, Math.min(fadeIn, fadeOut));

            // 1. Двойная гигантская руническая печать на земле
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 4.4f * env,
                    timeSec * 1.6f, 1.0f, 0.45f, 0.08f, env * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.25, 0), new Vec3(0, 1, 0), 2.8f * env,
                    -timeSec * 2.8f, 1.0f, 0.85f, 0.35f, env * 0.85f);
            // Верхнее венчающее кольцо торнадо
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 6.2f * env, 0), new Vec3(0, 1, 0), 3.3f * env,
                    timeSec * 2.2f, 1.0f, 0.52f, 0.10f, env * 0.65f);
            VfxMeshBuilder.endAdditive();

            // 2. Двухслойная процедурная воронка торнадо + 6 потоковых спиральных лент
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.8f * env, 0.55f, 2.75f, timeSec,
                    1.0f, 0.46f, 0.08f, env * 0.72f);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.2f * env, 0.28f, 1.35f, -timeSec * 1.4f,
                    1.0f, 0.92f, 0.55f, env * 0.68f);

            // 6 потоковых спиральных лент плазмы, бегущих от земли в небо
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
    // ЭФФЕКТ 5: Ритуал пробуждения / поглощения эссенции на Алтаре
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
}
