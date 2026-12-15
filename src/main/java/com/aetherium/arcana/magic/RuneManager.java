package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.RuneStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальные тактические механики Тайной Школы Рун (v0.21.0):
 * 1. Руна Великана (Giant Rune): на 12 сек. увеличивает рост мага в 2.8x (Attributes.SCALE +1.8!),
 *    дальность атаки, шаг, +16 ХП и сейсмические удары при приземлении/беге!
 * 2. Руническое Запечатывание (D&D Imprisonment): переносит игрока в Измерение Заточения (prison_realm
 *    или изолированную кристальную камеру в void_realm), пока его Алмаз Заточения не разобьют!
 * 3. Руна Оцепенения, Багровая Руна Смерти (3D-Гильотина), Руническое Клеймо и Руна Возврата.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class RuneManager {

    public static final ResourceKey<Level> PRISON_REALM_KEY =
            ResourceKey.create(Registries.DIMENSION, AetheriumMod.id("prison_realm"));

    private static final ResourceLocation GIANT_SCALE_MOD = AetheriumMod.id("giant_rune_scale");
    private static final ResourceLocation GIANT_HP_MOD    = AetheriumMod.id("giant_rune_hp");
    private static final ResourceLocation GIANT_DMG_MOD   = AetheriumMod.id("giant_rune_dmg");
    private static final ResourceLocation GIANT_KB_MOD    = AetheriumMod.id("giant_rune_kb");
    private static final ResourceLocation GIANT_STEP_MOD  = AetheriumMod.id("giant_rune_step");
    private static final ResourceLocation GIANT_REACH_E   = AetheriumMod.id("giant_rune_reach_entity");
    private static final ResourceLocation GIANT_REACH_B   = AetheriumMod.id("giant_rune_reach_block");
    private static final ResourceLocation GIANT_FALL_MOD  = AetheriumMod.id("giant_rune_safe_fall");

    private static final Map<UUID, TimedEntry> BRANDS = new HashMap<>();
    private static final Map<UUID, PetrifyEntry> PETRIFIED = new HashMap<>();
    private static final Map<UUID, DeathMarkEntry> DEATH_MARKS = new HashMap<>();
    private static final Map<UUID, GiantEntry> GIANTS = new HashMap<>();
    private static final Map<UUID, ImprisonedEntry> IMPRISONED = new HashMap<>();
    private static final Map<UUID, WaypointEntry> WAYPOINTS = new HashMap<>();
    private static int nextRuneId = 1;
    private static int nextPrisonCellIdx = 0;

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

    private static class PetrifyEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final double anchorX, anchorY, anchorZ;
        final boolean prevNoAi;
        int ticksLeft;

        PetrifyEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.anchorX = entity.getX();
            this.anchorY = entity.getY();
            this.anchorZ = entity.getZ();
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.ticksLeft = ticksLeft;
        }
    }

    private static class DeathMarkEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;
        float storedDamage = 0.0f;

        DeathMarkEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class GiantEntry {
        final ServerPlayer player;
        int ticksLeft;
        int stompCooldown = 0;
        boolean wasAirborne = false;

        GiantEntry(ServerPlayer player, int ticksLeft) {
            this.player = player;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class ImprisonedEntry {
        final ResourceKey<Level> prisonDimKey;
        final double cellX, cellY, cellZ;
        final String casterName;
        int tickCounter = 0;

        ImprisonedEntry(ResourceKey<Level> prisonDimKey, double cellX, double cellY, double cellZ, String casterName) {
            this.prisonDimKey = prisonDimKey;
            this.cellX = cellX;
            this.cellY = cellY;
            this.cellZ = cellZ;
            this.casterName = casterName;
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

    public static boolean isGiant(LivingEntity entity) {
        return GIANTS.containsKey(entity.getUUID());
    }

    public static boolean isImprisoned(UUID playerId) {
        return IMPRISONED.containsKey(playerId);
    }

    public static boolean isOvercharged(UUID playerId) {
        return GIANTS.containsKey(playerId);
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

    public static void applyPetrifyChains(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        PetrifyEntry existing = PETRIFIED.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, entity);
            return;
        }
        PetrifyEntry entry = new PetrifyEntry(level, entity, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 5, false, false));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2, false, false));
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        PETRIFIED.put(entity.getUUID(), entry);
        applyBrand(level, entity, Math.max(durationTicks + 60, 140));
        sync(level, entity);
    }

    public static void applyRuneOfDeath(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        DeathMarkEntry cur = DEATH_MARKS.get(entity.getUUID());
        if (cur == null) {
            DEATH_MARKS.put(entity.getUUID(), new DeathMarkEntry(level, entity, casterId, durationTicks));
        } else {
            cur.ticksLeft = Math.min(cur.ticksLeft, durationTicks);
        }
        applyBrand(level, entity, durationTicks + 40);
        sync(level, entity);
    }

    public static boolean forceDetonateDeathMark(ServerLevel level, LivingEntity entity) {
        DeathMarkEntry entry = DEATH_MARKS.remove(entity.getUUID());
        if (entry == null) return false;
        sync(level, entity);
        executeDeathGuillotine(entry);
        return true;
    }

    // =========================================================================
    // РУНА ВЕЛИКАНА (GIANT RUNE — УВЕЛИЧИВАЕТ РАЗМЕР ИГРОКА В 2.8 РАЗА!)
    // =========================================================================
    public static void applyGiantForm(ServerLevel level, ServerPlayer player, int durationTicks) {
        if (!player.isAlive() || durationTicks <= 0) return;
        GiantEntry existing = GIANTS.get(player.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, player);
            return;
        }

        addOrReplaceMod(player.getAttribute(Attributes.SCALE), GIANT_SCALE_MOD, 1.80, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.MAX_HEALTH), GIANT_HP_MOD, 16.0, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.ATTACK_DAMAGE), GIANT_DMG_MOD, 5.0, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), GIANT_KB_MOD, 0.80, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.STEP_HEIGHT), GIANT_STEP_MOD, 1.40, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), GIANT_REACH_E, 2.80, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), GIANT_REACH_B, 3.00, AttributeModifier.Operation.ADD_VALUE);
        addOrReplaceMod(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), GIANT_FALL_MOD, 8.0, AttributeModifier.Operation.ADD_VALUE);

        player.heal(12.0f);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, durationTicks, 0, false, true));
        GIANTS.put(player.getUUID(), new GiantEntry(player, durationTicks));
        sync(level, player);

        // Стартовый сейсмический удар роста Великана!
        triggerGiantStomp(level, player, 5.8, 9.5f);
    }

    private static void addOrReplaceMod(AttributeInstance inst, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        if (inst == null) return;
        inst.removeModifier(id);
        inst.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    private static void clearGiantModifiers(ServerPlayer player) {
        removeMod(player.getAttribute(Attributes.SCALE), GIANT_SCALE_MOD);
        removeMod(player.getAttribute(Attributes.MAX_HEALTH), GIANT_HP_MOD);
        removeMod(player.getAttribute(Attributes.ATTACK_DAMAGE), GIANT_DMG_MOD);
        removeMod(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), GIANT_KB_MOD);
        removeMod(player.getAttribute(Attributes.STEP_HEIGHT), GIANT_STEP_MOD);
        removeMod(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), GIANT_REACH_E);
        removeMod(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), GIANT_REACH_B);
        removeMod(player.getAttribute(Attributes.SAFE_FALL_DISTANCE), GIANT_FALL_MOD);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void removeMod(AttributeInstance inst, ResourceLocation id) {
        if (inst != null) inst.removeModifier(id);
    }

    private static void triggerGiantStomp(ServerLevel level, ServerPlayer giant, double radius, float baseDmg) {
        Vec3 pos = giant.position();
        float mult = WizardProgressionManager.getEffectiveDamageMultiplier(giant);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.05f, 0.62f);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.35f, 0.55f);

        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y + 0.1, pos.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_RUNE_GIANT_STOMP, pos.x, pos.y + 0.1, pos.z, 0, 1, 0, (float) radius));

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(radius, 4.0, radius),
                ent -> ent.isAlive() && !ent.getUUID().equals(giant.getUUID()) && ent.position().distanceTo(pos) <= radius)) {
            boolean wasAlive = e.isAlive();
            e.hurt(level.damageSources().indirectMagic(giant, giant), baseDmg * mult);
            applyBrand(level, e, 120);
            Vec3 out = e.position().subtract(pos);
            Vec3 h = new Vec3(out.x, 0, out.z);
            h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
            e.setDeltaMovement(h.x * 0.95, 0.58, h.z * 0.95);
            e.hurtMarked = true;
            WizardProgressionManager.grantCombatXp(giant, "rune_resonance", e, wasAlive && !e.isAlive(), 2);
        }
    }

    // =========================================================================
    // РУНИЧЕСКОЕ ЗАПЕЧАТЫВАНИЕ (D&D IMPRISONMENT — ЗАТОЧЕНИЕ В ДРУГОМ ИЗМЕРЕНИИ!)
    // =========================================================================
    public static void imprisonPlayer(ServerPlayer victim, String casterName) {
        MinecraftServer server = victim.getServer();
        if (server == null) return;

        // Пробуем настоящее измерение aetherium:prison_realm, а на старых мирах — изолированную камеру в void_realm!
        ServerLevel prisonLevel = server.getLevel(PRISON_REALM_KEY);
        double cx, cz;
        if (prisonLevel != null) {
            int slot = nextPrisonCellIdx++;
            cx = 0.5 + slot * 96.0;
            cz = 0.5;
        } else {
            prisonLevel = server.getLevel(VoidManager.VOID_REALM_KEY);
            if (prisonLevel == null) prisonLevel = server.overworld();
            int slot = nextPrisonCellIdx++;
            cx = 12000.5 + slot * 96.0;
            cz = 12000.5;
        }
        double cy = 64.0;

        ImprisonedEntry entry = new ImprisonedEntry(prisonLevel.dimension(), cx, cy, cz, casterName);
        IMPRISONED.put(victim.getUUID(), entry);

        victim.teleportTo(prisonLevel, cx, cy, cz, victim.getYRot(), 0.0f);
        victim.setDeltaMovement(Vec3.ZERO);
        victim.fallDistance = 0.0f;
        victim.hurtMarked = true;

        prisonLevel.playSound(null, cx, cy + 1.0, cz, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95f, 1.35f);
        prisonLevel.playSound(null, cx, cy + 1.0, cz, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.4f, 0.85f);

        victim.sendSystemMessage(Component.literal("✦ ВЫ ЗАПЕЧАТАНЫ В АЛМАЗЕ ЗАТОЧЕНИЯ магом " + casterName + "!")
                .withStyle(ChatFormatting.AQUA));
        sync(prisonLevel, victim);
    }

    public static void releaseImprisonedPlayer(ServerPlayer prisoner, ServerLevel targetLevel, Vec3 releasePos) {
        IMPRISONED.remove(prisoner.getUUID());
        prisoner.teleportTo(targetLevel, releasePos.x, releasePos.y, releasePos.z, prisoner.getYRot(), prisoner.getXRot());
        prisoner.setDeltaMovement(0, 0.18, 0);
        prisoner.fallDistance = 0.0f;
        prisoner.hurtMarked = true;
        prisoner.sendSystemMessage(Component.literal("✦ Алмаз Заточения расколот — вы свободны!")
                .withStyle(ChatFormatting.GREEN));
        sync(targetLevel, prisoner);
    }

    public static WaypointEntry consumeWaypoint(UUID playerId) {
        return WAYPOINTS.remove(playerId);
    }

    public static int setWaypoint(ServerLevel level, ServerPlayer player, Vec3 pos) {
        int id = nextRuneId++;
        WAYPOINTS.put(player.getUUID(), new WaypointEntry(id, level, pos, player.getHealth(), 280));
        return id;
    }

    private static void executeDeathGuillotine(DeathMarkEntry dm) {
        LivingEntity target = dm.entity;
        if (!target.isAlive() || target.isRemoved()) return;

        Vec3 pos = target.position();
        ServerLevel level = dm.level;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(dm.casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.75f, 1.45f);
        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.65f);
        level.playSound(null, pos.x, pos.y + 1.0, pos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.1f, 0.55f);

        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_RUNE_DEATH_STRIKE, pos.x, pos.y, pos.z, 0, 1, 0, 1.65f));

        float totalDmg = (20.0f * mult) + Math.min(45.0f, dm.storedDamage * 0.50f);
        if (target.getMaxHealth() <= 160.0f && (target.getHealth() / target.getMaxHealth()) < 0.22f) {
            totalDmg = Math.max(totalDmg, target.getHealth() + 25.0f);
        }

        boolean wasAlive = target.isAlive();
        target.hurt(level.damageSources().magic(), totalDmg);
        if (caster != null) {
            WizardProgressionManager.grantCombatXp(caster, "rune_overcharge", target, wasAlive && !target.isAlive(), 6);
        }
    }

    private static void releasePetrify(PetrifyEntry entry) {
        if (entry.entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        sync(entry.level, entry.entity);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry b = BRANDS.get(entity.getUUID());
        PetrifyEntry p = PETRIFIED.get(entity.getUUID());
        DeathMarkEntry d = DEATH_MARKS.get(entity.getUUID());
        GiantEntry g = GIANTS.get(entity.getUUID());
        int impTicks = IMPRISONED.containsKey(entity.getUUID()) ? 100 : 0;
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new RuneStatusSyncPayload(entity.getId(),
                        b != null ? b.ticksLeft : 0,
                        p != null ? p.ticksLeft : 0,
                        d != null ? d.ticksLeft : 0,
                        g != null ? g.ticksLeft : 0,
                        impTicks));
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        // Убираем случайные остатки модификаторов великана при входе
        clearGiantModifiers(sp);
        // Если игрок перезашёл, находясь в Измерении Заточения (или в тюремной зоне void_realm) — восстанавливаем статус!
        boolean inPrisonDim = sp.level().dimension().equals(PRISON_REALM_KEY);
        boolean inVoidPrisonZone = sp.level().dimension().equals(VoidManager.VOID_REALM_KEY)
                && sp.getX() > 11000.0 && sp.getZ() > 11000.0;
        if (inPrisonDim || inVoidPrisonZone) {
            IMPRISONED.putIfAbsent(sp.getUUID(), new ImprisonedEntry(
                    sp.level().dimension(), sp.getX(), 64.0, sp.getZ(), "Древняя Печать"));
            sync(sp.serverLevel(), sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (GIANTS.remove(sp.getUUID()) != null) {
                clearGiantModifiers(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ImprisonedEntry imp = IMPRISONED.get(sp.getUUID());
            if (imp != null && !sp.level().dimension().equals(imp.prisonDimKey)) {
                IMPRISONED.remove(sp.getUUID());
                sync(sp.serverLevel(), sp);
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (IMPRISONED.containsKey(entity.getUUID())) {
            event.setCanceled(true);
            return;
        }
        if (BRANDS.containsKey(entity.getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (IMPRISONED.containsKey(entity.getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
            return;
        }
        if (entity instanceof ServerPlayer sp && GIANTS.containsKey(sp.getUUID())) {
            if (event.getDistance() >= 2.2f) {
                triggerGiantStomp(sp.serverLevel(), sp, 6.2, 10.0f);
            }
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        DeathMarkEntry dm = DEATH_MARKS.get(victim.getUUID());
        if (dm != null && event.getNewDamage() > 0.2f) {
            dm.storedDamage += event.getNewDamage();
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        TimedEntry b = BRANDS.remove(e.getUUID());
        PetrifyEntry p = PETRIFIED.remove(e.getUUID());
        DeathMarkEntry d = DEATH_MARKS.remove(e.getUUID());
        GiantEntry g = GIANTS.remove(e.getUUID());
        if (g != null && e instanceof ServerPlayer sp) {
            clearGiantModifiers(sp);
        }
        if (p != null) releasePetrify(p);
        ServerLevel lvl = b != null ? b.level : (p != null ? p.level : (d != null ? d.level : (e.level() instanceof ServerLevel sl ? sl : null)));
        if (lvl != null) sync(lvl, e);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Бренды
        if (!BRANDS.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = BRANDS.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) { it.remove(); continue; }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) { it.remove(); sync(t.level, t.entity); }
                else if (t.ticksLeft % 20 == 0) sync(t.level, t.entity);
            }
        }

        // 2. Руна Оцепенения
        if (!PETRIFIED.isEmpty()) {
            Iterator<Map.Entry<UUID, PetrifyEntry>> it = PETRIFIED.entrySet().iterator();
            while (it.hasNext()) {
                PetrifyEntry p = it.next().getValue();
                LivingEntity ent = p.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    releasePetrify(p);
                    continue;
                }
                p.ticksLeft--;
                if (p.ticksLeft <= 0) {
                    it.remove();
                    releasePetrify(p);
                    continue;
                }
                ent.setDeltaMovement(Vec3.ZERO);
                ent.fallDistance = 0.0f;
                if (ent.distanceToSqr(p.anchorX, p.anchorY, p.anchorZ) > 0.02) {
                    ent.setPos(p.anchorX, p.anchorY, p.anchorZ);
                }
                ent.hurtMarked = true;
                if (p.ticksLeft % 15 == 0) sync(p.level, ent);
            }
        }

        // 3. Руна Смерти
        if (!DEATH_MARKS.isEmpty()) {
            List<DeathMarkEntry> readyToExecute = null;
            Iterator<Map.Entry<UUID, DeathMarkEntry>> it = DEATH_MARKS.entrySet().iterator();
            while (it.hasNext()) {
                DeathMarkEntry dm = it.next().getValue();
                if (!dm.entity.isAlive() || dm.entity.isRemoved()) { it.remove(); continue; }
                dm.ticksLeft--;
                if (dm.ticksLeft == 38 || dm.ticksLeft == 18) {
                    dm.level.playSound(null, dm.entity.getX(), dm.entity.getY() + 1.0, dm.entity.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, dm.ticksLeft == 18 ? 0.65f : 0.85f);
                }
                if (dm.ticksLeft <= 0) {
                    it.remove();
                    sync(dm.level, dm.entity);
                    if (readyToExecute == null) readyToExecute = new ArrayList<>();
                    readyToExecute.add(dm);
                } else if (dm.ticksLeft % 15 == 0) {
                    sync(dm.level, dm.entity);
                }
            }
            if (readyToExecute != null) {
                for (DeathMarkEntry dm : readyToExecute) executeDeathGuillotine(dm);
            }
        }

        // 4. Руна Великана (сейсмические шаги при беге + снятие атрибутов по окончании!)
        if (!GIANTS.isEmpty()) {
            Iterator<Map.Entry<UUID, GiantEntry>> it = GIANTS.entrySet().iterator();
            while (it.hasNext()) {
                GiantEntry g = it.next().getValue();
                ServerPlayer sp = g.player;
                if (!sp.isAlive() || sp.isRemoved()) {
                    it.remove();
                    clearGiantModifiers(sp);
                    continue;
                }
                g.ticksLeft--;
                if (g.stompCooldown > 0) g.stompCooldown--;

                if (g.ticksLeft <= 0) {
                    it.remove();
                    clearGiantModifiers(sp);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.85f, 1.15f);
                    sync(sp.serverLevel(), sp);
                    continue;
                }

                // Сейсмический удар при приземлении с прыжка или каждые 1.2с во время спринта!
                if (!sp.onGround()) {
                    g.wasAirborne = true;
                } else if (g.wasAirborne) {
                    g.wasAirborne = false;
                    if (g.stompCooldown <= 0) {
                        g.stompCooldown = 14;
                        triggerGiantStomp(sp.serverLevel(), sp, 5.8, 9.0f);
                    }
                } else if (sp.isSprinting() && g.stompCooldown <= 0) {
                    g.stompCooldown = 24;
                    triggerGiantStomp(sp.serverLevel(), sp, 4.6, 5.5f);
                }

                if (g.ticksLeft % 15 == 0) {
                    sync(sp.serverLevel(), sp);
                }
            }
        }

        // 5. Заточенные игроки в Измерении Заточения (удерживаем внутри кристальной камеры 5x5)
        if (!IMPRISONED.isEmpty()) {
            MinecraftServer server = event.getServer();
            for (Map.Entry<UUID, ImprisonedEntry> en : IMPRISONED.entrySet()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(en.getKey());
                if (sp == null || !sp.isAlive()) continue;
                ImprisonedEntry imp = en.getValue();
                imp.tickCounter++;

                if (sp.level().dimension().equals(imp.prisonDimKey)) {
                    double dx = sp.getX() - imp.cellX;
                    double dz = sp.getZ() - imp.cellZ;
                    if (dx * dx + dz * dz > 6.25 || sp.getY() < imp.cellY - 1.5 || sp.getY() > imp.cellY + 5.5) {
                        sp.teleportTo(sp.serverLevel(), imp.cellX, imp.cellY, imp.cellZ, sp.getYRot(), sp.getXRot());
                        sp.setDeltaMovement(Vec3.ZERO);
                    }
                    sp.fallDistance = 0.0f;
                    if (imp.tickCounter % 20 == 1) {
                        sync(sp.serverLevel(), sp);
                        sp.displayClientMessage(
                                Component.literal("✦ Вы заточены внутри Алмаза Заточения (" + imp.casterName + ")")
                                        .withStyle(ChatFormatting.AQUA), true);
                    }
                }
            }
        }

        // 6. Руны Возврата
        if (!WAYPOINTS.isEmpty()) {
            Iterator<Map.Entry<UUID, WaypointEntry>> wit = WAYPOINTS.entrySet().iterator();
            while (wit.hasNext()) {
                WaypointEntry w = wit.next().getValue();
                w.ticksLeft--;
                if (w.ticksLeft <= 0) wit.remove();
            }
        }
    }
}
