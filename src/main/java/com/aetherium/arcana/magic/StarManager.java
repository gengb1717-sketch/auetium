package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.StarStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальные тактические механики Школы Звёзд (метки, контроль боя, созвездия, силы звёзд):
 * 1. Звёздная Метка (Star Mark): враги с меткой автоматически соединяются светящимися линиями
 *    Созвездия (в радиусе 11 бл.) — 30% урона от магии Звёзд мгновенно передаётся по линиям
 *    всем связанным меченым целям!
 * 2. Узел Созвездия (Constellation Bind): жёсткий контроль боя — приковывает врага к точке
 *    звёздными нитями, не давая убежать или атаковать вблизи.
 * 3. Венец Звёзд (Stellar Aegis): -25% входящего урона и авто-луч Звёздной Метки в атакующего!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class StarManager {

    private static final Map<UUID, TimedEntry> MARKS = new HashMap<>();
    private static final Map<UUID, BindEntry> BINDS = new HashMap<>();
    private static final Map<UUID, TimedEntry> AEGIS = new HashMap<>();
    private static final Map<UUID, Integer> COUNTER_CD = new HashMap<>();

    private static boolean propagatingLink = false;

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

    private static class BindEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final double anchorX, anchorY, anchorZ;
        int ticksLeft;

        BindEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.anchorX = entity.getX();
            this.anchorY = entity.getY();
            this.anchorZ = entity.getZ();
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isMarked(LivingEntity entity) {
        return MARKS.containsKey(entity.getUUID());
    }

    public static boolean isBound(LivingEntity entity) {
        return BINDS.containsKey(entity.getUUID());
    }

    public static boolean hasAegis(LivingEntity entity) {
        return AEGIS.containsKey(entity.getUUID());
    }

    public static void applyStarMark(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = MARKS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else MARKS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static boolean consumeStarMark(ServerLevel level, LivingEntity entity) {
        TimedEntry rem = MARKS.remove(entity.getUUID());
        if (rem != null) {
            sync(level, entity);
            return true;
        }
        return false;
    }

    public static void applyConstellationBind(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        BindEntry cur = BINDS.get(entity.getUUID());
        if (cur != null) {
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            BINDS.put(entity.getUUID(), new BindEntry(level, entity, durationTicks));
        }
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 5, false, false));
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        applyStarMark(level, entity, Math.max(durationTicks + 80, 140));
        sync(level, entity);
    }

    public static void applyStellarAegis(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = AEGIS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else AEGIS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    /**
     * Находит всех живых врагов со Звёздной Меткой в радиусе around center.
     */
    public static List<LivingEntity> getMarkedInRadius(ServerLevel level, Vec3 center, double radius, UUID excludeId) {
        List<LivingEntity> result = new ArrayList<>();
        double rSq = radius * radius;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 8.0, radius),
                ent -> ent.isAlive() && !ent.getUUID().equals(excludeId))) {
            if (isMarked(e) && e.position().distanceToSqr(center) <= rSq) {
                result.add(e);
            }
        }
        return result;
    }

    /**
     * Резонанс Созвездия: 30% нанесённого урона дугой звёздного света передаётся
     * всем связанным меченым врагам в радиусе 11.5 блоков!
     */
    public static void propagateConstellationDamage(ServerLevel level, UUID casterId, LivingEntity sourceTarget, float baseDamage, String spellId) {
        if (propagatingLink || baseDamage < 1.5f) return;
        List<LivingEntity> linked = getMarkedInRadius(level, sourceTarget.position(), 11.5, casterId);
        if (linked.size() <= 1) return;

        propagatingLink = true;
        try {
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float sharedDmg = baseDamage * 0.30f;
            Vec3 from = sourceTarget.position().add(0, sourceTarget.getBbHeight() * 0.55, 0);
            int sharedCount = 0;

            for (LivingEntity other : linked) {
                if (other.getUUID().equals(sourceTarget.getUUID()) || !other.isAlive()) continue;
                if (sharedCount >= 5) break;
                sharedCount++;

                Vec3 to = other.position().add(0, other.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(level, null, from.x, from.y, from.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_LINK_PULSE, from.x, from.y, from.z, to.x, to.y, to.z, 0.85f));

                boolean wasAlive = other.isAlive();
                if (caster != null) {
                    other.hurt(level.damageSources().indirectMagic(caster, caster), sharedDmg);
                    WizardProgressionManager.grantCombatXp(caster, spellId, other, wasAlive && !other.isAlive(), 1);
                } else {
                    other.hurt(level.damageSources().magic(), sharedDmg);
                }
            }
        } finally {
            propagatingLink = false;
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry m = MARKS.get(entity.getUUID());
        BindEntry b = BINDS.get(entity.getUUID());
        TimedEntry a = AEGIS.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new StarStatusSyncPayload(entity.getId(),
                        m != null ? m.ticksLeft : 0,
                        b != null ? b.ticksLeft : 0,
                        a != null ? a.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // Венец Звёзд: -25% входящего урона и мгновенный звёздный луч-ответ с меткой в атакующего!
        TimedEntry aegis = AEGIS.get(entity.getUUID());
        if (aegis != null && event.getAmount() > 0.25f) {
            event.setAmount(event.getAmount() * 0.75f);
            int cd = COUNTER_CD.getOrDefault(entity.getUUID(), 0);
            Entity attacker = event.getSource().getEntity();
            if (cd <= 0 && attacker instanceof LivingEntity livingAttacker && !livingAttacker.getUUID().equals(entity.getUUID())) {
                COUNTER_CD.put(entity.getUUID(), 18);
                Vec3 from = entity.position().add(0, entity.getBbHeight() * 0.65, 0);
                Vec3 to = livingAttacker.position().add(0, livingAttacker.getBbHeight() * 0.55, 0);
                aegis.level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.55f);
                PacketDistributor.sendToPlayersNear(aegis.level, null, from.x, from.y, from.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_LINK_PULSE, from.x, from.y, from.z, to.x, to.y, to.z, 1.0f));
                applyStarMark(aegis.level, livingAttacker, 160);

                float mult = (entity instanceof ServerPlayer sp) ? WizardProgressionManager.getEffectiveDamageMultiplier(sp) : 1.0f;
                boolean wasAlive = livingAttacker.isAlive();
                livingAttacker.hurt(aegis.level.damageSources().magic(), 4.5f * mult);
                if (entity instanceof ServerPlayer sp) {
                    WizardProgressionManager.grantCombatXp(sp, "stellar_aegis", livingAttacker, wasAlive && !livingAttacker.isAlive(), 2);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        TimedEntry m = MARKS.remove(entity.getUUID());
        BindEntry b = BINDS.remove(entity.getUUID());
        TimedEntry a = AEGIS.remove(entity.getUUID());
        COUNTER_CD.remove(entity.getUUID());
        ServerLevel lvl = m != null ? m.level : (b != null ? b.level : (a != null ? a.level : null));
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

        if (!MARKS.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = MARKS.entrySet().iterator();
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

        if (!BINDS.isEmpty()) {
            Iterator<Map.Entry<UUID, BindEntry>> it = BINDS.entrySet().iterator();
            while (it.hasNext()) {
                BindEntry b = it.next().getValue();
                LivingEntity ent = b.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    continue;
                }
                b.ticksLeft--;
                if (b.ticksLeft <= 0) {
                    it.remove();
                    sync(b.level, ent);
                    continue;
                }
                // Привязка к узлу Созвездия (удерживаем X/Z и гасим рывки, давая приземлиться)
                if (ent instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
                double dx = b.anchorX - ent.getX();
                double dz = b.anchorZ - ent.getZ();
                if (dx * dx + dz * dz > 0.06) {
                    ent.setDeltaMovement(dx * 0.45, Math.min(0.0, ent.getDeltaMovement().y), dz * 0.45);
                } else {
                    ent.setDeltaMovement(0.0, Math.min(0.0, ent.getDeltaMovement().y), 0.0);
                }
                ent.hurtMarked = true;
                if (b.ticksLeft % 15 == 0) sync(b.level, ent);
            }
        }

        if (!AEGIS.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = AEGIS.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry a = it.next().getValue();
                if (!a.entity.isAlive() || a.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                a.ticksLeft--;
                if (a.ticksLeft <= 0) {
                    it.remove();
                    sync(a.level, a.entity);
                } else if (a.ticksLeft % 20 == 0) {
                    sync(a.level, a.entity);
                }
            }
        }
    }
}
