package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.FreezeSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Серверная система полной статуйной заморозки существ во льду + управление
 * временными коллизиями ледяных построек (Инеевый Мост и Ледяной Пьедестал).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class FreezeManager {

    private static final Map<UUID, FrozenEntry> FROZEN = new HashMap<>();
    private static final Map<UUID, Integer> ICE_FALL_SAFE = new HashMap<>();
    private static final Map<ResourceKey<Level>, Set<BlockPos>> TEMP_BARRIERS = new HashMap<>();

    private static class FrozenEntry {
        final ServerLevel level;
        final LivingEntity entity;
        double x, y, z;
        final float yRot, xRot, yHeadRot, yBodyRot;
        final boolean prevNoAi;
        int remainingTicks;

        FrozenEntry(ServerLevel level, LivingEntity entity, int ticks) {
            this.level = level;
            this.entity = entity;
            this.x = entity.getX();
            this.y = entity.getY();
            this.z = entity.getZ();
            this.yRot = entity.getYRot();
            this.xRot = entity.getXRot();
            this.yHeadRot = entity.yHeadRot;
            this.yBodyRot = entity.yBodyRot;
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.remainingTicks = ticks;
        }
    }

    public static boolean isFrozen(LivingEntity entity) {
        return FROZEN.containsKey(entity.getUUID());
    }

    public static void grantFallProtection(LivingEntity entity, int ticks) {
        if (ticks > 0) {
            ICE_FALL_SAFE.merge(entity.getUUID(), ticks, Math::max);
        }
    }

    /**
     * Ставит невидимый блок опоры ТОЛЬКО в пустой воздух (не затирает существующие блоки!),
     * чтобы игрок мог свободно ходить, бегать и прыгать по Инеевому Мосту и Пьедесталу.
     */
    public static boolean placeTemporaryBarrier(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) return false;
        if (!level.getBlockState(pos).isAir()) return false;
        BlockPos imm = pos.immutable();
        level.setBlock(imm, Blocks.BARRIER.defaultBlockState(), 3);
        TEMP_BARRIERS.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(imm);
        return true;
    }

    public static void clearTemporaryBarriers(ServerLevel level, Collection<BlockPos> positions) {
        Set<BlockPos> global = TEMP_BARRIERS.get(level.dimension());
        for (BlockPos pos : positions) {
            if (level.isInWorldBounds(pos) && level.getBlockState(pos).is(Blocks.BARRIER)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
            if (global != null) global.remove(pos);
        }
    }

    public static void moveFrozenAnchor(LivingEntity entity, double nx, double ny, double nz) {
        FrozenEntry entry = FROZEN.get(entity.getUUID());
        if (entry != null) {
            entry.x = nx;
            entry.y = ny;
            entry.z = nz;
            entity.setPos(nx, ny, nz);
            entity.fallDistance = 0.0f;
            entity.hurtMarked = true;
        }
    }

    public static void freezeEntity(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;

        FrozenEntry existing = FROZEN.get(entity.getUUID());
        if (existing != null) {
            existing.remainingTicks = Math.max(existing.remainingTicks, durationTicks);
            syncToClients(existing);
            return;
        }

        FrozenEntry entry = new FrozenEntry(level, entity, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.getNavigation().stop();
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), 180));
        FROZEN.put(entity.getUUID(), entry);

        level.playSound(null, entity.getX(), entity.getY() + 0.6, entity.getZ(),
                SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.9f, 1.45f);
        syncToClients(entry);
    }

    public static void unfreezeEntity(LivingEntity entity, boolean shatterVfx) {
        FrozenEntry entry = FROZEN.remove(entity.getUUID());
        if (entry == null) return;
        restoreEntity(entry, shatterVfx);
    }

    private static void restoreEntity(FrozenEntry entry, boolean shatterVfx) {
        LivingEntity entity = entry.entity;
        if (entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        PacketDistributor.sendToPlayersNear(entry.level, null, entry.x, entry.y, entry.z, 96.0,
                new FreezeSyncPayload(entity.getId(), 0, entry.yRot, entry.xRot, entry.yHeadRot, entry.yBodyRot));

        if (shatterVfx) {
            entry.level.playSound(null, entry.x, entry.y + 0.6, entry.z,
                    SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
            PacketDistributor.sendToPlayersNear(entry.level, null, entry.x, entry.y + entity.getBbHeight() * 0.5, entry.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, entry.x, entry.y + entity.getBbHeight() * 0.5, entry.z,
                            0, 1, 0, Math.max(0.8f, entity.getBbWidth())));
        }
    }

    private static void syncToClients(FrozenEntry entry) {
        PacketDistributor.sendToPlayersNear(entry.level, null, entry.x, entry.y, entry.z, 96.0,
                new FreezeSyncPayload(entry.entity.getId(), entry.remainingTicks,
                        entry.yRot, entry.xRot, entry.yHeadRot, entry.yBodyRot));
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<ResourceKey<Level>, Set<BlockPos>> entry : TEMP_BARRIERS.entrySet()) {
            ServerLevel sl = event.getServer().getLevel(entry.getKey());
            if (sl != null) {
                for (BlockPos pos : entry.getValue()) {
                    if (sl.isInWorldBounds(pos) && sl.getBlockState(pos).is(Blocks.BARRIER)) {
                        sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        TEMP_BARRIERS.clear();
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (ICE_FALL_SAFE.containsKey(event.getEntity().getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ICE_FALL_SAFE.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> fit = ICE_FALL_SAFE.entrySet().iterator();
            while (fit.hasNext()) {
                Map.Entry<UUID, Integer> e = fit.next();
                int left = e.getValue() - 1;
                if (left <= 0) fit.remove();
                else e.setValue(left);
            }
        }

        if (FROZEN.isEmpty()) return;
        Iterator<Map.Entry<UUID, FrozenEntry>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            FrozenEntry entry = it.next().getValue();
            LivingEntity entity = entry.entity;

            if (!entity.isAlive() || entity.isRemoved()) {
                it.remove();
                restoreEntity(entry, true);
                continue;
            }

            entry.remainingTicks--;
            if (entry.remainingTicks <= 0) {
                it.remove();
                restoreEntity(entry, true);
                continue;
            }

            entity.setDeltaMovement(Vec3.ZERO);
            entity.fallDistance = 0.0f;
            if (entity.distanceToSqr(entry.x, entry.y, entry.z) > 1e-4) {
                entity.setPos(entry.x, entry.y, entry.z);
            }
            entity.setYRot(entry.yRot);
            entity.yRotO = entry.yRot;
            entity.setXRot(entry.xRot);
            entity.xRotO = entry.xRot;
            entity.setYHeadRot(entry.yHeadRot);
            entity.yHeadRotO = entry.yHeadRot;
            entity.setYBodyRot(entry.yBodyRot);
            entity.yBodyRotO = entry.yBodyRot;
            entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), 160));
            entity.hurtMarked = true;

            if (entry.remainingTicks % 10 == 0) {
                syncToClients(entry);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        ICE_FALL_SAFE.remove(entity.getUUID());
        if (FROZEN.containsKey(entity.getUUID())) {
            unfreezeEntity(entity, true);
        }
    }
}
