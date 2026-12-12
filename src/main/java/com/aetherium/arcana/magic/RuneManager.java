package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.RuneStatusSyncPayload;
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
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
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
 * Уникальные тактические механики Тайной Школы Рун (v0.16.1):
 * 1. Руна Оцепенения (Petrify Chains): намертво сковывает врага 3D-руническими цепями (отключает ИИ/движение).
 * 2. Руна Смерти (Rune of Death): тикает 2.8 сек., накапливая 50% всего полученного целью урона,
 *    затем обрушивает 3D Руническую Гильотину (20 истинного урона + накопленный урон + казнь <22% ХП!).
 * 3. Руна Раздора (Rune of Madness): заставляет врагов яростно атаковать друг друга с руническими вспышками!
 * 4. Руническое Клеймо (Brand): +25% входящего урона.
 * 5. Руна Возврата (Waypoint): запоминает позицию и ХП для мгновенного возврата с хилом.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class RuneManager {

    private static final Map<UUID, TimedEntry> BRANDS = new HashMap<>();
    private static final Map<UUID, PetrifyEntry> PETRIFIED = new HashMap<>();
    private static final Map<UUID, DeathMarkEntry> DEATH_MARKS = new HashMap<>();
    private static final Map<UUID, MadnessEntry> MADNESS = new HashMap<>();
    private static final Map<UUID, WaypointEntry> WAYPOINTS = new HashMap<>();
    private static int nextRuneId = 1;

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

    private static class PetrifyEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final double anchorX, anchorY, anchorZ;
        final boolean prevNoAi;
        int ticksLeft;

        PetrifyEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.anchorX = entity.getX();
            this.anchorY = entity.getY();
            this.anchorZ = entity.getZ();
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.ticksLeft = ticksLeft;
        }
    }

    private static class DeathMarkEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;
        float storedDamage = 0.0f;

        DeathMarkEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class MadnessEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;

        MadnessEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    public static class WaypointEntry {
        public final int id;
        public final ServerLevel level;
        public final Vec3 pos;
        public final float savedHealth;
        public int ticksLeft;

        WaypointEntry(int id, ServerLevel level, Vec3 pos, float savedHealth, int ticksLeft) {
            this.id = id;
            this.level = level;
            this.pos = pos;
            this.savedHealth = savedHealth;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isBranded(LivingEntity entity) {
        return BRANDS.containsKey(entity.getUUID());
    }

    public static boolean isOvercharged(UUID playerId) {
        return false; // Legacy compatibility hook for ArcaneEquipmentHelper
    }

    public static void applyBrand(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = BRANDS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else BRANDS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static boolean consumeBrand(ServerLevel level, LivingEntity entity) {
        TimedEntry rem = BRANDS.remove(entity.getUUID());
        if (rem != null) {
            sync(level, entity);
            return true;
        }
        return false;
    }

    public static void applyPetrifyChains(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        PetrifyEntry existing = PETRIFIED.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, entity);
            return;
        }
        PetrifyEntry entry = new PetrifyEntry(level, entity, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 5, false, false));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2, false, false));
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        PETRIFIED.put(entity.getUUID(), entry);
        applyBrand(level, entity, Math.max(durationTicks + 60, 140));
        sync(level, entity);
    }

    public static void applyRuneOfDeath(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        DeathMarkEntry cur = DEATH_MARKS.get(entity.getUUID());
        if (cur == null) {
            DEATH_MARKS.put(entity.getUUID(), new DeathMarkEntry(level, entity, casterId, durationTicks));
        } else {
            cur.ticksLeft = Math.min(cur.ticksLeft, durationTicks);
        }
        applyBrand(level, entity, durationTicks + 40);
        sync(level, entity);
    }

    public static boolean forceDetonateDeathMark(ServerLevel level, LivingEntity entity) {
        DeathMarkEntry entry = DEATH_MARKS.remove(entity.getUUID());
        if (entry == null) return false;
        sync(level, entity);
        executeDeathGuillotine(entry);
        return true;
    }

    public static void applyRuneOfMadness(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        MADNESS.put(entity.getUUID(), new MadnessEntry(level, entity, casterId, durationTicks));
        applyBrand(level, entity, durationTicks + 40);
        sync(level, entity);
    }

    public static WaypointEntry consumeWaypoint(UUID playerId) {
        return WAYPOINTS.remove(playerId);
    }

    public static int setWaypoint(ServerLevel level, ServerPlayer player, Vec3 pos) {
        int id = nextRuneId++;
        WAYPOINTS.put(player.getUUID(), new WaypointEntry(id, level, pos, player.getHealth(), 280));
        return id;
    }

    private static void executeDeathGuillotine(DeathMarkEntry dm) {
        LivingEntity target = dm.entity;
        if (!target.isAlive() || target.isRemoved()) return;

        Vec3 pos = target.position();
        ServerLevel level = dm.level;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(dm.casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.75f, 1.45f);
        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.65f);
        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.1f, 0.55f);

        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_RUNE_DEATH_STRIKE, pos.x, pos.y, pos.z, 0, 1, 0, 1.65f));

        float totalDmg = (20.0f * mult) + Math.min(45.0f, dm.storedDamage * 0.50f);
        // Мгновенная казнь при <22% ХП (для не-сверхбоссов <= 160 ХП)!
        if (target.getMaxHealth() <= 160.0f && (target.getHealth() / target.getMaxHealth()) < 0.22f) {
            totalDmg = Math.max(totalDmg, target.getHealth() + 25.0f);
        }

        boolean wasAlive = target.isAlive();
        target.hurt(level.damageSources().magic(), totalDmg);
        if (caster != null) {
            WizardProgressionManager.grantCombatXp(caster, "rune_overcharge", target, wasAlive && !target.isAlive(), 6);
        }
    }

    private static void releasePetrify(PetrifyEntry entry) {
        if (entry.entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        sync(entry.level, entry.entity);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry b = BRANDS.get(entity.getUUID());
        PetrifyEntry p = PETRIFIED.get(entity.getUUID());
        DeathMarkEntry d = DEATH_MARKS.get(entity.getUUID());
        MadnessEntry m = MADNESS.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new RuneStatusSyncPayload(entity.getId(),
                        b != null ? b.ticksLeft : 0,
                        p != null ? p.ticksLeft : 0,
                        d != null ? d.ticksLeft : 0,
                        m != null ? m.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (BRANDS.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
        }
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        // 1. Руна Смерти запоминает весь входящий урон!
        DeathMarkEntry dm = DEATH_MARKS.get(victim.getUUID());
        if (dm != null && event.getNewDamage() > 0.2f) {
            dm.storedDamage += event.getNewDamage();
        }

        // 2. Руна Раздора: когда безумный моб бьёт другого моба -> вспышка руны!
        if (event.getSource().getEntity() instanceof LivingEntity attacker && MADNESS.containsKey(attacker.getUUID())) {
            if (victim.level() instanceof ServerLevel sl) {
                Vec3 p = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_BURST, p.x, p.y, p.z, 0, 1, 0, 1.35f));
                applyBrand(sl, victim, 120);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        TimedEntry b = BRANDS.remove(e.getUUID());
        PetrifyEntry p = PETRIFIED.remove(e.getUUID());
        DeathMarkEntry d = DEATH_MARKS.remove(e.getUUID());
        MadnessEntry m = MADNESS.remove(e.getUUID());
        if (p != null) releasePetrify(p);
        ServerLevel lvl = b != null ? b.level : (p != null ? p.level : (d != null ? d.level : (m != null ? m.level : null)));
        if (lvl != null) sync(lvl, e);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Бренды
        if (!BRANDS.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = BRANDS.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) { it.remove(); continue; }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) { it.remove(); sync(t.level, t.entity); }
                else if (t.ticksLeft % 20 == 0) sync(t.level, t.entity);
            }
        }

        // 2. Руна Оцепенения (жёсткая фиксация в цепях)
        if (!PETRIFIED.isEmpty()) {
            Iterator<Map.Entry<UUID, PetrifyEntry>> it = PETRIFIED.entrySet().iterator();
            while (it.hasNext()) {
                PetrifyEntry p = it.next().getValue();
                LivingEntity ent = p.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    releasePetrify(p);
                    continue;
                }
                p.ticksLeft--;
                if (p.ticksLeft <= 0) {
                    it.remove();
                    releasePetrify(p);
                    continue;
                }
                ent.setDeltaMovement(Vec3.ZERO);
                ent.fallDistance = 0.0f;
                if (ent.distanceToSqr(p.anchorX, p.anchorY, p.anchorZ) > 0.02) {
                    ent.setPos(p.anchorX, p.anchorY, p.anchorZ);
                }
                ent.hurtMarked = true;
                if (p.ticksLeft % 15 == 0) sync(p.level, ent);
            }
        }

        // 3. Руна Смерти (CME-безопасный тик + казнь гильотиной в финале!)
        if (!DEATH_MARKS.isEmpty()) {
            List<DeathMarkEntry> readyToExecute = null;
            Iterator<Map.Entry<UUID, DeathMarkEntry>> it = DEATH_MARKS.entrySet().iterator();
            while (it.hasNext()) {
                DeathMarkEntry dm = it.next().getValue();
                if (!dm.entity.isAlive() || dm.entity.isRemoved()) { it.remove(); continue; }
                dm.ticksLeft--;
                if (dm.ticksLeft == 38 || dm.ticksLeft == 18) {
                    dm.level.playSound(null, dm.entity.getX(), dm.entity.getY() + 1.0, dm.entity.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, dm.ticksLeft == 18 ? 0.65f : 0.85f);
                }
                if (dm.ticksLeft <= 0) {
                    it.remove();
                    sync(dm.level, dm.entity);
                    if (readyToExecute == null) readyToExecute = new ArrayList<>();
                    readyToExecute.add(dm);
                } else if (dm.ticksLeft % 15 == 0) {
                    sync(dm.level, dm.entity);
                }
            }
            if (readyToExecute != null) {
                for (DeathMarkEntry dm : readyToExecute) executeDeathGuillotine(dm);
            }
        }

        // 4. Руна Раздора (заставляем безумных мобов атаковать ближайшего другого моба!)
        if (!MADNESS.isEmpty()) {
            Iterator<Map.Entry<UUID, MadnessEntry>> it = MADNESS.entrySet().iterator();
            while (it.hasNext()) {
                MadnessEntry m = it.next().getValue();
                if (!m.entity.isAlive() || m.entity.isRemoved()) { it.remove(); continue; }
                m.ticksLeft--;
                if (m.ticksLeft <= 0) {
                    it.remove();
                    sync(m.level, m.entity);
                    continue;
                }
                if (m.entity instanceof Mob mob && m.ticksLeft % 6 == 0) {
                    LivingEntity rival = m.level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10.0, 4.0, 10.0),
                                    e -> e.isAlive() && e != mob && !e.getUUID().equals(m.casterId))
                            .stream()
                            .min(Comparator.comparingDouble(mob::distanceToSqr))
                            .orElse(null);
                    if (rival != null) {
                        mob.setTarget(rival);
                        mob.setLastHurtByMob(rival);
                        mob.getNavigation().moveTo(rival, 1.25);
                        if (mob.distanceTo(rival) <= 2.3 && m.ticksLeft % 18 == 0) {
                            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                            rival.hurt(m.level.damageSources().mobAttack(mob), 5.5f);
                        }
                    }
                }
                if (m.ticksLeft % 18 == 0) sync(m.level, m.entity);
            }
        }

        // 5. Руны Возврата
        if (!WAYPOINTS.isEmpty()) {
            Iterator<Map.Entry<UUID, WaypointEntry>> wit = WAYPOINTS.entrySet().iterator();
            while (wit.hasNext()) {
                WaypointEntry w = wit.next().getValue();
                w.ticksLeft--;
                if (w.ticksLeft <= 0) wit.remove();
            }
        }
    }
}
