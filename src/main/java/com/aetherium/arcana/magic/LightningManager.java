package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.LightningStatusSyncPayload;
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
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальные боевые механики Школы Молний (v0.19.0):
 * 1. Статический Заряд (1..3 стака): окружает цель живыми дугами тока; на 3-м стаке
 *    происходит ПЕРЕГРУЗКА (Overload) — взрыв молнии, микро-оглушение (0.6с) и цепной разряд на соседа!
 * 2. Электрический Паралич (Stun): краткая остановка от перегрузки / столкновения Магнитного Полюса.
 * 3. Фазовая неуязвимость Шага Молнии (Volt Step) и защита от урона от падения.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class LightningManager {

    private static final Map<UUID, ChargeEntry> CHARGES = new HashMap<>();
    private static final Map<UUID, StunEntry> STUNS = new HashMap<>();
    private static final Map<UUID, Integer> VOLT_INVULN = new HashMap<>();
    private static final Map<UUID, Integer> FALL_SAFE = new HashMap<>();

    private static class ChargeEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int stacks;
        int ticksLeft;

        ChargeEntry(ServerLevel level, LivingEntity entity, int stacks, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.stacks = stacks;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class StunEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        StunEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static int getChargeStacks(LivingEntity entity) {
        ChargeEntry e = CHARGES.get(entity.getUUID());
        return e != null ? e.stacks : 0;
    }

    public static void grantVoltInvuln(LivingEntity entity, int ticks) {
        if (ticks > 0) {
            VOLT_INVULN.merge(entity.getUUID(), ticks, Math::max);
            FALL_SAFE.merge(entity.getUUID(), ticks + 50, Math::max);
        }
    }

    public static void applyShockStun(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        StunEntry cur = STUNS.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else STUNS.put(entity.getUUID(), new StunEntry(level, entity, durationTicks));

        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 5, false, false));
        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.15));
        entity.hurtMarked = true;
        sync(level, entity);
    }

    /**
     * Добавляет стаки Статического Заряда. При достижении 3 стаков немедленно взрывается Перегрузкой!
     * Возвращает true, если сработала Перегрузка.
     */
    public static boolean addStaticCharge(ServerLevel level, UUID casterId, LivingEntity entity, int addStacks, int durationTicks) {
        if (!entity.isAlive() || addStacks <= 0 || durationTicks <= 0) return false;
        ChargeEntry cur = CHARGES.get(entity.getUUID());
        int total = (cur != null ? cur.stacks : 0) + addStacks;

        if (total >= 3) {
            // ПЕРЕГРУЗКА! Сбрасываем стаки, наносим взрывной урон, оглушаем на 12 тиков и бьём соседа!
            CHARGES.remove(entity.getUUID());
            sync(level, entity);
            triggerOverload(level, casterId, entity);
            return true;
        }

        if (cur != null) {
            cur.stacks = total;
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            CHARGES.put(entity.getUUID(), new ChargeEntry(level, entity, total, durationTicks));
        }
        sync(level, entity);
        return false;
    }

    public static int consumeAllCharges(ServerLevel level, LivingEntity entity) {
        ChargeEntry rem = CHARGES.remove(entity.getUUID());
        if (rem != null) {
            sync(level, entity);
            return rem.stacks;
        }
        return 0;
    }

    private static void triggerOverload(ServerLevel level, UUID casterId, LivingEntity target) {
        Vec3 pos = target.position().add(0, target.getBbHeight() * 0.55, 0);
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.55f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.15f, 1.65f);
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, pos.x, pos.y, pos.z, 1, 1, 0, 1.85f));

        boolean wasAlive = target.isAlive();
        target.hurt(level.damageSources().lightningBolt(), 8.5f * mult);
        if (target.isAlive()) {
            applyShockStun(level, target, 12);
        }
        if (caster != null) {
            WizardProgressionManager.grantCombatXp(caster, "lightning_overload", target, wasAlive && !target.isAlive(), 4);
        }

        // Цепная дуга Перегрузки перескакивает на ближайшего соседа в 7 бл.!
        LivingEntity neighbor = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(7.0, 4.0, 7.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && !e.getUUID().equals(target.getUUID()))
                .stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                .orElse(null);
        if (neighbor != null) {
            Vec3 np = neighbor.position().add(0, neighbor.getBbHeight() * 0.55, 0);
            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, pos.x, pos.y, pos.z, np.x, np.y, np.z, 1.15f));
            neighbor.hurt(level.damageSources().lightningBolt(), 5.5f * mult);
            // Вешаем соседу 1 стак Заряда (без рекурсивной перегрузки в том же тике)
            if (neighbor.isAlive() && getChargeStacks(neighbor) < 2) {
                ChargeEntry nc = CHARGES.get(neighbor.getUUID());
                if (nc != null) {
                    nc.stacks = Math.min(2, nc.stacks + 1);
                    nc.ticksLeft = Math.max(nc.ticksLeft, 120);
                } else {
                    CHARGES.put(neighbor.getUUID(), new ChargeEntry(level, neighbor, 1, 120));
                }
                sync(level, neighbor);
            }
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        ChargeEntry c = CHARGES.get(entity.getUUID());
        StunEntry s = STUNS.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new LightningStatusSyncPayload(entity.getId(),
                        c != null ? c.stacks : 0,
                        c != null ? c.ticksLeft : 0,
                        s != null ? s.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (VOLT_INVULN.containsKey(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (FALL_SAFE.containsKey(event.getEntity().getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        ChargeEntry c = CHARGES.remove(e.getUUID());
        StunEntry s = STUNS.remove(e.getUUID());
        VOLT_INVULN.remove(e.getUUID());
        FALL_SAFE.remove(e.getUUID());
        ServerLevel lvl = c != null ? c.level : (s != null ? s.level : null);
        if (lvl != null) sync(lvl, e);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickMap(VOLT_INVULN);
        tickMap(FALL_SAFE);

        if (!CHARGES.isEmpty()) {
            Iterator<Map.Entry<UUID, ChargeEntry>> it = CHARGES.entrySet().iterator();
            while (it.hasNext()) {
                ChargeEntry c = it.next().getValue();
                if (!c.entity.isAlive() || c.entity.isRemoved()) { it.remove(); continue; }
                c.ticksLeft--;
                if (c.ticksLeft <= 0) {
                    it.remove();
                    sync(c.level, c.entity);
                } else if (c.ticksLeft % 20 == 0) {
                    sync(c.level, c.entity);
                }
            }
        }

        if (!STUNS.isEmpty()) {
            Iterator<Map.Entry<UUID, StunEntry>> it = STUNS.entrySet().iterator();
            while (it.hasNext()) {
                StunEntry s = it.next().getValue();
                if (!s.entity.isAlive() || s.entity.isRemoved()) { it.remove(); continue; }
                s.ticksLeft--;
                if (s.ticksLeft <= 0) {
                    it.remove();
                    sync(s.level, s.entity);
                    continue;
                }
                s.entity.setDeltaMovement(0, Math.min(0, s.entity.getDeltaMovement().y), 0);
                s.entity.hurtMarked = true;
            }
        }
    }

    private static void tickMap(Map<UUID, Integer> map) {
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
