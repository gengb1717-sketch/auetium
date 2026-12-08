package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class SpellManager {

    private static final List<ActiveSpellInstance> ACTIVE = new ArrayList<>();

    public static void castSpell(ServerLevel level, ServerPlayer player, Spell spell) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eyePos = player.getEyePosition();
        Vec3 castOrigin = eyePos.add(look.scale(1.15)).add(0, -0.15, 0);

        // Вспышка рунической печати перед заклинателем
        PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 80.0,
                new VfxPayload(VfxPayload.TYPE_CAST_SIGIL, castOrigin.x, castOrigin.y, castOrigin.z,
                        look.x, look.y, look.z, spell == Spell.INFERNO_VORTEX ? 1.5f : 1.0f));

        switch (spell) {
            case SOLAR_LANCE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.85f);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
                Vec3 velocity = look.scale(1.55);
                ACTIVE.add(new SolarLanceTask(level, player.getUUID(), castOrigin, velocity));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_LANCE, castOrigin.x, castOrigin.y, castOrigin.z,
                                velocity.x, velocity.y, velocity.z, 1.0f));
            }
            case INFERNO_VORTEX -> {
                Vec3 end = eyePos.add(look.scale(18.0));
                BlockHitResult hit = level.clip(new ClipContext(eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 target = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();

                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.7f, 1.4f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.4f, 0.7f);
                ACTIVE.add(new InfernoVortexTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_INFERNO_VORTEX, target.x, target.y, target.z,
                                0, 1, 0, 1.0f));
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        Iterator<ActiveSpellInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ActiveSpellInstance inst = it.next();
            if (!inst.tick()) {
                it.remove();
            }
        }
    }

    private interface ActiveSpellInstance {
        boolean tick();
    }

    private static class SolarLanceTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 velocity;
        private int age = 0;
        private static final int MAX_AGE = 45;

        SolarLanceTask(ServerLevel level, UUID casterId, Vec3 pos, Vec3 velocity) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.velocity = velocity;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(velocity);

            BlockHitResult blockHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            boolean impacted = blockHit.getType() != HitResult.Type.MISS;
            Vec3 impactPos = impacted ? blockHit.getLocation() : next;

            AABB sweepBox = new AABB(pos, next).inflate(0.65);
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, sweepBox,
                    e -> e.isAlive() && !e.getUUID().equals(casterId));

            if (!entities.isEmpty()) {
                impacted = true;
                impactPos = entities.get(0).position().add(0, entities.get(0).getBbHeight() * 0.5, 0);
            }

            if (impacted || age >= MAX_AGE) {
                detonate(impactPos);
                return false;
            }

            pos = next;
            return true;
        }

        private void detonate(Vec3 center) {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.PLAYERS, 1.15f, 1.1f);

            AABB blast = new AABB(center, center).inflate(3.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, blast,
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= 3.6) {
                    float falloff = (float) Math.max(0.45, 1.0 - (dist / 4.2));
                    if (caster != null) {
                        target.hurt(level.damageSources().indirectMagic(caster, caster), 11.0f * falloff);
                    } else {
                        target.hurt(level.damageSources().onFire(), 11.0f * falloff);
                    }
                    target.igniteForSeconds(5.0f);
                    Vec3 push = target.position().subtract(center).normalize().scale(0.55 * falloff);
                    target.push(push.x, 0.28, push.z);
                }
            }

            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, center.x, center.y, center.z, 0, 1, 0, 1.2f));
        }
    }

    private static class InfernoVortexTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 80;

        InfernoVortexTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            AABB area = new AABB(center.x - 4.6, center.y - 1.0, center.z - 4.6,
                    center.x + 4.6, center.y + 7.5, center.z + 4.6);

            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId));

            for (LivingEntity target : targets) {
                Vec3 toCenter = new Vec3(center.x - target.getX(), 0, center.z - target.getZ());
                double horizDist = toCenter.length();
                if (horizDist < 4.8) {
                    Vec3 radial = horizDist > 0.2 ? toCenter.normalize() : Vec3.ZERO;
                    // Закручивающий касательный вектор + притяжение к оси торнадо
                    Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
                    Vec3 pull = radial.scale(0.11).add(tangent.scale(0.14));
                    double lift = target.getY() < center.y + 3.2 ? 0.08 : -0.02;
                    target.setDeltaMovement(target.getDeltaMovement().scale(0.75).add(pull.x, lift, pull.z));
                    target.hurtMarked = true;

                    if (age % 10 == 0) {
                        if (caster != null) {
                            target.hurt(level.damageSources().indirectMagic(caster, caster), 3.8f);
                        } else {
                            target.hurt(level.damageSources().inFire(), 3.8f);
                        }
                        target.igniteForSeconds(4.0f);
                    }
                }
            }

            if (age % 15 == 0) {
                level.playSound(null, center.x, center.y + 1.5, center.z,
                        SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.9f, 0.75f);
            }

            return age < DURATION;
        }
    }
}
