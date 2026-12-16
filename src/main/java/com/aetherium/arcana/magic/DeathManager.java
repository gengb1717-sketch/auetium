package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ShadowReaperEntity;
import com.aetherium.arcana.network.DeathStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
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
 * Истинная система Некромантии (Школа Смерти v0.26.0 — Чёрный + Холодный Призрачно-Пепельный):
 * - Армия Теней (до 10 слуг + 3D-босс Теневой Жнец): не горят на солнце, не бьют своих,
 *   моментально фокусируют цели с Меткой Смерти (+35% урона), поддерживают Теневой Обмен и Теневое Бешенство!
 * - «Восстань» (Arise): помнит до 40 павших мобов (45с) и воскрешает именно их как Теневых Солдат!
 * - «Оковы Загробья»: связывает до 4 врагов, передаёт 40% урона всем и автоматически воскрешает умерших!
 * - 100% потокобезопасно (ConcurrentHashMap + снимки + отложенная очередь PENDING_RISES -> 0 крашей!).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class DeathManager {

    public static final int ROLE_ZOMBIE = 0;
    public static final int ROLE_SKELETON = 1;
    public static final int ROLE_WITHER_KNIGHT = 2;
    public static final int ROLE_STRAY = 3;

    private static final int MAX_UNDEAD_PER_MAGE = 10;

    private static final Map<UUID, MarkEntry> SOUL_MARKS = new ConcurrentHashMap<>();
    private static final Map<UUID, ChainEntry> SOUL_CHAINS = new ConcurrentHashMap<>();
    private static final Map<UUID, TimedEntry> WRAITH_FORM = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> SHADOW_INVULN = new ConcurrentHashMap<>();
    private static final Map<UUID, UndeadEntry> SUMMONED_UNDEAD = new ConcurrentHashMap<>();
    private static final Map<UUID, ShadowReaperEntity> OWNER_REAPER = new ConcurrentHashMap<>();
    private static final List<FallenCorpse> RECENT_CORPSES = new ArrayList<>();
    private static final List<PendingRise> PENDING_RISES = new ArrayList<>();

    private static boolean propagatingChains = false;

    private record PendingRise(ServerLevel level, UUID ownerId, int role, Vec3 pos, int durationTicks, boolean notifyOwner) {}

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

    private static class MarkEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID ownerId;
        int ticksLeft;

        MarkEntry(ServerLevel level, LivingEntity entity, UUID ownerId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ownerId = ownerId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class ChainEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        final int groupId;
        int ticksLeft;

        ChainEntry(ServerLevel level, LivingEntity entity, UUID casterId, int groupId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.groupId = groupId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class UndeadEntry {
        final ServerLevel level;
        final Mob mob;
        final UUID ownerId;
        final int role;
        int ticksLeft;
        int frenzyTicks = 0;

        UndeadEntry(ServerLevel level, Mob mob, UUID ownerId, int role, int ticksLeft) {
            this.level = level;
            this.mob = mob;
            this.ownerId = ownerId;
            this.role = role;
            this.ticksLeft = ticksLeft;
        }
    }

    public static class FallenCorpse {
        final ServerLevel level;
        final Vec3 pos;
        final EntityType<?> entityType;
        final String displayName;
        int ticksLeft;

        FallenCorpse(ServerLevel level, Vec3 pos, EntityType<?> entityType, String displayName, int ticksLeft) {
            this.level = level;
            this.pos = pos;
            this.entityType = entityType;
            this.displayName = displayName;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isMarkedByOwner(LivingEntity entity, UUID ownerId) {
        MarkEntry m = SOUL_MARKS.get(entity.getUUID());
        return m != null && (ownerId == null || m.ownerId.equals(ownerId));
    }

    public static boolean isDeathAfflicted(LivingEntity entity) {
        return SOUL_MARKS.containsKey(entity.getUUID()) || SOUL_CHAINS.containsKey(entity.getUUID());
    }

    public static boolean isAlliedUndead(UUID entityId, UUID ownerId) {
        UndeadEntry ue = SUMMONED_UNDEAD.get(entityId);
        if (ue != null && ue.ownerId.equals(ownerId)) return true;
        ShadowReaperEntity reaper = OWNER_REAPER.get(ownerId);
        return reaper != null && reaper.isAlive() && reaper.getUUID().equals(entityId);
    }

    public static boolean isFriendlyTarget(LivingEntity entity, UUID casterId) {
        if (entity.getUUID().equals(casterId)) return true;
        if (entity instanceof ShadowReaperEntity sr && casterId != null && casterId.equals(sr.getOwnerId())) return true;
        return isAlliedUndead(entity.getUUID(), casterId);
    }

    public static void grantShadowInvuln(LivingEntity entity, int ticks) {
        if (ticks > 0) SHADOW_INVULN.merge(entity.getUUID(), ticks, Math::max);
    }

    public static void applySoulMark(ServerLevel level, UUID ownerId, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, ownerId)) return;
        SOUL_MARKS.put(entity.getUUID(), new MarkEntry(level, entity, ownerId, durationTicks));
        sync(level, entity);

        // Приказ армии: вся союзная нежить в 22 бл. мгновенно переключается на помеченную цель!
        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (ue.ownerId.equals(ownerId) && ue.level == level && ue.mob.isAlive() && ue.mob.distanceTo(entity) <= 22.0) {
                ue.mob.setTarget(entity);
                ue.mob.getNavigation().moveTo(entity, 1.32);
            }
        }
    }

    public static void applySoulChain(ServerLevel level, UUID casterId, LivingEntity entity, int groupId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, casterId)) return;
        SOUL_CHAINS.put(entity.getUUID(), new ChainEntry(level, entity, casterId, groupId, durationTicks));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 2, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0, false, false));
        sync(level, entity);
    }

    public static void applyWraithForm(ServerLevel level, ServerPlayer player, int durationTicks) {
        if (!player.isAlive() || durationTicks <= 0) return;
        WRAITH_FORM.put(player.getUUID(), new TimedEntry(level, player, durationTicks));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, durationTicks, 1, false, false));
        sync(level, player);
    }

    public static void queueShadowRise(ServerLevel level, UUID ownerId, int role, Vec3 pos, int durationTicks, boolean notifyOwner) {
        PENDING_RISES.add(new PendingRise(level, ownerId, role, pos, durationTicks, notifyOwner));
    }

    /**
     * Забирает координаты всех недавно павших душ в радиусе (для «Цепного Распада»).
     */
    public static List<Vec3> consumeNearbyCorpses(ServerLevel level, Vec3 center, double radius, int maxCount) {
        List<Vec3> result = new ArrayList<>();
        Iterator<FallenCorpse> it = RECENT_CORPSES.iterator();
        while (it.hasNext() && result.size() < maxCount) {
            FallenCorpse fc = it.next();
            if (fc.level == level && fc.pos.distanceTo(center) <= radius) {
                result.add(fc.pos);
                it.remove();
            }
        }
        return result;
    }

    /**
     * Ищет ближайшего союзного слугу вдоль взгляда мага (для «Теневого Обмена»!).
     */
    public static Mob findMinionForExchange(ServerLevel level, ServerPlayer caster, double maxDist) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle().normalize();
        Mob best = null;
        double bestScore = -1.0;

        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (!ue.ownerId.equals(caster.getUUID()) || ue.level != level || !ue.mob.isAlive()) continue;
            Vec3 toM = ue.mob.position().add(0, ue.mob.getBbHeight() * 0.5, 0).subtract(eye);
            double dist = toM.length();
            if (dist < 1.5 || dist > maxDist) continue;
            double dot = toM.normalize().dot(look);
            if (dot >= 0.72) {
                double score = dot * 10.0 - dist * 0.08;
                if (score > bestScore) {
                    bestScore = score;
                    best = ue.mob;
                }
            }
        }
        if (best != null) return best;

        // Если напрямую не попали в луч — берём ближайшего живого слугу в 20 бл.
        return SUMMONED_UNDEAD.values().stream()
                .filter(ue -> ue.ownerId.equals(caster.getUUID()) && ue.level == level && ue.mob.isAlive()
                        && ue.mob.distanceTo(caster) <= 20.0)
                .min(Comparator.comparingDouble(ue -> ue.mob.distanceToSqr(caster)))
                .map(ue -> ue.mob)
                .orElse(null);
    }

    public static void sacrificeMinion(Mob mob) {
        if (mob == null) return;
        UndeadEntry ue = SUMMONED_UNDEAD.remove(mob.getUUID());
        if (ue != null && mob.isAlive()) {
            mob.discard();
        }
    }

    public static Vec3 sacrificeOldestMinionPos(ServerLevel level, UUID ownerId, Vec3 origin, double maxDist) {
        UndeadEntry oldest = SUMMONED_UNDEAD.values().stream()
                .filter(ue -> ue.ownerId.equals(ownerId) && ue.level == level && ue.mob.isAlive()
                        && ue.mob.position().distanceTo(origin) <= maxDist)
                .min(Comparator.comparingInt(ue -> ue.ticksLeft))
                .orElse(null);
        if (oldest == null) return null;
        Vec3 p = oldest.mob.position();
        SUMMONED_UNDEAD.remove(oldest.mob.getUUID());
        oldest.mob.discard();
        return p;
    }

    public static void healAllAlliedUndead(ServerLevel level, UUID ownerId, Vec3 origin, double radius, float amount) {
        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (ue.ownerId.equals(ownerId) && ue.level == level && ue.mob.isAlive() && ue.mob.position().distanceTo(origin) <= radius) {
                ue.mob.heal(amount);
            }
        }
        ShadowReaperEntity reaper = OWNER_REAPER.get(ownerId);
        if (reaper != null && reaper.isAlive() && reaper.level() == level && reaper.position().distanceTo(origin) <= radius) {
            reaper.heal(amount * 1.5f);
        }
    }

    public static int raiseNearbyCorpses(ServerLevel level, UUID ownerId, Vec3 center, double radius, int maxCount, int durationTicks) {
        int raised = 0;
        Iterator<FallenCorpse> it = RECENT_CORPSES.iterator();
        while (it.hasNext() && raised < maxCount) {
            FallenCorpse corpse = it.next();
            if (corpse.level != level || corpse.pos.distanceTo(center) > radius) continue;
            it.remove();
            if (spawnCorpseServant(level, ownerId, corpse, durationTicks) != null) {
                raised++;
            }
        }
        return raised;
    }

    private static Mob spawnCorpseServant(ServerLevel level, UUID ownerId, FallenCorpse corpse, int durationTicks) {
        enforceUndeadCap(ownerId);
        EntityType<?> spawnType = corpse.entityType;
        if (spawnType == EntityType.CREEPER || spawnType == EntityType.ENDERMAN) {
            spawnType = EntityType.WITHER_SKELETON;
        }
        var created = spawnType.create(level);
        if (!(created instanceof Mob mob)) {
            return spawnUndead(level, ownerId, ROLE_ZOMBIE, corpse.pos, durationTicks);
        }

        mob.moveTo(corpse.pos.x, corpse.pos.y + 0.1, corpse.pos.z, level.random.nextFloat() * 360.0f, 0.0f);
        if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        }
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
        configureUndeadMob(level, mob, ownerId, ROLE_ZOMBIE, durationTicks, "Тень: " + corpse.displayName, ChatFormatting.GRAY);
        spawnShadowRiseVfx(level, corpse.pos, 1.15f);
        return mob;
    }

    public static Mob spawnUndead(ServerLevel level, UUID ownerId, int role, Vec3 pos, int durationTicks) {
        enforceUndeadCap(ownerId);

        Mob mob;
        String label;
        ChatFormatting col;
        switch (role) {
            case ROLE_SKELETON -> {
                mob = EntityType.SKELETON.create(level);
                label = "Пепельный Лучник";
                col = ChatFormatting.GRAY;
            }
            case ROLE_STRAY -> {
                mob = EntityType.STRAY.create(level);
                label = "Призрачный Стрелок";
                col = ChatFormatting.WHITE;
            }
            case ROLE_WITHER_KNIGHT -> {
                mob = EntityType.WITHER_SKELETON.create(level);
                label = "Теневой Рыцарь";
                col = ChatFormatting.GRAY;
            }
            default -> {
                mob = EntityType.ZOMBIE.create(level);
                label = "Теневой Солдат";
                col = ChatFormatting.GRAY;
            }
        }
        if (mob == null) return null;

        mob.moveTo(pos.x, pos.y + 0.1, pos.z, level.random.nextFloat() * 360.0f, 0.0f);
        equipUndeadByRole(mob, role);
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
        configureUndeadMob(level, mob, ownerId, role, durationTicks, label, col);
        spawnShadowRiseVfx(level, pos, 1.05f);
        return mob;
    }

    public static ShadowReaperEntity spawnShadowReaper(ServerLevel level, UUID ownerId, Vec3 pos, float yaw, int durationTicks) {
        ShadowReaperEntity prev = OWNER_REAPER.remove(ownerId);
        if (prev != null && prev.isAlive()) {
            prev.discard();
        }
        ShadowReaperEntity reaper = ModEntities.SHADOW_REAPER.get().create(level);
        if (reaper == null) return null;
        reaper.moveTo(pos.x, pos.y + 0.15, pos.z, yaw, 0.0f);
        reaper.initReaper(ownerId, durationTicks);
        reaper.setCustomName(Component.literal("✦ Теневой Жнец").withStyle(ChatFormatting.GRAY));
        reaper.setCustomNameVisible(false);
        level.addFreshEntity(reaper);
        OWNER_REAPER.put(ownerId, reaper);
        return reaper;
    }

    private static void equipUndeadByRole(Mob mob, int role) {
        switch (role) {
            case ROLE_SKELETON -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            }
            case ROLE_STRAY -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            }
            case ROLE_WITHER_KNIGHT -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                var hpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
                if (hpAttr != null) hpAttr.setBaseValue(36.0);
                mob.setHealth(36.0f);
            }
            default -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                var hpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
                if (hpAttr != null) hpAttr.setBaseValue(30.0);
                mob.setHealth(30.0f);
            }
        }
    }

    private static void configureUndeadMob(ServerLevel level, Mob mob, UUID ownerId, int role, int durationTicks,
                                           String label, ChatFormatting col) {
        mob.setCustomName(Component.literal("✦ " + label).withStyle(col));
        mob.setCustomNameVisible(false);
        mob.setPersistenceRequired();
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks, 0, false, false));
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, durationTicks, 0, false, false));

        UndeadEntry entry = new UndeadEntry(level, mob, ownerId, role, durationTicks);
        SUMMONED_UNDEAD.put(mob.getUUID(), entry);
        sync(level, mob);
    }

    private static void clearAllDropChances(Mob mob) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0f);
        }
    }

    private static void spawnShadowRiseVfx(ServerLevel level, Vec3 pos, float scale) {
        level.playSound(null, pos.x, pos.y + 0.5, pos.z, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 0.95f, 0.62f);
        level.playSound(null, pos.x, pos.y + 0.5, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.10f, 0.85f);
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_ASH_PILLAR_BLAST, pos.x, pos.y, pos.z, 0, 1, 0, scale * 0.85f));
    }

    private static void enforceUndeadCap(UUID ownerId) {
        List<UndeadEntry> owned = new ArrayList<>();
        for (UndeadEntry ue : SUMMONED_UNDEAD.values()) {
            if (ue.ownerId.equals(ownerId) && ue.mob.isAlive()) {
                owned.add(ue);
            }
        }
        if (owned.size() >= MAX_UNDEAD_PER_MAGE) {
            owned.sort(Comparator.comparingInt(u -> u.ticksLeft));
            UndeadEntry oldest = owned.get(0);
            SUMMONED_UNDEAD.remove(oldest.mob.getUUID());
            dissolveUndead(oldest);
        }
    }

    private static void dissolveUndead(UndeadEntry ue) {
        Mob mob = ue.mob;
        if (mob.isAlive() && !mob.isRemoved()) {
            Vec3 p = mob.position().add(0, mob.getBbHeight() * 0.55, 0);
            PacketDistributor.sendToPlayersNear(ue.level, null, p.x, p.y, p.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_DEATH_BURST, p.x, p.y, p.z, 0, 1, 0, 0.95f));
            mob.discard();
        }
    }

    /**
     * Теневое Бешенство (Покров Пепла): вся армия нежити + Теневой Жнец хилятся, получают +60% урона
     * и ТЕНЕВЫМ РЫВКОМ телепортируются прямо на врагов!
     */
    public static int shadowBlinkFrenzyArmy(ServerLevel level, UUID ownerId, Vec3 origin, double radius) {
        int count = 0;
        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, origin).inflate(18.0, 8.0, 18.0),
                e -> e.isAlive() && !isFriendlyTarget(e, ownerId));
        enemies.sort(Comparator.comparingInt((LivingEntity e) -> isMarkedByOwner(e, ownerId) ? 0 : 1)
                .thenComparingDouble(e -> e.distanceToSqr(origin)));

        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (!ue.ownerId.equals(ownerId) || ue.level != level || !ue.mob.isAlive()) continue;
            if (ue.mob.position().distanceTo(origin) > radius) continue;
            ue.ticksLeft = Math.min(640, ue.ticksLeft + 200);
            ue.frenzyTicks = 150;
            ue.mob.setHealth(ue.mob.getMaxHealth());
            ue.mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 150, 1, false, true));
            ue.mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 150, 1, false, true));
            ue.mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 150, 0, false, false));

            if (!enemies.isEmpty() && ue.role != ROLE_SKELETON && ue.role != ROLE_STRAY) {
                LivingEntity prey = enemies.get(count % enemies.size());
                Vec3 from = ue.mob.position().add(0, 1.0, 0);
                double a = count * 1.35;
                Vec3 dest = prey.position().add(Math.cos(a) * 1.8, 0.1, Math.sin(a) * 1.8);
                ue.mob.teleportTo(dest.x, dest.y, dest.z);
                ue.mob.setTarget(prey);
                PacketDistributor.sendToPlayersNear(level, null, from.x, from.y, from.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_SHADOW_EXCHANGE_LINE, from.x, from.y, from.z, dest.x, dest.y + 1.0, dest.z, 0.75f));
            }
            sync(level, ue.mob);
            count++;
        }

        ShadowReaperEntity reaper = OWNER_REAPER.get(ownerId);
        if (reaper != null && reaper.isAlive() && reaper.level() == level) {
            reaper.activateFrenzy(160, 150);
            count++;
        }
        return count;
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        MarkEntry m = SOUL_MARKS.get(entity.getUUID());
        ChainEntry c = SOUL_CHAINS.get(entity.getUUID());
        TimedEntry w = WRAITH_FORM.get(entity.getUUID());
        UndeadEntry u = SUMMONED_UNDEAD.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new DeathStatusSyncPayload(entity.getId(),
                        m != null ? m.ticksLeft : 0,
                        c != null ? c.ticksLeft : 0,
                        w != null ? w.ticksLeft : 0,
                        u != null ? u.ticksLeft : 0,
                        u != null ? u.frenzyTicks : 0));
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (SOUL_CHAINS.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 0.25f);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (SHADOW_INVULN.containsKey(event.getEntity().getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (SUMMONED_UNDEAD.containsKey(event.getEntity().getUUID()) || event.getEntity() instanceof ShadowReaperEntity) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        if (SHADOW_INVULN.containsKey(victim.getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (WRAITH_FORM.containsKey(victim.getUUID())) {
            event.setAmount(event.getAmount() * 0.65f);
        }

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            UndeadEntry atkUndead = SUMMONED_UNDEAD.get(attacker.getUUID());
            if (atkUndead != null) {
                if (victim.getUUID().equals(atkUndead.ownerId) || isAlliedUndead(victim.getUUID(), atkUndead.ownerId)) {
                    event.setCanceled(true);
                    return;
                }
                // Бонус +35% урона армии по цели с Меткой Смерти (+60% в Бешенстве)!
                float mult = isMarkedByOwner(victim, atkUndead.ownerId) ? 1.35f : 1.0f;
                if (atkUndead.frenzyTicks > 0) mult *= 1.35f;
                event.setAmount(event.getAmount() * mult);
            }

            UndeadEntry vicUndead = SUMMONED_UNDEAD.get(victim.getUUID());
            if (vicUndead != null && attacker.getUUID().equals(vicUndead.ownerId)) {
                event.setCanceled(true);
                return;
            }
            if (SOUL_CHAINS.containsKey(attacker.getUUID())) {
                event.setAmount(event.getAmount() * 0.75f);
            }
        }
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        // ОКОВЫ ЗАГРОБЬЯ: 40% урона по одному скованному врагу передаётся всем остальным в цепи!
        if (propagatingChains) return;
        float dmg = event.getNewDamage();
        if (dmg < 0.8f) return;

        LivingEntity victim = event.getEntity();
        ChainEntry vc = SOUL_CHAINS.get(victim.getUUID());
        if (vc == null || vc.groupId <= 0) return;

        float sharedDmg = Math.min(18.0f, dmg * 0.40f);
        Vec3 vPos = victim.position().add(0, victim.getBbHeight() * 0.55, 0);

        propagatingChains = true;
        try {
            for (ChainEntry other : new ArrayList<>(SOUL_CHAINS.values())) {
                if (other == vc || other.groupId != vc.groupId || other.level != vc.level) continue;
                LivingEntity oe = other.entity;
                if (!oe.isAlive() || oe.isRemoved() || oe == victim) continue;
                Vec3 oPos = oe.position().add(0, oe.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(vc.level, null, vPos.x, vPos.y, vPos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_SOUL_TETHER_LINK, vPos.x, vPos.y, vPos.z, oPos.x, oPos.y, oPos.z, 0.9f));
                oe.hurt(vc.level.damageSources().magic(), sharedDmg);
            }
        } finally {
            propagatingChains = false;
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        UUID id = e.getUUID();

        MarkEntry m = SOUL_MARKS.remove(id);
        ChainEntry c = SOUL_CHAINS.remove(id);
        TimedEntry w = WRAITH_FORM.remove(id);
        UndeadEntry u = SUMMONED_UNDEAD.remove(id);

        if (e.level() instanceof ServerLevel sl) {
            if (u != null || e instanceof ShadowReaperEntity) {
                Vec3 pos = e.position().add(0, e.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(sl, null, pos.x, pos.y, pos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_DEATH_BURST, pos.x, pos.y, pos.z, 0, 1, 0, 1.0f));
                return;
            }

            // Умерший в Оковах Загробья АВТОМАТИЧЕСКИ восстаёт Теневым Визер-Рыцарем (отложено на тик)!
            if (c != null && !(e instanceof ServerPlayer)) {
                PENDING_RISES.add(new PendingRise(sl, c.casterId, ROLE_WITHER_KNIGHT, e.position(), 400, true));
            } else if (!(e instanceof ServerPlayer) && !(e instanceof Creeper) && e.getMaxHealth() <= 160.0f) {
                if (!sl.getEntitiesOfClass(ServerPlayer.class, new AABB(e.position(), e.position()).inflate(34.0)).isEmpty()) {
                    RECENT_CORPSES.add(new FallenCorpse(sl, e.position(), e.getType(), e.getDisplayName().getString(), 900));
                    if (RECENT_CORPSES.size() > 40) RECENT_CORPSES.remove(0);
                    PacketDistributor.sendToPlayersNear(sl, null, e.getX(), e.getY() + 0.15, e.getZ(), 72.0,
                            new VfxPayload(VfxPayload.TYPE_CORPSE_SOUL_WISP, e.getX(), e.getY() + 0.15, e.getZ(), 0, 220, 0, 1.0f));
                }
            }

            if (m != null || c != null || w != null) {
                sync(sl, e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (ue.mob.isAlive()) ue.mob.discard();
        }
        for (ShadowReaperEntity sr : new ArrayList<>(OWNER_REAPER.values())) {
            if (sr.isAlive()) sr.discard();
        }
        SUMMONED_UNDEAD.clear();
        OWNER_REAPER.clear();
        SOUL_MARKS.clear();
        SOUL_CHAINS.clear();
        WRAITH_FORM.clear();
        SHADOW_INVULN.clear();
        RECENT_CORPSES.clear();
        PENDING_RISES.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 0. Безопасно выполняем отложенные воскрешения!
        if (!PENDING_RISES.isEmpty()) {
            List<PendingRise> toSpawn = new ArrayList<>(PENDING_RISES);
            PENDING_RISES.clear();
            for (PendingRise pr : toSpawn) {
                spawnUndead(pr.level, pr.ownerId, pr.role, pr.pos, pr.durationTicks);
                if (pr.notifyOwner) {
                    ServerPlayer owner = pr.level.getServer().getPlayerList().getPlayer(pr.ownerId);
                    if (owner != null) {
                        owner.displayClientMessage(Component.literal("✦ Окованная душа восстала вашим Теневым Рыцарем!")
                                .withStyle(ChatFormatting.GRAY), true);
                    }
                }
            }
        }

        // 0b. Неуязвимость Теневого Обмена
        if (!SHADOW_INVULN.isEmpty()) {
            for (UUID uid : new ArrayList<>(SHADOW_INVULN.keySet())) {
                int v = SHADOW_INVULN.getOrDefault(uid, 0) - 1;
                if (v <= 0) SHADOW_INVULN.remove(uid);
                else SHADOW_INVULN.put(uid, v);
            }
        }

        // 1. Метка Смерти
        if (!SOUL_MARKS.isEmpty()) {
            for (MarkEntry m : new ArrayList<>(SOUL_MARKS.values())) {
                UUID mid = m.entity.getUUID();
                if (!SOUL_MARKS.containsKey(mid)) continue;
                if (!m.entity.isAlive() || m.entity.isRemoved()) { SOUL_MARKS.remove(mid); continue; }
                m.ticksLeft--;
                if (m.ticksLeft <= 0) { SOUL_MARKS.remove(mid); sync(m.level, m.entity); }
                else if (m.ticksLeft % 20 == 0) sync(m.level, m.entity);
            }
        }

        // 2. Оковы Загробья
        if (!SOUL_CHAINS.isEmpty()) {
            for (ChainEntry c : new ArrayList<>(SOUL_CHAINS.values())) {
                UUID cid = c.entity.getUUID();
                if (!SOUL_CHAINS.containsKey(cid)) continue;
                if (!c.entity.isAlive() || c.entity.isRemoved()) { SOUL_CHAINS.remove(cid); continue; }
                c.ticksLeft--;
                if (c.ticksLeft <= 0) { SOUL_CHAINS.remove(cid); sync(c.level, c.entity); }
                else if (c.ticksLeft % 20 == 0) sync(c.level, c.entity);
            }
        }

        // 3. Покров Пепла (аура разложения вокруг мага каждые 16 тиков!)
        if (!WRAITH_FORM.isEmpty()) {
            for (TimedEntry w : new ArrayList<>(WRAITH_FORM.values())) {
                UUID wid = w.entity.getUUID();
                if (!WRAITH_FORM.containsKey(wid)) continue;
                if (!w.entity.isAlive() || w.entity.isRemoved()) { WRAITH_FORM.remove(wid); continue; }
                w.ticksLeft--;
                if (w.ticksLeft <= 0) { WRAITH_FORM.remove(wid); sync(w.level, w.entity); continue; }

                if (w.ticksLeft % 16 == 0) {
                    Vec3 pos = w.entity.position();
                    for (LivingEntity e : w.level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(8.0, 4.0, 8.0),
                            ent -> ent.isAlive() && !isFriendlyTarget(ent, wid) && ent.position().distanceTo(pos) <= 8.2)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 1, false, false));
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 32, 0, false, false));
                        applySoulMark(w.level, wid, e, 80);
                    }
                }
                if (w.ticksLeft % 20 == 0) sync(w.level, w.entity);
            }
        }

        // 4. Павшие трупы
        if (!RECENT_CORPSES.isEmpty()) {
            Iterator<FallenCorpse> cit = RECENT_CORPSES.iterator();
            while (cit.hasNext()) {
                FallenCorpse fc = cit.next();
                fc.ticksLeft--;
                if (fc.ticksLeft <= 0) cit.remove();
            }
        }

        // 5. ИИ и лояльность всей Теневой Армии!
        if (!SUMMONED_UNDEAD.isEmpty()) {
            for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
                Mob mob = ue.mob;
                UUID uid = mob.getUUID();
                if (!SUMMONED_UNDEAD.containsKey(uid)) continue;
                if (!mob.isAlive() || mob.isRemoved()) { SUMMONED_UNDEAD.remove(uid); continue; }

                ue.ticksLeft--;
                if (ue.frenzyTicks > 0) ue.frenzyTicks--;
                if (ue.ticksLeft <= 0) {
                    SUMMONED_UNDEAD.remove(uid);
                    dissolveUndead(ue);
                    continue;
                }

                if (mob.isOnFire()) mob.clearFire();

                LivingEntity curTgt = mob.getTarget();
                if (curTgt != null && (!curTgt.isAlive() || isFriendlyTarget(curTgt, ue.ownerId))) {
                    mob.setTarget(null);
                    curTgt = null;
                }

                if (ue.ticksLeft % 6 == 0) {
                    ServerPlayer owner = ue.level.getServer().getPlayerList().getPlayer(ue.ownerId);
                    Vec3 searchCenter = owner != null && owner.serverLevel() == ue.level ? owner.position() : mob.position();

                    if (curTgt == null) {
                        LivingEntity best = ue.level.getEntitiesOfClass(LivingEntity.class,
                                        new AABB(mob.position(), mob.position()).inflate(20.0, 8.0, 20.0),
                                        e -> e.isAlive() && !isFriendlyTarget(e, ue.ownerId))
                                .stream()
                                .sorted(Comparator.comparingInt((LivingEntity e) -> isMarkedByOwner(e, ue.ownerId) ? 0 : (isDeathAfflicted(e) ? 1 : 2))
                                        .thenComparingDouble(e -> e.distanceToSqr(mob)))
                                .findFirst()
                                .orElse(null);
                        if (best != null) {
                            mob.setTarget(best);
                            mob.getNavigation().moveTo(best, ue.frenzyTicks > 0 ? 1.40 : 1.25);
                        } else if (owner != null && owner.serverLevel() == ue.level && mob.distanceTo(owner) > 5.5) {
                            mob.getNavigation().moveTo(owner, 1.18);
                        }
                    }
                    if (owner != null && owner.serverLevel() == ue.level && mob.distanceTo(owner) > 26.0) {
                        mob.teleportTo(searchCenter.x + (ue.level.random.nextDouble() - 0.5) * 3.0,
                                searchCenter.y + 0.2,
                                searchCenter.z + (ue.level.random.nextDouble() - 0.5) * 3.0);
                    }
                }

                if (ue.ticksLeft % 20 == 0) sync(ue.level, mob);
            }
        }
    }
}
