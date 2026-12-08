package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.network.VoidStatusSyncPayload;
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
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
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
 * Уникальные мифические механики Школы Пустоты (v0.11.1 — CME-safe + Измерение Пустоты):
 * 1. Эрозия Пустоты (Void Erosion, 1..4 стака): усиливает урон Пустоты на +18% за стак (до +72%)
 *    и поглощается лучом «Стирания» для сокрушительной казни.
 * 2. Изгнание в Бездну (Dimensional Exile): стирает врага из реальности в хрустально-чёрном коконе
 *    и взрывает реальность истинным уроном при возвращении.
 * 3. Зеркало Ничто (Null Mirror): -50% входящего урона + отражение 150% урона лучом разрыва!
 * 4. Измерение Пустоты (Void Realm): карманное измерение — полная неуязвимость, сброс агра мобов,
 *    защита от падения и бесшовный выход через портал в выбранной точке!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class VoidManager {

    private static final Map<UUID, ErosionEntry> EROSION = new HashMap<>();
    private static final Map<UUID, ExileEntry> EXILED = new HashMap<>();
    private static final Map<UUID, MirrorEntry> MIRRORS = new HashMap<>();
    private static final Map<UUID, RealmEntry> VOID_REALM = new HashMap<>();
    private static final Map<UUID, Integer> PHASE_INVULN = new HashMap<>();
    private static final Map<UUID, Integer> FALL_SAFE = new HashMap<>();
    private static final Map<UUID, Integer> REFLECT_CD = new HashMap<>();

    private static class ErosionEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int stacks;
        int ticksLeft;

        ErosionEntry(ServerLevel level, LivingEntity entity, int stacks, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.stacks = stacks;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class ExileEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        final double anchorX, anchorY, anchorZ;
        final boolean prevNoAi;
        int ticksLeft;

        ExileEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.anchorX = entity.getX();
            this.anchorY = entity.getY();
            this.anchorZ = entity.getZ();
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.ticksLeft = ticksLeft;
        }
    }

    private static class MirrorEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        MirrorEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class RealmEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        RealmEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static int getErosionStacks(LivingEntity entity) {
        ErosionEntry e = EROSION.get(entity.getUUID());
        return e != null ? e.stacks : 0;
    }

    public static boolean isExiled(LivingEntity entity) {
        return EXILED.containsKey(entity.getUUID());
    }

    public static boolean isInVoidRealm(LivingEntity entity) {
        return VOID_REALM.containsKey(entity.getUUID());
    }

    public static void enterVoidRealm(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        VOID_REALM.put(entity.getUUID(), new RealmEntry(level, entity, durationTicks));
        FALL_SAFE.merge(entity.getUUID(), durationTicks + 80, Math::max);
        // Сбрасываем агро всех ближайших мобов — маг исчез в другом измерении!
        for (Mob mob : level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(24.0))) {
            if (mob.getTarget() != null && mob.getTarget().getUUID().equals(entity.getUUID())) {
                mob.setTarget(null);
            }
        }
        sync(level, entity);
    }

    public static void exitVoidRealm(ServerLevel level, LivingEntity entity) {
        RealmEntry rem = VOID_REALM.remove(entity.getUUID());
        FALL_SAFE.merge(entity.getUUID(), 60, Math::max);
        entity.removeEffect(MobEffects.INVISIBILITY);
        if (rem != null) {
            sync(level, entity);
        }
    }

    public static void addErosion(ServerLevel level, LivingEntity entity, int addStacks, int durationTicks) {
        if (!entity.isAlive() || addStacks <= 0 || durationTicks <= 0) return;
        ErosionEntry cur = EROSION.get(entity.getUUID());
        if (cur != null) {
            cur.stacks = Math.min(4, cur.stacks + addStacks);
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            EROSION.put(entity.getUUID(), new ErosionEntry(level, entity, Math.min(4, addStacks), durationTicks));
        }
        sync(level, entity);
    }

    public static int consumeAllErosion(ServerLevel level, LivingEntity entity) {
        ErosionEntry rem = EROSION.remove(entity.getUUID());
        if (rem != null) {
            sync(level, entity);
            return rem.stacks;
        }
        return 0;
    }

    public static void exileEntity(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        ExileEntry existing = EXILED.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, entity);
            return;
        }

        ExileEntry entry = new ExileEntry(level, entity, casterId, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, durationTicks, 0, false, false));
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 3, false, false));
        }
        entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, durationTicks + 5, 0, false, false));
        entity.setDeltaMovement(Vec3.ZERO);
        EXILED.put(entity.getUUID(), entry);

        level.playSound(null, entity.getX(), entity.getY() + 0.8, entity.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.58f);
        sync(level, entity);
    }

    public static void applyNullMirror(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        MirrorEntry cur = MIRRORS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else MIRRORS.put(entity.getUUID(), new MirrorEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static void grantPhaseInvuln(LivingEntity entity, int ticks) {
        PHASE_INVULN.merge(entity.getUUID(), ticks, Math::max);
    }

    private static void releaseExile(ExileEntry entry, boolean returnBurst) {
        LivingEntity entity = entry.entity;
        if (entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        entity.removeEffect(MobEffects.INVISIBILITY);
        sync(entry.level, entity);

        if (returnBurst && entity.isAlive()) {
            Vec3 pos = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
            entry.level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.15f, 0.72f);
            entry.level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 1.25f);
            PacketDistributor.sendToPlayersNear(entry.level, null, pos.x, pos.y, pos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_VOID_BURST, pos.x, pos.y, pos.z, 1, 1, 0, 2.35f));

            ServerPlayer caster = entry.level.getServer().getPlayerList().getPlayer(entry.casterId);
            float mult = caster != null ? WizardProgressionManager.get(caster).getDamageMultiplier() : 1.0f;
            int stacks = getErosionStacks(entity);
            float dmg = (12.0f + stacks * 3.5f) * mult;

            boolean wasAlive = entity.isAlive();
            entity.hurt(entry.level.damageSources().magic(), dmg);
            addErosion(entry.level, entity, 2, 120);
            if (caster != null) {
                WizardProgressionManager.grantCombatXp(caster, "dimensional_exile", entity, wasAlive && !entity.isAlive(), 4);
            }
            for (LivingEntity near : entry.level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(3.4),
                    e -> e.isAlive() && !e.getUUID().equals(entry.casterId) && !e.getUUID().equals(entity.getUUID()))) {
                near.hurt(entry.level.damageSources().magic(), 5.5f * mult);
                addErosion(entry.level, near, 1, 100);
            }
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        ErosionEntry er = EROSION.get(entity.getUUID());
        ExileEntry ex = EXILED.get(entity.getUUID());
        MirrorEntry mi = MIRRORS.get(entity.getUUID());
        RealmEntry rl = VOID_REALM.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new VoidStatusSyncPayload(entity.getId(),
                        er != null ? er.stacks : 0,
                        er != null ? er.ticksLeft : 0,
                        ex != null ? ex.ticksLeft : 0,
                        mi != null ? mi.ticksLeft : 0,
                        rl != null ? rl.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // 1. В Измерении Пустоты или Фазовом Сдвиге — полная неуязвимость!
        if (VOID_REALM.containsKey(entity.getUUID()) || PHASE_INVULN.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }

        // 2. Изгнанный враг временно вне реальности
        if (EXILED.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }

        // 3. Зеркало Ничто: -50% урона + отражение 150% урона лучом разрыва!
        MirrorEntry mirror = MIRRORS.get(entity.getUUID());
        if (mirror != null && event.getAmount() > 0.25f) {
            float rawIncoming = event.getAmount();
            event.setAmount(rawIncoming * 0.50f);
            mirror.level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                    SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.95f, 1.45f);

            int cd = REFLECT_CD.getOrDefault(entity.getUUID(), 0);
            Entity attacker = event.getSource().getEntity();
            if (cd <= 0 && attacker instanceof LivingEntity livingAttacker && !livingAttacker.getUUID().equals(entity.getUUID())) {
                REFLECT_CD.put(entity.getUUID(), 14);
                Vec3 from = entity.position().add(0, entity.getBbHeight() * 0.55, 0);
                Vec3 to = livingAttacker.position().add(0, livingAttacker.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(mirror.level, null, from.x, from.y, from.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BEAM, from.x, from.y, from.z, to.x, to.y, to.z, 0.85f));

                float reflectDmg = Math.max(5.0f, Math.min(28.0f, rawIncoming * 1.50f));
                boolean wasAlive = livingAttacker.isAlive();
                livingAttacker.hurt(mirror.level.damageSources().magic(), reflectDmg);
                addErosion(mirror.level, livingAttacker, 2, 120);
                if (entity instanceof ServerPlayer sp) {
                    WizardProgressionManager.grantCombatXp(sp, "null_mirror", livingAttacker, wasAlive && !livingAttacker.isAlive(), 3);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (VOID_REALM.containsKey(entity.getUUID()) || FALL_SAFE.containsKey(entity.getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        ErosionEntry er = EROSION.remove(entity.getUUID());
        ExileEntry ex = EXILED.remove(entity.getUUID());
        MirrorEntry mi = MIRRORS.remove(entity.getUUID());
        RealmEntry rl = VOID_REALM.remove(entity.getUUID());
        PHASE_INVULN.remove(entity.getUUID());
        FALL_SAFE.remove(entity.getUUID());
        REFLECT_CD.remove(entity.getUUID());
        if (ex != null) releaseExile(ex, false);
        ServerLevel lvl = er != null ? er.level : (ex != null ? ex.level : (mi != null ? mi.level : (rl != null ? rl.level : null)));
        if (lvl != null) sync(lvl, entity);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickCountdownMap(PHASE_INVULN);
        tickCountdownMap(FALL_SAFE);
        tickCountdownMap(REFLECT_CD);

        if (!EROSION.isEmpty()) {
            Iterator<Map.Entry<UUID, ErosionEntry>> it = EROSION.entrySet().iterator();
            while (it.hasNext()) {
                ErosionEntry e = it.next().getValue();
                if (!e.entity.isAlive() || e.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                e.ticksLeft--;
                if (e.ticksLeft <= 0) {
                    it.remove();
                    sync(e.level, e.entity);
                } else if (e.ticksLeft % 20 == 0) {
                    sync(e.level, e.entity);
                }
            }
        }

        // CME-безопасный цикл EXILED: сначала собираем завершившихся, потом взрываем вне итератора!
        if (!EXILED.isEmpty()) {
            List<ExileEntry> toRelease = null;
            List<ExileEntry> toCancel = null;
            Iterator<Map.Entry<UUID, ExileEntry>> it = EXILED.entrySet().iterator();
            while (it.hasNext()) {
                ExileEntry ex = it.next().getValue();
                LivingEntity ent = ex.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    if (toCancel == null) toCancel = new ArrayList<>();
                    toCancel.add(ex);
                    continue;
                }
                ex.ticksLeft--;
                if (ex.ticksLeft <= 0) {
                    it.remove();
                    if (toRelease == null) toRelease = new ArrayList<>();
                    toRelease.add(ex);
                    continue;
                }
                ent.setDeltaMovement(Vec3.ZERO);
                ent.fallDistance = 0.0f;
                if (ent.distanceToSqr(ex.anchorX, ex.anchorY, ex.anchorZ) > 0.04) {
                    ent.setPos(ex.anchorX, ex.anchorY, ex.anchorZ);
                }
                if (ex.ticksLeft % 15 == 0) sync(ex.level, ent);
            }
            if (toCancel != null) {
                for (ExileEntry ex : toCancel) releaseExile(ex, false);
            }
            if (toRelease != null) {
                for (ExileEntry ex : toRelease) releaseExile(ex, true);
            }
        }

        if (!MIRRORS.isEmpty()) {
            Iterator<Map.Entry<UUID, MirrorEntry>> it = MIRRORS.entrySet().iterator();
            while (it.hasNext()) {
                MirrorEntry m = it.next().getValue();
                if (!m.entity.isAlive() || m.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                m.ticksLeft--;
                if (m.ticksLeft <= 0) {
                    it.remove();
                    sync(m.level, m.entity);
                } else if (m.ticksLeft % 20 == 0) {
                    sync(m.level, m.entity);
                }
            }
        }

        if (!VOID_REALM.isEmpty()) {
            Iterator<Map.Entry<UUID, RealmEntry>> it = VOID_REALM.entrySet().iterator();
            while (it.hasNext()) {
                RealmEntry r = it.next().getValue();
                if (!r.entity.isAlive() || r.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                r.ticksLeft--;
                if (r.ticksLeft <= 0) {
                    it.remove();
                    sync(r.level, r.entity);
                } else if (r.ticksLeft % 10 == 0) {
                    sync(r.level, r.entity);
                }
            }
        }
    }

    private static void tickCountdownMap(Map<UUID, Integer> map) {
        if (map.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> en = it.next();
            int v = en.getValue() - 1;
            if (v <= 0) it.remove();
            else en.setValue(v);
        }
    }
}
