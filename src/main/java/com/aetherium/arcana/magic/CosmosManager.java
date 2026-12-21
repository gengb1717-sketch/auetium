package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.CosmosStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Серверный менеджер Пробуждённой Школы Гравитации («Первозданный Космос», v0.50.0):
 * - Статус «Гравитационный Разлом» (до 3 стаков): +12% урона за стак, при поглощении даёт мощный бонус.
 * - Безопасная защита от урона падением после космических взлётов.
 * Все коллекции потокобезопасны (ConcurrentHashMap + обход по снимку).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class CosmosManager {

    public static final int MAX_RIFT_STACKS = 3;

    private static final Map<UUID, RiftEntry> RIFT_ENTRIES = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> FALL_SAFE = new ConcurrentHashMap<>();

    private static class RiftEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int stacks;
        int remainingTicks;
        int syncTimer;

        RiftEntry(ServerLevel level, LivingEntity entity, int stacks, int remainingTicks) {
            this.level = level;
            this.entity = entity;
            this.stacks = stacks;
            this.remainingTicks = remainingTicks;
        }
    }

    public static void grantFallProtection(LivingEntity entity, int ticks) {
        if (entity != null && ticks > 0) {
            FALL_SAFE.merge(entity.getUUID(), ticks, Math::max);
        }
    }

    public static int getRiftStacks(LivingEntity entity) {
        if (entity == null) return 0;
        RiftEntry e = RIFT_ENTRIES.get(entity.getUUID());
        return (e != null && e.remainingTicks > 0) ? e.stacks : 0;
    }

    public static void addRiftStacks(ServerLevel level, LivingEntity entity, int add, int durationTicks) {
        if (entity == null || !entity.isAlive() || add <= 0 || durationTicks <= 0) return;
        UUID id = entity.getUUID();
        RiftEntry entry = RIFT_ENTRIES.get(id);
        if (entry != null && entry.level == level) {
            entry.stacks = Math.min(MAX_RIFT_STACKS, entry.stacks + add);
            entry.remainingTicks = Math.max(entry.remainingTicks, durationTicks);
            sync(entry);
        } else {
            RiftEntry created = new RiftEntry(level, entity, Math.min(MAX_RIFT_STACKS, add), durationTicks);
            RIFT_ENTRIES.put(id, created);
            sync(created);
        }
    }

    public static int consumeRiftStacks(LivingEntity entity) {
        if (entity == null) return 0;
        RiftEntry entry = RIFT_ENTRIES.remove(entity.getUUID());
        if (entry == null) return 0;
        int val = entry.stacks;
        syncClear(entry.level, entity);
        return val;
    }

    public static float dealCosmosDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                         int addRift, boolean consumeRift, float zeroGBonusMult,
                                         String spellId, int extraComboXp) {
        if (target == null || !target.isAlive() || baseAmount <= 0.0f) return 0.0f;
        ServerPlayer caster = casterId != null ? level.getServer().getPlayerList().getPlayer(casterId) : null;
        float wizardMult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

        int consumed = consumeRift ? consumeRiftStacks(target) : 0;
        int active = consumeRift ? consumed : getRiftStacks(target);
        float riftMult = consumeRift ? (1.0f + consumed * 0.22f) : (1.0f + active * 0.12f);
        float floatMult = (zeroGBonusMult > 1.0f && (GravityManager.isZeroG(target) || !target.onGround()))
                ? zeroGBonusMult : 1.0f;

        float total = baseAmount * wizardMult * riftMult * floatMult;
        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), total);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (consumed > 0 ? consumed * 3 : 0));
        } else {
            target.hurt(level.damageSources().magic(), total);
        }

        if (consumed > 0) {
            Vec3 mid = target.position().add(0.0, target.getBbHeight() * 0.55, 0.0);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.15f, 0.78f + consumed * 0.12f);
            PacketDistributor.sendToPlayersNear(level, null, mid.x, mid.y, mid.z, 160.0,
                    new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, mid.x, mid.y, mid.z, 1.0, 1.0, 0.0, 0.85f + consumed * 0.35f));
        }
        if (target.isAlive() && addRift > 0) {
            addRiftStacks(level, target, addRift, 140);
        }
        return total;
    }

    private static void sync(RiftEntry entry) {
        LivingEntity e = entry.entity;
        PacketDistributor.sendToPlayersNear(entry.level, null, e.getX(), e.getY(), e.getZ(), 144.0,
                new CosmosStatusSyncPayload(e.getId(), entry.stacks, entry.remainingTicks));
    }

    private static void syncClear(ServerLevel level, LivingEntity e) {
        PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY(), e.getZ(), 144.0,
                new CosmosStatusSyncPayload(e.getId(), 0, 0));
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (FALL_SAFE.containsKey(event.getEntity().getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        UUID id = event.getEntity().getUUID();
        FALL_SAFE.remove(id);
        RiftEntry entry = RIFT_ENTRIES.remove(id);
        if (entry != null) {
            syncClear(entry.level, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        RIFT_ENTRIES.clear();
        FALL_SAFE.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!FALL_SAFE.isEmpty()) {
            for (Map.Entry<UUID, Integer> e : new ArrayList<>(FALL_SAFE.entrySet())) {
                int left = e.getValue() - 1;
                if (left <= 0) FALL_SAFE.remove(e.getKey(), e.getValue());
                else FALL_SAFE.replace(e.getKey(), e.getValue(), left);
            }
        }
        if (RIFT_ENTRIES.isEmpty()) return;
        for (RiftEntry entry : new ArrayList<>(RIFT_ENTRIES.values())) {
            LivingEntity entity = entry.entity;
            if (!entity.isAlive() || entity.isRemoved()) {
                RIFT_ENTRIES.remove(entity.getUUID(), entry);
                syncClear(entry.level, entity);
                continue;
            }
            entry.remainingTicks--;
            if (entry.remainingTicks <= 0) {
                RIFT_ENTRIES.remove(entity.getUUID(), entry);
                syncClear(entry.level, entity);
            } else {
                entry.syncTimer++;
                if (entry.syncTimer >= 12) {
                    entry.syncTimer = 0;
                    sync(entry);
                }
            }
        }
    }
}
