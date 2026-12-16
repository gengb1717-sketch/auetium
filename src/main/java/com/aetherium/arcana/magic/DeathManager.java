package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ShadowReaperEntity;
import com.aetherium.arcana.entity.UndeadServantEntity;
import com.aetherium.arcana.network.DeathStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Чистая, понятная и 100% защищённая от крашей система Школы Смерти (v0.27.0):
 * - Реальная 3D-армия: Костяные Воины, Пепельные Стрелки, Костяные Крушители (UndeadServantEntity, до 9)
 *   + 3.2-метровый 3D-босс Теневой Жнец (ShadowReaperEntity)!
 * - Разложение (Decay, от Костяного Копья): ваша нежить бьёт цель на +25% сильнее.
 * - Печать Смерти (Curse): +35% урона по цели от ВСЕГО, -30% её урона; при смерти взрывается костями (9 AoE) и поднимает Костяного Воина!
 * - Павшие души (Corpse Ash): запоминаются на 45с для бонусных призывов и «Взрыва Трупов».
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class DeathManager {

    private static final int MAX_SERVANTS_PER_MAGE = 9;

    private static final Map<UUID, TimedEntry> DECAYED = new ConcurrentHashMap<>();
    private static final Map<UUID, CurseEntry> CURSED = new ConcurrentHashMap<>();
    private static final Map<UUID, UndeadServantEntity> SERVANTS = new ConcurrentHashMap<>();
    private static final Map<UUID, ShadowReaperEntity> REAPERS = new ConcurrentHashMap<>();
    private static final List<CorpseEntry> CORPSES = new ArrayList<>();
    private static final List<PendingRise> PENDING_RISES = new ArrayList<>();

    private record PendingRise(ServerLevel level, UUID ownerId, int variant, Vec3 pos, int durationTicks, boolean explodeCorpse) {}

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

    private static class CurseEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;

        CurseEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class CorpseEntry {
        final ServerLevel level;
        final Vec3 pos;
        int ticksLeft;

        CorpseEntry(ServerLevel level, Vec3 pos, int ticksLeft) {
            this.level = level;
            this.pos = pos;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isDecayed(LivingEntity entity) {
        return DECAYED.containsKey(entity.getUUID());
    }

    public static boolean isCursed(LivingEntity entity) {
        return CURSED.containsKey(entity.getUUID());
    }

    public static boolean hasActiveReaper(UUID ownerId) {
        ShadowReaperEntity sr = REAPERS.get(ownerId);
        return sr != null && sr.isAlive() && !sr.isRemoved();
    }

    public static boolean isFriendlyTarget(LivingEntity entity, UUID casterId) {
        if (casterId == null) return false;
        if (entity.getUUID().equals(casterId)) return true;
        if (entity instanceof UndeadServantEntity us && casterId.equals(us.getOwnerId())) return true;
        if (entity instanceof ShadowReaperEntity sr && casterId.equals(sr.getOwnerId())) return true;
        return false;
    }

    public static void applyDecay(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        DECAYED.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static void applyCurse(ServerLevel level, UUID casterId, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, casterId)) return;
        CURSED.put(entity.getUUID(), new CurseEntry(level, entity, casterId, durationTicks));
        sync(level, entity);
    }

    public static void queueShadowRise(ServerLevel level, UUID ownerId, int variant, Vec3 pos, int durationTicks, boolean explodeCorpse) {
        PENDING_RISES.add(new PendingRise(level, ownerId, variant, pos, durationTicks, explodeCorpse));
    }

    public static UndeadServantEntity spawnServant(ServerLevel level, UUID ownerId, int variant, Vec3 pos, float yaw, int durationTicks) {
        enforceServantCap(ownerId);
        UndeadServantEntity servant = ModEntities.UNDEAD_SERVANT.get().create(level);
        if (servant == null) return null;

        servant.moveTo(pos.x, pos.y + 0.05, pos.z, yaw, 0.0f);
        servant.initServant(ownerId, variant, durationTicks);
        String name = switch (variant) {
            case UndeadServantEntity.VARIANT_JUGGERNAUT -> "Костяной Крушитель";
            case UndeadServantEntity.VARIANT_ARCHER -> "Пепельный Стрелок";
            default -> "Костяной Воин";
        };
        servant.setCustomName(Component.literal(name).withStyle(ChatFormatting.GRAY));
        servant.setCustomNameVisible(false);

        level.addFreshEntity(servant);
        SERVANTS.put(servant.getUUID(), servant);

        // Тихий треск земли и кости (никаких слепящих вихрей!)
        level.playSound(null, pos.x, pos.y + 0.4, pos.z, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 0.85f, 0.65f);
        level.playSound(null, pos.x, pos.y + 0.4, pos.z, SoundEvents.SKELETON_STEP, SoundSource.PLAYERS, 0.90f, 0.80f);
        return servant;
    }

    public static ShadowReaperEntity spawnShadowReaper(ServerLevel level, UUID ownerId, Vec3 pos, float yaw, int durationTicks) {
        ShadowReaperEntity prev = REAPERS.remove(ownerId);
        if (prev != null && prev.isAlive()) prev.discard();

        ShadowReaperEntity reaper = ModEntities.SHADOW_REAPER.get().create(level);
        if (reaper == null) return null;
        reaper.moveTo(pos.x, pos.y + 0.1, pos.z, yaw, 0.0f);
        reaper.initReaper(ownerId, durationTicks);
        reaper.setCustomName(Component.literal("Теневой Жнец").withStyle(ChatFormatting.WHITE));
        reaper.setCustomNameVisible(false);
        level.addFreshEntity(reaper);
        REAPERS.put(ownerId, reaper);
        return reaper;
    }

    private static void enforceServantCap(UUID ownerId) {
        List<UndeadServantEntity> owned = new ArrayList<>();
        for (UndeadServantEntity us : new ArrayList<>(SERVANTS.values())) {
            if (!us.isAlive() || us.isRemoved()) {
                SERVANTS.remove(us.getUUID());
                continue;
            }
            if (ownerId.equals(us.getOwnerId())) owned.add(us);
        }
        if (owned.size() >= MAX_SERVANTS_PER_MAGE) {
            owned.sort(Comparator.comparingInt(UndeadServantEntity::getLifeTicks));
            UndeadServantEntity oldest = owned.get(0);
            SERVANTS.remove(oldest.getUUID());
            oldest.discard();
        }
    }

    public static int consumeCorpsesCount(ServerLevel level, Vec3 center, double radius, int maxCount) {
        int taken = 0;
        Iterator<CorpseEntry> it = CORPSES.iterator();
        while (it.hasNext() && taken < maxCount) {
            CorpseEntry c = it.next();
            if (c.level == level && c.pos.distanceTo(center) <= radius) {
                it.remove();
                taken++;
            }
        }
        return taken;
    }

    public static List<Vec3> consumeNearbyCorpses(ServerLevel level, Vec3 center, double radius, int maxCount) {
        List<Vec3> out = new ArrayList<>();
        Iterator<CorpseEntry> it = CORPSES.iterator();
        while (it.hasNext() && out.size() < maxCount) {
            CorpseEntry c = it.next();
            if (c.level == level && c.pos.distanceTo(center) <= radius) {
                out.add(c.pos);
                it.remove();
            }
        }
        return out;
    }

    public static Vec3 sacrificeOldestServantPos(ServerLevel level, UUID ownerId, Vec3 origin, double maxDist) {
        UndeadServantEntity oldest = SERVANTS.values().stream()
                .filter(us -> us.isAlive() && !us.isRemoved() && us.level() == level
                        && ownerId.equals(us.getOwnerId()) && us.position().distanceTo(origin) <= maxDist)
                .min(Comparator.comparingInt(UndeadServantEntity::getLifeTicks))
                .orElse(null);
        if (oldest == null) return null;
        Vec3 pos = oldest.position();
        SERVANTS.remove(oldest.getUUID());
        oldest.discard();
        return pos;
    }

    public static void healAllAlliedUndead(ServerLevel level, UUID ownerId, Vec3 origin, double radius, float amount) {
        for (UndeadServantEntity us : new ArrayList<>(SERVANTS.values())) {
            if (us.isAlive() && us.level() == level && ownerId.equals(us.getOwnerId()) && us.position().distanceTo(origin) <= radius) {
                us.heal(amount);
            }
        }
        ShadowReaperEntity sr = REAPERS.get(ownerId);
        if (sr != null && sr.isAlive() && sr.level() == level && sr.position().distanceTo(origin) <= radius) {
            sr.heal(amount * 1.5f);
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry d = DECAYED.get(entity.getUUID());
        CurseEntry c = CURSED.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new DeathStatusSyncPayload(entity.getId(),
                        d != null ? d.ticksLeft : 0,
                        c != null ? c.ticksLeft : 0,
                        0, 0, 0));
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof UndeadServantEntity || event.getEntity() instanceof ShadowReaperEntity) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            // Проклятые Печатью Смерти враги бьют на 30% слабее
            if (CURSED.containsKey(attacker.getUUID())) {
                event.setAmount(event.getAmount() * 0.70f);
            }
        }

        // Проклятые Печатью Смерти враги получают +35% урона от ВСЕХ источников!
        if (CURSED.containsKey(victim.getUUID())) {
            event.setAmount(event.getAmount() * 1.35f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        UUID id = e.getUUID();

        TimedEntry d = DECAYED.remove(id);
        CurseEntry c = CURSED.remove(id);
        SERVANTS.remove(id);

        if (e instanceof ShadowReaperEntity sr && sr.getOwnerId() != null) {
            REAPERS.remove(sr.getOwnerId(), sr);
            return;
        }
        if (e instanceof UndeadServantEntity) return;

        if (e.level() instanceof ServerLevel sl) {
            if (c != null && !(e instanceof ServerPlayer)) {
                // Враг умер под Печатью Смерти -> отложенный взрыв костями + подъём Костяного Воина!
                PENDING_RISES.add(new PendingRise(sl, c.casterId, UndeadServantEntity.VARIANT_KNIGHT, e.position(), 520, true));
            } else if (!(e instanceof ServerPlayer) && !(e instanceof Creeper) && e.getMaxHealth() <= 160.0f) {
                if (!sl.getEntitiesOfClass(ServerPlayer.class, new AABB(e.position(), e.position()).inflate(34.0)).isEmpty()) {
                    CORPSES.add(new CorpseEntry(sl, e.position(), 900));
                    if (CORPSES.size() > 36) CORPSES.remove(0);
                    PacketDistributor.sendToPlayersNear(sl, null, e.getX(), e.getY() + 0.1, e.getZ(), 72.0,
                            new VfxPayload(VfxPayload.TYPE_CORPSE_SOUL_WISP, e.getX(), e.getY() + 0.1, e.getZ(), 0, 260, 0, 1.0f));
                }
            }
            if (d != null || c != null) sync(sl, e);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (UndeadServantEntity us : new ArrayList<>(SERVANTS.values())) {
            if (us.isAlive()) us.discard();
        }
        for (ShadowReaperEntity sr : new ArrayList<>(REAPERS.values())) {
            if (sr.isAlive()) sr.discard();
        }
        SERVANTS.clear();
        REAPERS.clear();
        DECAYED.clear();
        CURSED.clear();
        CORPSES.clear();
        PENDING_RISES.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 0. Безопасно выполняем отложенные воскрешения и взрывы Печати Смерти!
        if (!PENDING_RISES.isEmpty()) {
            List<PendingRise> batch = new ArrayList<>(PENDING_RISES);
            PENDING_RISES.clear();
            for (PendingRise pr : batch) {
                if (pr.explodeCorpse) {
                    Vec3 p = pr.pos.add(0, 0.7, 0);
                    pr.level.playSound(null, p.x, p.y, p.z, SoundEvents.SKELETON_DEATH, SoundSource.PLAYERS, 1.15f, 0.75f);
                    PacketDistributor.sendToPlayersNear(pr.level, null, p.x, p.y, p.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, p.x, p.y, p.z, 0, 1, 0, 1.45f));
                    ServerPlayer owner = pr.level.getServer().getPlayerList().getPlayer(pr.ownerId);
                    float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;
                    for (LivingEntity nb : pr.level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(4.0, 3.0, 4.0),
                            ent -> ent.isAlive() && !isFriendlyTarget(ent, pr.ownerId) && ent.position().distanceTo(pr.pos) <= 4.1)) {
                        nb.hurt(pr.level.damageSources().magic(), 9.0f * mult);
                    }
                }
                spawnServant(pr.level, pr.ownerId, pr.variant, pr.pos, pr.level.random.nextFloat() * 360.0f, pr.durationTicks);
            }
        }

        // 1. Разложение
        if (!DECAYED.isEmpty()) {
            for (TimedEntry d : new ArrayList<>(DECAYED.values())) {
                UUID did = d.entity.getUUID();
                if (!DECAYED.containsKey(did)) continue;
                if (!d.entity.isAlive() || d.entity.isRemoved()) { DECAYED.remove(did); continue; }
                d.ticksLeft--;
                if (d.ticksLeft <= 0) { DECAYED.remove(did); sync(d.level, d.entity); }
                else if (d.ticksLeft % 20 == 0) sync(d.level, d.entity);
            }
        }

        // 2. Печать Смерти
        if (!CURSED.isEmpty()) {
            for (CurseEntry c : new ArrayList<>(CURSED.values())) {
                UUID cid = c.entity.getUUID();
                if (!CURSED.containsKey(cid)) continue;
                if (!c.entity.isAlive() || c.entity.isRemoved()) { CURSED.remove(cid); continue; }
                c.ticksLeft--;
                if (c.ticksLeft <= 0) { CURSED.remove(cid); sync(c.level, c.entity); }
                else if (c.ticksLeft % 20 == 0) sync(c.level, c.entity);
            }
        }

        // 3. Павшие трупы
        if (!CORPSES.isEmpty()) {
            Iterator<CorpseEntry> cit = CORPSES.iterator();
            while (cit.hasNext()) {
                CorpseEntry c = cit.next();
                c.ticksLeft--;
                if (c.ticksLeft <= 0) cit.remove();
            }
        }
    }
}
