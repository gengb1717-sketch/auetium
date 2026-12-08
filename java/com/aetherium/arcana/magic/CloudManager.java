package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.CloudStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class CloudManager {

    private static final Map<UUID, SleepEntry> SLEEPING = new HashMap<>();
    private static final Map<UUID, SunEntry> SUN_BLESSED = new HashMap<>();
    private static final Map<UUID, Integer> FALL_PROTECT = new HashMap<>();

    private static class SleepEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final boolean prevNoAi;
        int ticksLeft;
        int graceTicks;

        SleepEntry(ServerLevel level, LivingEntity entity, int ticks) {
            this.level = level;
            this.entity = entity;
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.ticksLeft = ticks;
            this.graceTicks = 3;
        }
    }

    private static class SunEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        SunEntry(ServerLevel level, LivingEntity entity, int ticks) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticks;
        }
    }

    public static boolean isSleeping(LivingEntity entity) {
        return SLEEPING.containsKey(entity.getUUID());
    }

    public static void putToSleep(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;

        SleepEntry existing = SLEEPING.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, entity);
            return;
        }

        SleepEntry entry = new SleepEntry(level, entity, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 2, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 1, false, true));
        }
        entity.setXRot(36.0f);
        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.15));
        SLEEPING.put(entity.getUUID(), entry);

        level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.55f);
        sync(level, entity);
    }

    public static boolean consumeSleepForCombo(ServerLevel level, LivingEntity entity) {
        SleepEntry entry = SLEEPING.remove(entity.getUUID());
        if (entry == null) return false;
        restoreSleeping(entry, true);
        return true;
    }

    public static void wakeUp(LivingEntity entity, boolean critBurst) {
        SleepEntry entry = SLEEPING.remove(entity.getUUID());
        if (entry == null) return;
        restoreSleeping(entry, critBurst);
    }

    private static void restoreSleeping(SleepEntry entry, boolean critBurst) {
        LivingEntity entity = entry.entity;
        if (entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        sync(entry.level, entity);
        if (critBurst) {
            Vec3 pos = entity.position().add(0, entity.getBbHeight() * 0.65, 0);
            entry.level.playSound(null, pos.x, pos.y, pos.z,
                    SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.95f, 1.35f);
            PacketDistributor.sendToPlayersNear(entry.level, null, pos.x, pos.y, pos.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, pos.x, pos.y, pos.z, 1, 1, 0,
                            Math.max(1.0f, entity.getBbWidth() * 1.4f)));
        }
    }

    public static void applySunBlessing(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        SunEntry cur = SUN_BLESSED.get(entity.getUUID());
        if (cur != null) {
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            SUN_BLESSED.put(entity.getUUID(), new SunEntry(level, entity, durationTicks));
        }
        sync(level, entity);
    }

    public static void grantFallProtection(LivingEntity entity, int ticks) {
        FALL_PROTECT.merge(entity.getUUID(), ticks, Math::max);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        SleepEntry sl = SLEEPING.get(entity.getUUID());
        SunEntry su = SUN_BLESSED.get(entity.getUUID());
        int slTicks = sl != null ? sl.ticksLeft : 0;
        int suTicks = su != null ? su.ticksLeft : 0;
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new CloudStatusSyncPayload(entity.getId(), slTicks, suTicks));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        SleepEntry entry = SLEEPING.get(entity.getUUID());
        if (entry != null && entry.graceTicks <= 0 && event.getAmount() > 0.25f) {
            SLEEPING.remove(entity.getUUID());
            event.setAmount(event.getAmount() * 1.60f);
            restoreSleeping(entry, true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (FALL_PROTECT.containsKey(entity.getUUID()) || SUN_BLESSED.containsKey(entity.getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        SleepEntry sl = SLEEPING.remove(entity.getUUID());
        if (sl != null) restoreSleeping(sl, false);
        SunEntry su = SUN_BLESSED.remove(entity.getUUID());
        if (su != null) sync(su.level, entity);
        FALL_PROTECT.remove(entity.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SLEEPING.isEmpty()) {
            Iterator<Map.Entry<UUID, SleepEntry>> it = SLEEPING.entrySet().iterator();
            while (it.hasNext()) {
                SleepEntry e = it.next().getValue();
                LivingEntity ent = e.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    restoreSleeping(e, false);
                    continue;
                }
                if (e.graceTicks > 0) e.graceTicks--;
                e.ticksLeft--;
                if (e.ticksLeft <= 0) {
                    it.remove();
                    restoreSleeping(e, false);
                    continue;
                }
                if (ent instanceof Mob mob) {
                    mob.setTarget(null);
                    Vec3 v = ent.getDeltaMovement();
                    ent.setDeltaMovement(v.x * 0.55, Math.max(-0.18, v.y * 0.85), v.z * 0.55);
                    ent.setXRot(36.0f);
                    ent.xRotO = 36.0f;
                    ent.hurtMarked = true;
                }
                if (e.ticksLeft % 15 == 0) sync(e.level, ent);
            }
        }

        if (!SUN_BLESSED.isEmpty()) {
            Iterator<Map.Entry<UUID, SunEntry>> it = SUN_BLESSED.entrySet().iterator();
            while (it.hasNext()) {
                SunEntry s = it.next().getValue();
                if (!s.entity.isAlive() || s.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                s.ticksLeft--;
                if (s.ticksLeft <= 0) {
                    it.remove();
                    sync(s.level, s.entity);
                } else if (s.ticksLeft % 20 == 0) {
                    sync(s.level, s.entity);
                }
            }
        }

        if (!FALL_PROTECT.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> fit = FALL_PROTECT.entrySet().iterator();
            while (fit.hasNext()) {
                Map.Entry<UUID, Integer> en = fit.next();
                int left = en.getValue() - 1;
                if (left <= 0) fit.remove();
                else en.setValue(left);
            }
        }
    }
}
