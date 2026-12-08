package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.EarthStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальная механика Школы Земли:
 * 1. Базальтовый Панцирь (Stone Aegis): -40% входящего урона, полный иммунитет к отбрасыванию,
 *    сейсмический контрудар при атаке и взрыв каменных плит в финале.
 * 2. Раскол Брони (Sundered): ослабляет устойчивость врага и усиливает удары Земли на +35%
 *    (до x1.75 на мощных ударах).
 * 3. Подземный Таран (Burrow): неуязвимость во время подземного рывка.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class EarthManager {

    private static final Map<UUID, TimedEntry> AEGIS = new HashMap<>();
    private static final Map<UUID, TimedEntry> SUNDERED = new HashMap<>();
    private static final Map<UUID, TimedEntry> BURROWING = new HashMap<>();
    private static final Map<UUID, Integer> COUNTER_CD = new HashMap<>();

    private static class TimedEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        TimedEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean hasAegis(LivingEntity entity) {
        return AEGIS.containsKey(entity.getUUID());
    }

    public static boolean isSundered(LivingEntity entity) {
        return SUNDERED.containsKey(entity.getUUID());
    }

    public static void applyAegis(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = AEGIS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else AEGIS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static void applySunder(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = SUNDERED.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else SUNDERED.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(durationTicks, 80), 0, false, false));
        sync(level, entity);
    }

    public static boolean consumeSunder(ServerLevel level, LivingEntity entity) {
        TimedEntry rem = SUNDERED.remove(entity.getUUID());
        if (rem != null) {
            sync(level, entity);
            return true;
        }
        return false;
    }

    public static void setBurrowing(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (durationTicks <= 0) {
            BURROWING.remove(entity.getUUID());
        } else {
            BURROWING.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        }
        sync(level, entity);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry a = AEGIS.get(entity.getUUID());
        TimedEntry s = SUNDERED.get(entity.getUUID());
        TimedEntry b = BURROWING.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new EarthStatusSyncPayload(entity.getId(),
                        a != null ? a.ticksLeft : 0,
                        s != null ? s.ticksLeft : 0,
                        b != null ? b.ticksLeft : 0));
    }

    private static void triggerAegisShatter(ServerLevel level, LivingEntity owner, boolean strong) {
        Vec3 c = owner.position().add(0, 0.4, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.3f, 0.65f);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 0.85f);
        PacketDistributor.sendToPlayersNear(level, null, c.x, c.y, c.z, 96.0,
                new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, c.x, c.y, c.z, 0, 1, 0, strong ? 2.4f : 1.75f));

        float mult = (owner instanceof ServerPlayer sp) ? WizardProgressionManager.getEffectiveDamageMultiplier(sp) : 1.0f;
        float dmg = (strong ? 8.5f : 5.0f) * mult;
        double rad = strong ? 4.8 : 3.6;

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(rad, 3.0, rad),
                ent -> ent.isAlive() && !ent.getUUID().equals(owner.getUUID()))) {
            boolean wasAlive = e.isAlive();
            if (owner instanceof ServerPlayer sp) {
                e.hurt(level.damageSources().indirectMagic(sp, sp), dmg);
                WizardProgressionManager.grantCombatXp(sp, "stone_aegis", e, wasAlive && !e.isAlive(), 2);
            } else {
                e.hurt(level.damageSources().magic(), dmg);
            }
            applySunder(level, e, 100);
            Vec3 out = e.position().subtract(c);
            Vec3 h = new Vec3(out.x, 0, out.z);
            h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
            e.setDeltaMovement(h.x * 0.95, 0.42, h.z * 0.95);
            e.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // 1. Подземный Таран: полная неуязвимость во время нырка под землю!
        if (BURROWING.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }

        // 2. Базальтовый Панцирь: -40% входящего урона + сейсмический контрудар!
        TimedEntry aegis = AEGIS.get(entity.getUUID());
        if (aegis != null) {
            event.setAmount(event.getAmount() * 0.60f);
            aegis.level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 0.72f);

            int cd = COUNTER_CD.getOrDefault(entity.getUUID(), 0);
            Entity attacker = event.getSource().getEntity();
            if (cd <= 0 && attacker instanceof LivingEntity livingAttacker && !livingAttacker.getUUID().equals(entity.getUUID())) {
                COUNTER_CD.put(entity.getUUID(), 22);
                triggerAegisShatter(aegis.level, entity, false);
            }
        }
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        LivingEntity entity = event.getEntity();
        if (AEGIS.containsKey(entity.getUUID()) || BURROWING.containsKey(entity.getUUID())) {
            event.setStrength(0.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        TimedEntry a = AEGIS.remove(entity.getUUID());
        TimedEntry s = SUNDERED.remove(entity.getUUID());
        TimedEntry b = BURROWING.remove(entity.getUUID());
        COUNTER_CD.remove(entity.getUUID());
        ServerLevel lvl = a != null ? a.level : (s != null ? s.level : (b != null ? b.level : null));
        if (lvl != null) sync(lvl, entity);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!COUNTER_CD.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> cit = COUNTER_CD.entrySet().iterator();
            while (cit.hasNext()) {
                Map.Entry<UUID, Integer> en = cit.next();
                int v = en.getValue() - 1;
                if (v <= 0) cit.remove();
                else en.setValue(v);
            }
        }

        if (!AEGIS.isEmpty()) {
            List<TimedEntry> expired = null;
            Iterator<Map.Entry<UUID, TimedEntry>> it = AEGIS.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) {
                    it.remove();
                    sync(t.level, t.entity);
                    if (expired == null) expired = new ArrayList<>();
                    expired.add(t);
                } else if (t.ticksLeft % 20 == 0) {
                    sync(t.level, t.entity);
                }
            }
            if (expired != null) {
                for (TimedEntry t : expired) triggerAegisShatter(t.level, t.entity, true);
            }
        }

        if (!SUNDERED.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = SUNDERED.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) {
                    it.remove();
                    sync(t.level, t.entity);
                } else if (t.ticksLeft % 20 == 0) {
                    sync(t.level, t.entity);
                }
            }
        }

        if (!BURROWING.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = BURROWING.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) {
                    it.remove();
                    sync(t.level, t.entity);
                }
            }
        }
    }
}
