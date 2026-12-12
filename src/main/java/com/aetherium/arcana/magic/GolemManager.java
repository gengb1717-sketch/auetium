package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ArcaneGolemEntity;
import com.aetherium.arcana.network.GolemStatusSyncPayload;
import com.aetherium.arcana.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Управляет призывом и командами НАСТОЯЩИХ 3D-мобов ArcaneGolemEntity + Экзо-Бронёй Голема!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GolemManager {

    public static final int KIND_BRAWLER = ArcaneGolemEntity.VARIANT_BRAWLER;
    public static final int KIND_TURRET = ArcaneGolemEntity.VARIANT_ARTILLERY;
    public static final int KIND_BULWARK = ArcaneGolemEntity.VARIANT_BULWARK;
    public static final int KIND_KAMIKAZE = ArcaneGolemEntity.VARIANT_KAMIKAZE;
    public static final int KIND_COLOSSUS = ArcaneGolemEntity.VARIANT_COLOSSUS;

    private static final Map<UUID, ExoEntry> EXO_ARMOR = new HashMap<>();

    private static class ExoEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        ExoEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static ArcaneGolemEntity spawnRealGolem(ServerLevel level, UUID ownerId, int variant, Vec3 pos, float yawDeg, int durationTicks) {
        // Ограничиваем число обычных бойцов/турелей/стражей (макс. 2 одного типа, 1 Колосс)
        int limit = (variant == KIND_COLOSSUS) ? 1 : (variant == KIND_KAMIKAZE ? 5 : 2);
        List<ArcaneGolemEntity> existing = level.getEntitiesOfClass(ArcaneGolemEntity.class,
                        new AABB(pos, pos).inflate(48.0),
                        g -> g.isAlive() && ownerId.equals(g.getOwnerId()) && g.getVariant() == variant)
                .stream()
                .sorted(Comparator.comparingInt(g -> g.tickCount))
                .toList();
        if (existing.size() >= limit) {
            existing.get(existing.size() - 1).discard();
        }

        ArcaneGolemEntity golem = ModEntities.ARCANE_GOLEM.get().create(level);
        if (golem == null) return null;
        golem.moveTo(pos.x, pos.y + 0.05, pos.z, yawDeg, 0.0f);
        golem.yBodyRot = yawDeg;
        golem.yHeadRot = yawDeg;
        golem.configure(ownerId, variant, durationTicks);
        level.addFreshEntity(golem);
        return golem;
    }

    public static int overdriveOwnerGolems(ServerLevel level, UUID ownerId, Vec3 center, int extraLife, int boostTicks) {
        int count = 0;
        for (ArcaneGolemEntity g : level.getEntitiesOfClass(ArcaneGolemEntity.class,
                new AABB(center, center).inflate(36.0),
                ent -> ent.isAlive() && ownerId.equals(ent.getOwnerId()))) {
            g.activateOverdrive(extraLife, boostTicks);
            count++;
        }
        return count;
    }

    public static int triggerDetonateAll(ServerLevel level, UUID ownerId, Vec3 center) {
        int count = 0;
        for (ArcaneGolemEntity g : level.getEntitiesOfClass(ArcaneGolemEntity.class,
                new AABB(center, center).inflate(36.0),
                ent -> ent.isAlive() && ownerId.equals(ent.getOwnerId()))) {
            g.triggerSuicideRush();
            count++;
        }
        return count;
    }

    public static void applyExoArmor(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        ExoEntry cur = EXO_ARMOR.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else EXO_ARMOR.put(entity.getUUID(), new ExoEntry(level, entity, durationTicks));
        syncExo(level, entity);
    }

    private static void syncExo(ServerLevel level, LivingEntity entity) {
        ExoEntry e = EXO_ARMOR.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new GolemStatusSyncPayload(entity.getId(), e != null ? e.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (EXO_ARMOR.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 0.65f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        ExoEntry rem = EXO_ARMOR.remove(event.getEntity().getUUID());
        if (rem != null) syncExo(rem.level, event.getEntity());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!EXO_ARMOR.isEmpty()) {
            Iterator<Map.Entry<UUID, ExoEntry>> eit = EXO_ARMOR.entrySet().iterator();
            while (eit.hasNext()) {
                ExoEntry e = eit.next().getValue();
                if (!e.entity.isAlive() || e.entity.isRemoved()) {
                    eit.remove();
                    continue;
                }
                e.ticksLeft--;
                if (e.ticksLeft <= 0) {
                    eit.remove();
                    syncExo(e.level, e.entity);
                } else if (e.ticksLeft % 20 == 0) {
                    syncExo(e.level, e.entity);
                }
            }
        }
    }
}
