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
import net.minecraft.world.entity.monster.Creeper;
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
 * Управляет уникальными механиками Тайной Школы Рун:
 * 1. Руническая Печать (Runic Brand): враги получают +25% входящего урона и могут быть массово
 *    взорваны заклинанием «Резонанс Глифов».
 * 2. Печать Безмолвия (Silence): срывает взрыв криперов, ослабляет и замедляет врагов.
 * 3. Алтарная Руна Силы (Overcharge): +35% урона магии и ускоренный реген Маны, пока маг в руне.
 * 4. Активные Руны-Мины и Руна Возврата (управляемые на земле для Резонанса и телепорта!).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class RuneManager {

    private static final Map<UUID, TimedEntry> BRANDS = new HashMap<>();
    private static final Map<UUID, TimedEntry> SILENCED = new HashMap<>();
    private static final Map<UUID, TimedEntry> OVERCHARGE = new HashMap<>();
    private static final List<FloorRuneMine> MINES = new ArrayList<>();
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

    public static class FloorRuneMine {
        public final int id;
        public final ServerLevel level;
        public final UUID casterId;
        public final Vec3 pos;
        public int ticksLeft;
        public boolean overcharged;

        FloorRuneMine(int id, ServerLevel level, UUID casterId, Vec3 pos, int ticksLeft, boolean overcharged) {
            this.id = id;
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.ticksLeft = ticksLeft;
            this.overcharged = overcharged;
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
        return OVERCHARGE.containsKey(playerId);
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

    public static void applySilence(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = SILENCED.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else SILENCED.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 2, false, false));
        applyBrand(level, entity, Math.max(durationTicks + 60, 140));
        sync(level, entity);
    }

    public static void applyOvercharge(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = OVERCHARGE.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else OVERCHARGE.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static int placeMine(ServerLevel level, ServerPlayer caster, Vec3 pos) {
        // Максимум 4 активных Руны-Мины на игрока (старая убирается)
        int owned = 0;
        FloorRuneMine oldest = null;
        for (FloorRuneMine m : MINES) {
            if (m.casterId.equals(caster.getUUID())) {
                owned++;
                if (oldest == null) oldest = m;
            }
        }
        if (owned >= 4 && oldest != null) {
            MINES.remove(oldest);
        }
        int id = nextRuneId++;
        boolean oc = isOvercharged(caster.getUUID());
        MINES.add(new FloorRuneMine(id, level, caster.getUUID(), pos, 320, oc));
        return id;
    }

    public static void overchargeNearbyMines(UUID casterId, Vec3 center, double radius) {
        for (FloorRuneMine m : MINES) {
            if (m.casterId.equals(casterId) && m.pos.distanceTo(center) <= radius) {
                m.overcharged = true;
                m.ticksLeft = Math.max(m.ticksLeft, 240);
            }
        }
    }

    public static List<FloorRuneMine> popAllMinesInRadius(UUID casterId, ServerLevel level, Vec3 center, double radius) {
        List<FloorRuneMine> popped = new ArrayList<>();
        Iterator<FloorRuneMine> it = MINES.iterator();
        while (it.hasNext()) {
            FloorRuneMine m = it.next();
            if (m.casterId.equals(casterId) && m.level == level && m.pos.distanceTo(center) <= radius) {
                popped.add(m);
                it.remove();
            }
        }
        return popped;
    }

    public static WaypointEntry getWaypoint(UUID playerId) {
        return WAYPOINTS.get(playerId);
    }

    public static WaypointEntry consumeWaypoint(UUID playerId) {
        return WAYPOINTS.remove(playerId);
    }

    public static int setWaypoint(ServerLevel level, ServerPlayer player, Vec3 pos) {
        int id = nextRuneId++;
        WAYPOINTS.put(player.getUUID(), new WaypointEntry(id, level, pos, player.getHealth(), 240));
        return id;
    }

    public static void detonateMine(FloorRuneMine mine, float bonusMult) {
        Vec3 c = mine.pos;
        ServerLevel level = mine.level;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(mine.casterId);
        float mult = (caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f)
                * (mine.overcharged ? 1.50f : 1.0f) * bonusMult;

        level.playSound(null, c.x, c.y + 0.5, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.15f);
        level.playSound(null, c.x, c.y + 0.5, c.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.25f, 1.35f);
        PacketDistributor.sendToPlayersNear(level, null, c.x, c.y + 0.4, c.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_RUNE_BURST, c.x, c.y + 0.4, c.z, 1, 1, 0, mine.overcharged ? 2.6f : 1.95f));

        double rad = mine.overcharged ? 4.4 : 3.4;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(rad, 3.5, rad),
                ent -> ent.isAlive() && !ent.getUUID().equals(mine.casterId))) {
            if (e.position().distanceTo(c) <= rad + 0.3) {
                boolean wasAlive = e.isAlive();
                e.hurt(caster != null ? level.damageSources().indirectMagic(caster, caster) : level.damageSources().magic(), 9.2f * mult);
                applyBrand(level, e, 160);
                e.setDeltaMovement(e.getDeltaMovement().x * 0.4, 0.52, e.getDeltaMovement().z * 0.4);
                e.hurtMarked = true;
                if (caster != null) {
                    WizardProgressionManager.grantCombatXp(caster, "rune_mine", e, wasAlive && !e.isAlive(), 2);
                }
            }
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry b = BRANDS.get(entity.getUUID());
        TimedEntry s = SILENCED.get(entity.getUUID());
        TimedEntry o = OVERCHARGE.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new RuneStatusSyncPayload(entity.getId(),
                        b != null ? b.ticksLeft : 0,
                        s != null ? s.ticksLeft : 0,
                        o != null ? o.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (BRANDS.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        TimedEntry b = BRANDS.remove(e.getUUID());
        TimedEntry s = SILENCED.remove(e.getUUID());
        TimedEntry o = OVERCHARGE.remove(e.getUUID());
        ServerLevel lvl = b != null ? b.level : (s != null ? s.level : (o != null ? o.level : null));
        if (lvl != null) sync(lvl, e);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickTimedMap(BRANDS);
        tickTimedMap(OVERCHARGE);

        if (!SILENCED.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = SILENCED.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (t.entity instanceof Creeper creeper) {
                    creeper.setSwellDir(-1);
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

        // Тик Руны Возврата
        if (!WAYPOINTS.isEmpty()) {
            Iterator<Map.Entry<UUID, WaypointEntry>> wit = WAYPOINTS.entrySet().iterator();
            while (wit.hasNext()) {
                WaypointEntry w = wit.next().getValue();
                w.ticksLeft--;
                if (w.ticksLeft <= 0) wit.remove();
            }
        }

        // Тик активных Рун-Мин (взрыв при приближении любого врага ближе 2.4 бл.!)
        if (!MINES.isEmpty()) {
            List<FloorRuneMine> triggered = null;
            Iterator<FloorRuneMine> mit = MINES.iterator();
            while (mit.hasNext()) {
                FloorRuneMine m = mit.next();
                m.ticksLeft--;
                if (m.ticksLeft <= 0) {
                    mit.remove();
                    continue;
                }
                if (m.ticksLeft < 312 && m.ticksLeft % 3 == 0) {
                    List<LivingEntity> near = m.level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(m.pos, m.pos).inflate(2.4, 2.4, 2.4),
                            e -> e.isAlive() && !e.getUUID().equals(m.casterId) && e.position().distanceTo(m.pos) <= 2.4);
                    if (!near.isEmpty()) {
                        mit.remove();
                        if (triggered == null) triggered = new ArrayList<>();
                        triggered.add(m);
                    }
                }
            }
            if (triggered != null) {
                for (FloorRuneMine m : triggered) {
                    detonateMine(m, 1.0f);
                }
            }
        }
    }

    private static void tickTimedMap(Map<UUID, TimedEntry> map) {
        if (map.isEmpty()) return;
        Iterator<Map.Entry<UUID, TimedEntry>> it = map.entrySet().iterator();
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
}
