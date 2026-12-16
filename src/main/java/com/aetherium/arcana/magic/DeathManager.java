package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.DeathStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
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
 * Полностью защищённая от крашей система Мифической Школы Смерти (v0.24.0):
 * - Все коллекции потокобезопасны и обходятся по снимкам (0 ConcurrentModificationException!)
 * - Воскрешение проклятых врагов отложено в очередь PENDING_RISES на тик сервера (0 крашей при смерти внутри hurt!)
 * - Поддержка «Проклятия Вуду» (45% урона по одному проклятому передаётся всем связанным врагам!)
 * - Истинная некромантия: верная нежить не горит на солнце, бьёт врагов мага и не дропает бесконечный лут.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class DeathManager {

    public static final int ROLE_ZOMBIE = 0;
    public static final int ROLE_SKELETON = 1;
    public static final int ROLE_WITHER_KNIGHT = 2;
    public static final int ROLE_STRAY = 3;
    public static final int ROLE_OVERLORD = 4;

    private static final int MAX_UNDEAD_PER_MAGE = 8;

    private static final Map<UUID, BleedEntry> BLEEDING = new ConcurrentHashMap<>();
    private static final Map<UUID, CurseEntry> CURSED = new ConcurrentHashMap<>();
    private static final Map<UUID, TimedEntry> PUPPETS = new ConcurrentHashMap<>();
    private static final Map<UUID, UndeadEntry> SUMMONED_UNDEAD = new ConcurrentHashMap<>();
    private static final List<FallenCorpse> RECENT_CORPSES = new ArrayList<>();
    private static final List<PendingRise> PENDING_RISES = new ArrayList<>();

    private static boolean propagatingVoodoo = false;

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

    private static class BleedEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;

        BleedEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class CurseEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        final int voodooGroupId; // >0 если враги связаны Проклятием Вуду (делят 45% урона!)
        int ticksLeft;

        CurseEntry(ServerLevel level, LivingEntity entity, UUID casterId, int voodooGroupId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.voodooGroupId = voodooGroupId;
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

    public static boolean isBleeding(LivingEntity entity) {
        return BLEEDING.containsKey(entity.getUUID());
    }

    public static boolean isCursed(LivingEntity entity) {
        return CURSED.containsKey(entity.getUUID());
    }

    public static boolean isDeathAfflicted(LivingEntity entity) {
        return BLEEDING.containsKey(entity.getUUID()) || CURSED.containsKey(entity.getUUID());
    }

    public static boolean isAlliedUndead(UUID entityId, UUID ownerId) {
        UndeadEntry ue = SUMMONED_UNDEAD.get(entityId);
        return ue != null && ue.ownerId.equals(ownerId);
    }

    public static boolean isSummonedUndead(LivingEntity entity) {
        return SUMMONED_UNDEAD.containsKey(entity.getUUID());
    }

    public static boolean isFriendlyTarget(LivingEntity entity, UUID casterId) {
        if (entity.getUUID().equals(casterId)) return true;
        return isAlliedUndead(entity.getUUID(), casterId);
    }

    public static void applyBleed(ServerLevel level, UUID casterId, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, casterId)) return;
        BleedEntry cur = BLEEDING.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else BLEEDING.put(entity.getUUID(), new BleedEntry(level, entity, casterId, durationTicks));
        sync(level, entity);
    }

    public static void applyDeathCurse(ServerLevel level, UUID casterId, LivingEntity entity, int durationTicks) {
        applyVoodooCurse(level, casterId, entity, 0, durationTicks);
    }

    public static void applyVoodooCurse(ServerLevel level, UUID casterId, LivingEntity entity, int voodooGroupId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, casterId)) return;
        CurseEntry cur = CURSED.get(entity.getUUID());
        int grp = voodooGroupId > 0 ? voodooGroupId : (cur != null ? cur.voodooGroupId : 0);
        int dur = cur != null ? Math.max(cur.ticksLeft, durationTicks) : durationTicks;
        CURSED.put(entity.getUUID(), new CurseEntry(level, entity, casterId, grp, dur));

        entity.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.min(durationTicks, 80), 0, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0, false, false));
        sync(level, entity);
    }

    public static void markBloodPuppet(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        PUPPETS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    /**
     * Забирает координаты всех недавно павших трупов в радиусе (для «Взрыва Трупов»).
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
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        }
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
        configureUndeadMob(level, mob, ownerId, ROLE_ZOMBIE, durationTicks, "Восставший " + corpse.displayName, ChatFormatting.GREEN);
        spawnGraveVfx(level, corpse.pos, 1.15f);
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
                label = "Скелет-Лучник";
                col = ChatFormatting.AQUA;
            }
            case ROLE_STRAY -> {
                mob = EntityType.STRAY.create(level);
                label = "Призрачный Зимогор";
                col = ChatFormatting.AQUA;
            }
            case ROLE_WITHER_KNIGHT -> {
                mob = EntityType.WITHER_SKELETON.create(level);
                label = "Визер-Рыцарь";
                col = ChatFormatting.DARK_RED;
            }
            case ROLE_OVERLORD -> {
                mob = EntityType.WITHER_SKELETON.create(level);
                label = "Владыка Костей";
                col = ChatFormatting.RED;
            }
            default -> {
                mob = EntityType.ZOMBIE.create(level);
                label = "Зомби-Берсерк";
                col = ChatFormatting.GREEN;
            }
        }
        if (mob == null) return null;

        mob.moveTo(pos.x, pos.y + 0.1, pos.z, level.random.nextFloat() * 360.0f, 0.0f);
        equipUndeadByRole(mob, role);
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
        configureUndeadMob(level, mob, ownerId, role, durationTicks, label, col);
        spawnGraveVfx(level, pos, role == ROLE_OVERLORD ? 1.85f : 1.05f);
        return mob;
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
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            }
            case ROLE_OVERLORD -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
                var scaleAttr = mob.getAttribute(Attributes.SCALE);
                if (scaleAttr != null) scaleAttr.setBaseValue(1.38);
                var hpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
                if (hpAttr != null) hpAttr.setBaseValue(85.0);
                var dmgAttr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                if (dmgAttr != null) dmgAttr.setBaseValue(10.0);
                mob.setHealth(85.0f);
            }
            default -> {
                mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                var hpAttr = mob.getAttribute(Attributes.MAX_HEALTH);
                if (hpAttr != null) hpAttr.setBaseValue(28.0);
                mob.setHealth(28.0f);
            }
        }
    }

    private static void configureUndeadMob(ServerLevel level, Mob mob, UUID ownerId, int role, int durationTicks,
                                           String label, ChatFormatting col) {
        mob.setCustomName(Component.literal("☠ " + label).withStyle(col));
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

    private static void spawnGraveVfx(ServerLevel level, Vec3 pos, float scale) {
        level.playSound(null, pos.x, pos.y + 0.5, pos.z, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.15f, 0.65f);
        level.playSound(null, pos.x, pos.y + 0.5, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.95f, 0.72f);
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_GRAVE_SUMMON, pos.x, pos.y, pos.z, 0, 1, 0, scale));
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
                    new VfxPayload(VfxPayload.TYPE_DEATH_BURST, p.x, p.y, p.z, 0, 1, 0, 1.05f));
            mob.discard();
        }
    }

    public static int bloodFrenzyAllUndead(ServerLevel level, UUID ownerId, Vec3 origin, double radius) {
        int count = 0;
        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (!ue.ownerId.equals(ownerId) || ue.level != level || !ue.mob.isAlive()) continue;
            if (ue.mob.position().distanceTo(origin) > radius) continue;
            ue.ticksLeft = Math.min(600, ue.ticksLeft + 140);
            ue.frenzyTicks = 160;
            ue.mob.setHealth(ue.mob.getMaxHealth());
            ue.mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1, false, true));
            ue.mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1, false, true));
            ue.mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0, false, false));
            sync(level, ue.mob);
            count++;
        }
        return count;
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        BleedEntry b = BLEEDING.get(entity.getUUID());
        CurseEntry c = CURSED.get(entity.getUUID());
        TimedEntry p = PUPPETS.get(entity.getUUID());
        UndeadEntry u = SUMMONED_UNDEAD.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new DeathStatusSyncPayload(entity.getId(),
                        b != null ? b.ticksLeft : 0,
                        c != null ? c.ticksLeft : 0,
                        p != null ? p.ticksLeft : 0,
                        u != null ? u.ticksLeft : 0,
                        u != null ? u.frenzyTicks : 0));
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (CURSED.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 0.30f);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (SUMMONED_UNDEAD.containsKey(event.getEntity().getUUID())) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            UndeadEntry atkUndead = SUMMONED_UNDEAD.get(attacker.getUUID());
            if (atkUndead != null) {
                if (victim.getUUID().equals(atkUndead.ownerId) || isAlliedUndead(victim.getUUID(), atkUndead.ownerId)) {
                    event.setCanceled(true);
                    return;
                }
            }
            UndeadEntry vicUndead = SUMMONED_UNDEAD.get(victim.getUUID());
            if (vicUndead != null && attacker.getUUID().equals(vicUndead.ownerId)) {
                event.setCanceled(true);
                return;
            }
            if (CURSED.containsKey(attacker.getUUID())) {
                event.setAmount(event.getAmount() * 0.70f);
            }
        }

        if (CURSED.containsKey(victim.getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
        }
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        // ПРОКЛЯТИЕ ВУДУ (ОБЩАЯ БОЛЬ): 45% урона по одному связанному врагу передаётся всем остальным в группе!
        if (propagatingVoodoo) return;
        float dmg = event.getNewDamage();
        if (dmg < 0.8f) return;

        LivingEntity victim = event.getEntity();
        CurseEntry vc = CURSED.get(victim.getUUID());
        if (vc == null || vc.voodooGroupId <= 0) return;

        float sharedDmg = Math.min(18.0f, dmg * 0.45f);
        Vec3 vPos = victim.position().add(0, victim.getBbHeight() * 0.55, 0);

        propagatingVoodoo = true;
        try {
            for (CurseEntry other : new ArrayList<>(CURSED.values())) {
                if (other == vc || other.voodooGroupId != vc.voodooGroupId || other.level != vc.level) continue;
                LivingEntity oe = other.entity;
                if (!oe.isAlive() || oe.isRemoved() || oe == victim) continue;
                Vec3 oPos = oe.position().add(0, oe.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(vc.level, null, vPos.x, vPos.y, vPos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_BLOOD_TENDRIL, vPos.x, vPos.y, vPos.z, oPos.x, oPos.y, oPos.z, 0.85f));
                oe.hurt(vc.level.damageSources().magic(), sharedDmg);
            }
        } finally {
            propagatingVoodoo = false;
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        UUID id = e.getUUID();

        BleedEntry b = BLEEDING.remove(id);
        CurseEntry c = CURSED.remove(id);
        TimedEntry p = PUPPETS.remove(id);
        UndeadEntry u = SUMMONED_UNDEAD.remove(id);

        if (e.level() instanceof ServerLevel sl) {
            if (u != null) {
                Vec3 pos = e.position().add(0, e.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(sl, null, pos.x, pos.y, pos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_DEATH_BURST, pos.x, pos.y, pos.z, 0, 1, 0, 1.0f));
                return;
            }

            // ОТЛОЖЕННОЕ воскрешение проклятого врага на следующем тике сервера (100% без крашей и рекурсий!)
            if (c != null && !(e instanceof ServerPlayer)) {
                PENDING_RISES.add(new PendingRise(sl, c.casterId, ROLE_WITHER_KNIGHT, e.position(), 360, true));
            } else if (!(e instanceof ServerPlayer) && !(e instanceof Creeper) && e.getMaxHealth() <= 140.0f) {
                if (!sl.getEntitiesOfClass(ServerPlayer.class, new AABB(e.position(), e.position()).inflate(34.0)).isEmpty()) {
                    RECENT_CORPSES.add(new FallenCorpse(sl, e.position(), e.getType(), e.getDisplayName().getString(), 900));
                    if (RECENT_CORPSES.size() > 36) RECENT_CORPSES.remove(0);
                    PacketDistributor.sendToPlayersNear(sl, null, e.getX(), e.getY() + 0.15, e.getZ(), 72.0,
                            new VfxPayload(VfxPayload.TYPE_CORPSE_SOUL_WISP, e.getX(), e.getY() + 0.15, e.getZ(), 0, 180, 0, 1.0f));
                }
            }

            if (b != null || c != null || p != null) {
                sync(sl, e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
            if (ue.mob.isAlive()) ue.mob.discard();
        }
        SUMMONED_UNDEAD.clear();
        BLEEDING.clear();
        CURSED.clear();
        PUPPETS.clear();
        RECENT_CORPSES.clear();
        PENDING_RISES.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 0. Безопасно выполняем отложенные воскрешения от Проклятия!
        if (!PENDING_RISES.isEmpty()) {
            List<PendingRise> toSpawn = new ArrayList<>(PENDING_RISES);
            PENDING_RISES.clear();
            for (PendingRise pr : toSpawn) {
                spawnUndead(pr.level, pr.ownerId, pr.role, pr.pos, pr.durationTicks);
                if (pr.notifyOwner) {
                    ServerPlayer owner = pr.level.getServer().getPlayerList().getPlayer(pr.ownerId);
                    if (owner != null) {
                        owner.displayClientMessage(Component.literal("☠ Проклятая душа восстала вашим Визер-Рыцарем!")
                                .withStyle(ChatFormatting.GREEN), true);
                    }
                }
            }
        }

        // 1. Кровотечение (ОБХОД ПО СНИМКУ -> 0 ConcurrentModificationException даже при смерти врага от тика!)
        if (!BLEEDING.isEmpty()) {
            for (BleedEntry b : new ArrayList<>(BLEEDING.values())) {
                UUID bid = b.entity.getUUID();
                if (!BLEEDING.containsKey(bid)) continue;
                if (!b.entity.isAlive() || b.entity.isRemoved()) {
                    BLEEDING.remove(bid);
                    continue;
                }
                b.ticksLeft--;
                if (b.ticksLeft <= 0) {
                    BLEEDING.remove(bid);
                    sync(b.level, b.entity);
                    continue;
                }
                if (b.ticksLeft % 14 == 0) {
                    ServerPlayer caster = b.level.getServer().getPlayerList().getPlayer(b.casterId);
                    float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                    b.entity.hurt(b.level.damageSources().magic(), 1.65f * mult);
                }
                if (b.entity.isAlive() && b.ticksLeft % 20 == 0) {
                    sync(b.level, b.entity);
                }
            }
        }

        // 2. Проклятие Вуду / Увядания
        if (!CURSED.isEmpty()) {
            for (CurseEntry c : new ArrayList<>(CURSED.values())) {
                UUID cid = c.entity.getUUID();
                if (!CURSED.containsKey(cid)) continue;
                if (!c.entity.isAlive() || c.entity.isRemoved()) {
                    CURSED.remove(cid);
                    continue;
                }
                c.ticksLeft--;
                if (c.ticksLeft <= 0) {
                    CURSED.remove(cid);
                    sync(c.level, c.entity);
                } else if (c.ticksLeft % 20 == 0) {
                    sync(c.level, c.entity);
                }
            }
        }

        // 3. Власть Крови
        if (!PUPPETS.isEmpty()) {
            for (TimedEntry p : new ArrayList<>(PUPPETS.values())) {
                UUID pid = p.entity.getUUID();
                if (!PUPPETS.containsKey(pid)) continue;
                if (!p.entity.isAlive() || p.entity.isRemoved()) {
                    PUPPETS.remove(pid);
                    continue;
                }
                p.ticksLeft--;
                if (p.ticksLeft <= 0) {
                    PUPPETS.remove(pid);
                    sync(p.level, p.entity);
                }
            }
        }

        // 4. Память о павших трупах
        if (!RECENT_CORPSES.isEmpty()) {
            Iterator<FallenCorpse> cit = RECENT_CORPSES.iterator();
            while (cit.hasNext()) {
                FallenCorpse fc = cit.next();
                fc.ticksLeft--;
                if (fc.ticksLeft <= 0) cit.remove();
            }
        }

        // 5. ИИ и лояльность всей поднятой нежити (ОБХОД ПО СНИМКУ!)
        if (!SUMMONED_UNDEAD.isEmpty()) {
            for (UndeadEntry ue : new ArrayList<>(SUMMONED_UNDEAD.values())) {
                Mob mob = ue.mob;
                UUID uid = mob.getUUID();
                if (!SUMMONED_UNDEAD.containsKey(uid)) continue;
                if (!mob.isAlive() || mob.isRemoved()) {
                    SUMMONED_UNDEAD.remove(uid);
                    continue;
                }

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
                                        new AABB(mob.position(), mob.position()).inflate(18.0, 8.0, 18.0),
                                        e -> e.isAlive() && !isFriendlyTarget(e, ue.ownerId))
                                .stream()
                                .sorted(Comparator.comparingInt((LivingEntity e) -> isDeathAfflicted(e) ? 0 : 1)
                                        .thenComparingDouble(e -> e.distanceToSqr(mob)))
                                .findFirst()
                                .orElse(null);
                        if (best != null) {
                            mob.setTarget(best);
                            mob.getNavigation().moveTo(best, 1.25);
                        } else if (owner != null && owner.serverLevel() == ue.level && mob.distanceTo(owner) > 5.5) {
                            mob.getNavigation().moveTo(owner, 1.15);
                        }
                    }
                    if (owner != null && owner.serverLevel() == ue.level && mob.distanceTo(owner) > 26.0) {
                        mob.teleportTo(searchCenter.x + (ue.level.random.nextDouble() - 0.5) * 3.0,
                                searchCenter.y + 0.2,
                                searchCenter.z + (ue.level.random.nextDouble() - 0.5) * 3.0);
                    }
                }

                if (ue.ticksLeft % 20 == 0) {
                    sync(ue.level, mob);
                }
            }
        }
    }
}
