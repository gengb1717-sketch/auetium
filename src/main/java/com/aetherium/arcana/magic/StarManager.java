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
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальные тактические механики Школы Звёзд (v0.14.1):
 * 1. Звёздная Метка (Star Mark): меченые враги в 12 бл. соединяются живыми линиями Созвездия —
 *    30% урона от магии Звёзд дугой передаётся всем связанным целям!
 * 2. Нить Судьбы (Fate Tether): парная упругая связка 2 врагов на 5.5с — не даёт им разойтись
 *    дальше 3.5 бл., зеркально переносит 55% ЛЮБОГО урона между ними, а при смерти одного
 *    взрывает партнёра и перескакивает на следующего врага!
 * 3. Звёздная Привязка (Constellation Bind): жёсткий контроль позиции (привязка к точке).
 * 4. Астральная Неуязвимость (Swap Invuln): краткая неуязвимость после Астральной Рокировки.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class StarManager {

    private static final Map<UUID, TimedEntry> MARKS = new HashMap<>();
    private static final Map<UUID, BindEntry> BINDS = new HashMap<>();
    private static final Map<UUID, FateLinkEntry> FATE_LINKS = new HashMap<>();
    private static final Map<UUID, Integer> SWAP_INVULN = new HashMap<>();

    private static boolean propagatingLink = false;
    private static boolean mirroringFate = false;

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

    private static class FateLinkEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final LivingEntity partner;
        final UUID casterId;
        int ticksLeft;

        FateLinkEntry(ServerLevel level, LivingEntity entity, LivingEntity partner, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.partner = partner;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isMarked(LivingEntity entity) {
        return MARKS.containsKey(entity.getUUID());
    }

    public static boolean isBound(LivingEntity entity) {
        return BINDS.containsKey(entity.getUUID());
    }

    public static void grantSwapInvuln(LivingEntity entity, int ticks) {
        SWAP_INVULN.merge(entity.getUUID(), ticks, Math::max);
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

    /**
     * Связывает двух врагов упругой Нитью Судьбы (55% зеркальный перенос урона + физический поводок!).
     */
    public static void linkFateTether(ServerLevel level, LivingEntity a, LivingEntity b, UUID casterId, int durationTicks) {
        if (!a.isAlive() || !b.isAlive() || a.getUUID().equals(b.getUUID()) || durationTicks <= 0) return;
        unlinkFate(a);
        unlinkFate(b);

        FATE_LINKS.put(a.getUUID(), new FateLinkEntry(level, a, b, casterId, durationTicks));
        FATE_LINKS.put(b.getUUID(), new FateLinkEntry(level, b, a, casterId, durationTicks));
        applyStarMark(level, a, Math.max(durationTicks + 40, 160));
        applyStarMark(level, b, Math.max(durationTicks + 40, 160));
        sync(level, a);
        sync(level, b);
    }

    private static void unlinkFate(LivingEntity entity) {
        FateLinkEntry old = FATE_LINKS.remove(entity.getUUID());
        if (old != null) {
            FateLinkEntry partnerEntry = FATE_LINKS.get(old.partner.getUUID());
            if (partnerEntry != null && partnerEntry.partner.getUUID().equals(entity.getUUID())) {
                FATE_LINKS.remove(old.partner.getUUID());
                sync(old.level, old.partner);
            }
            sync(old.level, entity);
        }
    }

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
        FateLinkEntry f = FATE_LINKS.get(entity.getUUID());
        int partnerId = (f != null && f.partner.isAlive() && !f.partner.isRemoved()) ? f.partner.getId() : 0;
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new StarStatusSyncPayload(entity.getId(),
                        m != null ? m.ticksLeft : 0,
                        b != null ? b.ticksLeft : 0,
                        partnerId));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // 1. Краткая неуязвимость после Астральной Рокировки
        if (SWAP_INVULN.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }

        // 2. Нить Судьбы: 55% ЛЮБОГО входящего урона зеркально переносится на связанного партнёра!
        if (!mirroringFate && event.getAmount() > 0.4f) {
            FateLinkEntry link = FATE_LINKS.get(entity.getUUID());
            if (link != null && link.partner.isAlive() && !link.partner.isRemoved()) {
                mirroringFate = true;
                try {
                    float mirrored = event.getAmount() * 0.55f;
                    Vec3 from = entity.position().add(0, entity.getBbHeight() * 0.55, 0);
                    Vec3 to = link.partner.position().add(0, link.partner.getBbHeight() * 0.55, 0);
                    PacketDistributor.sendToPlayersNear(link.level, null, from.x, from.y, from.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_STAR_LINK_PULSE, from.x, from.y, from.z, to.x, to.y, to.z, 1.15f));

                    ServerPlayer caster = link.level.getServer().getPlayerList().getPlayer(link.casterId);
                    boolean wasAlive = link.partner.isAlive();
                    if (caster != null) {
                        link.partner.hurt(link.level.damageSources().indirectMagic(caster, caster), mirrored);
                        WizardProgressionManager.grantCombatXp(caster, "polaris_beacon", link.partner, wasAlive && !link.partner.isAlive(), 2);
                    } else {
                        link.partner.hurt(link.level.damageSources().magic(), mirrored);
                    }
                } finally {
                    mirroringFate = false;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        TimedEntry m = MARKS.remove(entity.getUUID());
        BindEntry b = BINDS.remove(entity.getUUID());
        SWAP_INVULN.remove(entity.getUUID());

        // Если погиб враг на Нити Судьбы -> взрыв коллапса по партнёру + авто-переброс нити на следующего врага!
        FateLinkEntry link = FATE_LINKS.remove(entity.getUUID());
        if (link != null) {
            LivingEntity survivor = link.partner;
            FATE_LINKS.remove(survivor.getUUID());
            if (survivor.isAlive() && !survivor.isRemoved()) {
                Vec3 sp = survivor.position().add(0, survivor.getBbHeight() * 0.55, 0);
                link.level.playSound(null, sp.x, sp.y, sp.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.15f, 1.25f);
                PacketDistributor.sendToPlayersNear(link.level, null, sp.x, sp.y, sp.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, sp.x, sp.y, sp.z, 0, 1, 0, 2.0f));

                ServerPlayer caster = link.level.getServer().getPlayerList().getPlayer(link.casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                survivor.hurt(link.level.damageSources().magic(), 9.5f * mult);

                if (survivor.isAlive()) {
                    // Перебрасываем Нить Судьбы на ближайшего соседа в 10 бл.!
                    LivingEntity next = link.level.getEntitiesOfClass(LivingEntity.class, new AABB(sp, sp).inflate(10.0, 5.0, 10.0),
                                    e -> e.isAlive() && !e.getUUID().equals(link.casterId)
                                            && !e.getUUID().equals(survivor.getUUID())
                                            && !e.getUUID().equals(entity.getUUID()))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(survivor)))
                            .orElse(null);
                    if (next != null && link.ticksLeft > 15) {
                        linkFateTether(link.level, survivor, next, link.casterId, Math.max(50, link.ticksLeft));
                    } else {
                        sync(link.level, survivor);
                    }
                }
            }
        }

        ServerLevel lvl = m != null ? m.level : (b != null ? b.level : (link != null ? link.level : null));
        if (lvl != null) sync(lvl, entity);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SWAP_INVULN.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> it = SWAP_INVULN.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> en = it.next();
                int v = en.getValue() - 1;
                if (v <= 0) it.remove();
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

        // Упругий физический поводок Нити Судьбы: не даёт связанным разойтись дальше 3.5 бл.!
        if (!FATE_LINKS.isEmpty()) {
            List<LivingEntity> toSync = null;
            Iterator<Map.Entry<UUID, FateLinkEntry>> it = FATE_LINKS.entrySet().iterator();
            while (it.hasNext()) {
                FateLinkEntry f = it.next().getValue();
                if (!f.entity.isAlive() || f.entity.isRemoved() || !f.partner.isAlive() || f.partner.isRemoved()) {
                    it.remove();
                    if (toSync == null) toSync = new ArrayList<>();
                    toSync.add(f.entity);
                    continue;
                }
                f.ticksLeft--;
                if (f.ticksLeft <= 0) {
                    it.remove();
                    if (toSync == null) toSync = new ArrayList<>();
                    toSync.add(f.entity);
                    continue;
                }
                Vec3 delta = f.partner.position().subtract(f.entity.position());
                double dist = delta.length();
                if (dist > 3.5 && dist < 24.0) {
                    double pull = Math.min(0.36, (dist - 3.5) * 0.14);
                    Vec3 dir = delta.scale(1.0 / dist);
                    f.entity.setDeltaMovement(f.entity.getDeltaMovement().scale(0.65).add(dir.x * pull, Math.min(0.18, dir.y * pull + 0.04), dir.z * pull));
                    f.entity.hurtMarked = true;
                }
                if (f.ticksLeft % 18 == 0) {
                    sync(f.level, f.entity);
                }
            }
            if (toSync != null) {
                for (LivingEntity e : toSync) {
                    if (e.level() instanceof ServerLevel sl) sync(sl, e);
                }
            }
        }
    }
}
