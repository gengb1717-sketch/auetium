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
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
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
 * Уникальная система Мифической Школы Смерти (v0.23.0):
 * 1. Истинная Некромантия (Поднимание Мёртвых): призывает реальных Зомби-Берсерков, Скелетов-Лучников,
 *    Зимогоров, Визер-Рыцарей, Владыку Костей — и умеет воскрешать недавно павших врагов (FallenCorpse)!
 *    Вся поднятая нежить не горит на солнце, полностью верна магу и не дропает бесконечный лут.
 * 2. Кровотечение (Bleeding): периодический урон кровью + питает Кровавую Жатву и вампиризм.
 * 3. Проклятие Увядания (Death Curse): -30% урона врага, -70% его лечения, +25% урона по нему;
 *    если проклятый враг умирает — он АВТОМАТИЧЕСКИ восстаёт верным Скелетом-Рыцарем!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class DeathManager {

    public static final int ROLE_ZOMBIE = 0;
    public static final int ROLE_SKELETON = 1;
    public static final int ROLE_WITHER_KNIGHT = 2;
    public static final int ROLE_STRAY = 3;
    public static final int ROLE_OVERLORD = 4;

    private static final int MAX_UNDEAD_PER_MAGE = 8;

    private static final Map<UUID, BleedEntry> BLEEDING = new HashMap<>();
    private static final Map<UUID, CurseEntry> CURSED = new HashMap<>();
    private static final Map<UUID, TimedEntry> PUPPETS = new HashMap<>();
    private static final Map<UUID, UndeadEntry> SUMMONED_UNDEAD = new HashMap<>();
    private static final List<FallenCorpse> RECENT_CORPSES = new ArrayList<>();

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
        int ticksLeft;

        CurseEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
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
        if (!entity.isAlive() || durationTicks <= 0 || isFriendlyTarget(entity, casterId)) return;
        CurseEntry cur = CURSED.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else CURSED.put(entity.getUUID(), new CurseEntry(level, entity, casterId, durationTicks));

        entity.addEffect(new MobEffectInstance(MobEffects.WITHER, Math.min(durationTicks, 90), 0, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0, false, false));
        sync(level, entity);
    }

    public static void markBloodPuppet(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        PUPPETS.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    /**
     * Поднимает до maxCount недавно павших мобов поблизости как верную нежить!
     * Возвращает количество реально воскрешённых павших.
     */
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
        // Криперов перерождаем в Визер-Рыцарей, чтобы они не взрывали самого мага и его постройки!
        EntityType<?> spawnType = corpse.entityType;
        if (spawnType == EntityType.CREEPER || spawnType == EntityType.ENDERMAN) {
            spawnType = EntityType.WITHER_SKELETON;
        }
        var created = spawnType.create(level);
        if (!(created instanceof Mob mob)) {
            return spawnUndead(level, ownerId, ROLE_ZOMBIE, corpse.pos, durationTicks);
        }

        mob.moveTo(corpse.pos.x, corpse.pos.y + 0.1, corpse.pos.z, level.random.nextFloat() * 360.0f, 0.0f);
        configureUndeadMob(level, mob, ownerId, ROLE_ZOMBIE, durationTicks, "Восставший " + corpse.displayName, ChatFormatting.GREEN);
        // Даём шлем, чтобы зомби/скелеты не сгорали на солнце
        if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        }
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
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
        configureUndeadMob(level, mob, ownerId, role, durationTicks, label, col);
        clearAllDropChances(mob);
        level.addFreshEntity(mob);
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

    /**
     * Исцеляет всю верную нежить мага и вводит её в Кровавое Бешенство (Сила II + Скорость II на 8с)!
     */
    public static int bloodFrenzyAllUndead(ServerLevel level, UUID ownerId, Vec3 origin, double radius) {
        int count = 0;
        for (UndeadEntry ue : SUMMONED_UNDEAD.values()) {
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
        // Проклятие Увядания режет входящее лечение цели на 70%!
        if (CURSED.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 0.30f);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        // Призванная нежить не должна ронять бесконечные мечи/луки/кости
        if (SUMMONED_UNDEAD.containsKey(event.getEntity().getUUID())) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        // 1. Защита от огня по своим между магом и его поднятой нежитью!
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

            // 2. Проклятый враг наносит на 30% меньше урона!
            if (CURSED.containsKey(attacker.getUUID())) {
                event.setAmount(event.getAmount() * 0.70f);
            }
        }

        // 3. Проклятый враг получает на +25% больше урона!
        if (CURSED.containsKey(victim.getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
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

            // Если враг умер под ПРОКЛЯТИЕМ УВЯДАНИЯ -> он АВТОМАТИЧЕСКИ восстаёт верным Скелетом-Рыцарем!
            if (c != null && !(e instanceof ServerPlayer)) {
                spawnUndead(sl, c.casterId, ROLE_WITHER_KNIGHT, e.position(), 360);
                ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(c.casterId);
                if (owner != null) {
                    owner.displayClientMessage(Component.literal("☠ Проклятая душа восстала вашим Визер-Рыцарем!")
                            .withStyle(ChatFormatting.GREEN), true);
                }
            } else if (!(e instanceof ServerPlayer) && !(e instanceof Creeper) && e.getMaxHealth() <= 140.0f) {
                // Запоминаем павшего моба на 45 сек. для «Восстания Мёртвых», если рядом есть игроки!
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
        for (UndeadEntry ue : SUMMONED_UNDEAD.values()) {
            if (ue.mob.isAlive()) ue.mob.discard();
        }
        SUMMONED_UNDEAD.clear();
        RECENT_CORPSES.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Кровотечение (периодический урон кровью каждые 14 тиков!)
        if (!BLEEDING.isEmpty()) {
            Iterator<Map.Entry<UUID, BleedEntry>> it = BLEEDING.entrySet().iterator();
            while (it.hasNext()) {
                BleedEntry b = it.next().getValue();
                if (!b.entity.isAlive() || b.entity.isRemoved()) { it.remove(); continue; }
                b.ticksLeft--;
                if (b.ticksLeft <= 0) {
                    it.remove();
                    sync(b.level, b.entity);
                    continue;
                }
                if (b.ticksLeft % 14 == 0) {
                    ServerPlayer caster = b.level.getServer().getPlayerList().getPlayer(b.casterId);
                    float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                    b.entity.hurt(b.level.damageSources().magic(), 1.65f * mult);
                }
                if (b.ticksLeft % 20 == 0) sync(b.level, b.entity);
            }
        }

        // 2. Проклятие Увядания
        if (!CURSED.isEmpty()) {
            Iterator<Map.Entry<UUID, CurseEntry>> it = CURSED.entrySet().iterator();
            while (it.hasNext()) {
                CurseEntry c = it.next().getValue();
                if (!c.entity.isAlive() || c.entity.isRemoved()) { it.remove(); continue; }
                c.ticksLeft--;
                if (c.ticksLeft <= 0) { it.remove(); sync(c.level, c.entity); }
                else if (c.ticksLeft % 20 == 0) sync(c.level, c.entity);
            }
        }

        // 3. Власть Крови (марионетки)
        if (!PUPPETS.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = PUPPETS.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry p = it.next().getValue();
                if (!p.entity.isAlive() || p.entity.isRemoved()) { it.remove(); continue; }
                p.ticksLeft--;
                if (p.ticksLeft <= 0) { it.remove(); sync(p.level, p.entity); }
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

        // 5. ИИ и лояльность всей поднятой нежити (не горят на солнце, бьют врагов мага, следуют за магом!)
        if (!SUMMONED_UNDEAD.isEmpty()) {
            Iterator<Map.Entry<UUID, UndeadEntry>> uit = SUMMONED_UNDEAD.entrySet().iterator();
            while (uit.hasNext()) {
                UndeadEntry ue = uit.next().getValue();
                Mob mob = ue.mob;
                if (!mob.isAlive() || mob.isRemoved()) { uit.remove(); continue; }

                ue.ticksLeft--;
                if (ue.frenzyTicks > 0) ue.frenzyTicks--;
                if (ue.ticksLeft <= 0) {
                    uit.remove();
                    dissolveUndead(ue);
                    continue;
                }

                // Иммунитет к солнечному горению
                if (mob.isOnFire()) mob.clearFire();

                // Никогда не атакует владельца или другую союзную нежить!
                LivingEntity curTgt = mob.getTarget();
                if (curTgt != null && (!curTgt.isAlive() || isFriendlyTarget(curTgt, ue.ownerId))) {
                    mob.setTarget(null);
                    curTgt = null;
                }

                // Каждые 6 тиков ищем ближайшего врага в 18 бл. (приоритет проклятым/кровоточащим!)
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
                    // Если нежить сильно отстала от мага (>26 бл.), телепортируем ближе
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
