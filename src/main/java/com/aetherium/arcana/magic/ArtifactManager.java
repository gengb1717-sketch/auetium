package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.item.EternalElixirItem;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Управляет всеми активными и пассивными механиками 8 Артефактов Арканной Кузни:
 * 1. Клинок Звёздного Рассвета (3D-дуга плазмы)
 * 2. Хроно-Куб Эфира (сброс КД + 6.5-бл. купол Замедления Времени)
 * 3. Кольцо Бесконечного Потока (Прилив Эфира: +65% MP и +20% урона на 5с)
 * 4. Амулет Кровавой Луны (10% магический вампиризм + Жатва Луны)
 * 5. Вечный Эликсир Арканы (мгновенный хил/мана + заряд за убийства)
 * 6. Сапоги Небесного Зефира (анти-падение, скорость + Двойной Прыжок в воздухе)
 * 7. Посох Призматического Грома (цепной разряд до 5 врагов)
 * 8. Фонарь Блуждающих Душ (2 пассивных огонька-хранителя + рой из 5 самонаводящихся душ)
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class ArtifactManager {

    private static final List<ArtifactTask> TASKS = new ArrayList<>();
    private static final List<ArtifactTask> PENDING_TASKS = new ArrayList<>();
    private static final Map<UUID, Integer> AETHER_SURGE_BUFF = new HashMap<>();
    private static final Map<UUID, Integer> LIFESTEAL_ICD = new HashMap<>();
    private static final Map<UUID, Integer> GLACIAL_COUNTER_ICD = new HashMap<>();
    private static final Map<UUID, Boolean> ZEPHYR_JUMP_READY = new HashMap<>();
    private static final Map<UUID, Integer> MAGIC_KILL_COUNTER = new HashMap<>();

    private interface ArtifactTask {
        boolean tick();
    }

    public static boolean hasAetherSurgeBuff(UUID playerId) {
        return AETHER_SURGE_BUFF.containsKey(playerId);
    }

    // -------------------------------------------------------------------------
    // 1. КЛИНОК ЗВЁЗДНОГО РАССВЕТА: 3D-дуга звёздной плазмы (ПКМ)
    // -------------------------------------------------------------------------
    public static boolean castAstralSlash(ServerLevel level, ServerPlayer player, ItemStack stack, Item item) {
        if (!PlayerMagicManager.consumeRawMana(player, 22.0f)) {
            player.displayClientMessage(Component.literal("✦ Нужно 22 Маны для Звёздной Дуги!").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        player.getCooldowns().addCooldown(item, 70);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 origin = player.getEyePosition().add(look.scale(1.1)).add(0, -0.15, 0);
        Vec3 vel = look.scale(1.15);

        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.35f);
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.85f, 1.45f);

        PENDING_TASKS.add(new AstralSlashTask(level, player.getUUID(), origin, vel));
        PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y, origin.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_ASTRAL_SLASH, origin.x, origin.y, origin.z, vel.x, vel.y, vel.z, 1.25f));
        return true;
    }

    // -------------------------------------------------------------------------
    // 2. ХРОНО-КУБ ЭФИРА: Сброс всех КД + Купол Замедления Времени (ПКМ)
    // -------------------------------------------------------------------------
    public static boolean castChronoRewind(ServerLevel level, ServerPlayer player, Item item) {
        if (!PlayerMagicManager.consumeRawMana(player, 45.0f)) {
            player.displayClientMessage(Component.literal("✦ Нужно 45 Маны для Обращения Времени!").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        player.getCooldowns().addCooldown(item, 360); // 18 сек
        PlayerMagicManager.resetAllCooldowns(player);
        PlayerMagicManager.restoreMana(player, 40.0f);

        Vec3 center = player.position();
        level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.25f, 1.65f);
        level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.65f, 1.55f);

        player.displayClientMessage(Component.literal("✦ ОБРАЩЕНИЕ ВРЕМЕНИ! Все перезарядки сброшены!").withStyle(ChatFormatting.AQUA), true);

        PENDING_TASKS.add(new ChronoDomeTask(level, player.getUUID(), center));
        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_CHRONO_DOME, center.x, center.y, center.z, 0, 80, 0, 6.5f));
        return true;
    }

    // -------------------------------------------------------------------------
    // 3. КОЛЬЦО БЕСКОНЕЧНОГО ПОТОКА: Прилив Эфира (ПКМ)
    // -------------------------------------------------------------------------
    public static void castAetherSurge(ServerLevel level, ServerPlayer player, Item item) {
        player.getCooldowns().addCooldown(item, 280); // 14 сек
        WizardData wd = WizardProgressionManager.get(player);
        float maxMp = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        PlayerMagicManager.restoreMana(player, maxMp * 0.65f);
        AETHER_SURGE_BUFF.put(player.getUUID(), 100); // 5 сек +20% урона!

        Vec3 p = player.position();
        level.playSound(null, p.x, p.y + 1.0, p.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 1.45f);
        level.playSound(null, p.x, p.y + 1.0, p.z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85f, 1.55f);
        PacketDistributor.sendToPlayersNear(level, null, p.x, p.y + 0.9, p.z, 96.0,
                new VfxPayload(VfxPayload.TYPE_ELIXIR_HEAL, p.x, p.y + 0.9, p.z, 1, 1, 0, 1.45f));

        player.displayClientMessage(Component.literal("✦ Прилив Эфира! +65% Маны и +20% к урону магии (5с)")
                .withStyle(ChatFormatting.AQUA), true);
    }

    // -------------------------------------------------------------------------
    // 4. АМУЛЕТ КРОВАВОЙ ЛУНЫ: Жатва Луны (ПКМ)
    // -------------------------------------------------------------------------
    public static boolean castCrimsonHarvest(ServerLevel level, ServerPlayer player, Item item) {
        if (!PlayerMagicManager.consumeRawMana(player, 30.0f)) {
            player.displayClientMessage(Component.literal("✦ Нужно 30 Маны для Жатвы Луны!").withStyle(ChatFormatting.RED), true);
            return false;
        }
        player.getCooldowns().addCooldown(item, 300); // 15 сек
        Vec3 center = player.position().add(0, 0.9, 0);
        float mult = WizardProgressionManager.getEffectiveDamageMultiplier(player);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.95f, 0.85f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.15f, 0.85f);

        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_CRIMSON_SIPHON, center.x, center.y, center.z, 0, 1, 0, 7.2f));

        float totalHeal = 0.0f;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(7.2, 4.0, 7.2),
                ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
            if (e.position().distanceTo(player.position()) <= 7.4) {
                boolean wasAlive = e.isAlive();
                e.hurt(level.damageSources().indirectMagic(player, player), 8.5f * mult);
                WizardProgressionManager.grantCombatXp(player, "crimson_moon_amulet", e, wasAlive && !e.isAlive(), 2);
                totalHeal += 2.2f;
                Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_CRIMSON_SIPHON, ep.x, ep.y, ep.z, center.x, center.y, center.z, 0.55f));
            }
        }
        if (totalHeal > 0.0f) {
            player.heal(Math.min(12.0f, totalHeal));
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // 5. ВЕЧНЫЙ ЭЛИКСИР АРКАНЫ: Мгновенный глоток (ПКМ)
    // -------------------------------------------------------------------------
    public static void drinkEternalElixir(ServerLevel level, ServerPlayer player, Item item) {
        player.getCooldowns().addCooldown(item, 28); // 1.4с между глотками
        player.heal(8.0f);
        PlayerMagicManager.restoreMana(player, 50.0f);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, true));
        player.removeEffect(MobEffects.POISON);
        player.removeEffect(MobEffects.WITHER);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);

        Vec3 p = player.position();
        level.playSound(null, p.x, p.y + 1.0, p.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.45f);
        level.playSound(null, p.x, p.y + 1.0, p.z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.65f);
        PacketDistributor.sendToPlayersNear(level, null, p.x, p.y + 0.9, p.z, 96.0,
                new VfxPayload(VfxPayload.TYPE_ELIXIR_HEAL, p.x, p.y + 0.9, p.z, 0, 1, 0, 1.35f));
    }

    // -------------------------------------------------------------------------
    // 6. САПОГИ НЕБЕСНОГО ЗЕФИРА: Двойной Прыжок в воздухе!
    // -------------------------------------------------------------------------
    public static void tryZephyrDoubleJump(ServerPlayer player) {
        if (!ArcaneEquipmentHelper.hasZephyrBoots(player)) return;
        if (player.onGround() || player.getAbilities().flying) return;
        if (!ZEPHYR_JUMP_READY.getOrDefault(player.getUUID(), false)) return;

        ZEPHYR_JUMP_READY.put(player.getUUID(), false);
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize();

        Vec3 cur = player.getDeltaMovement();
        player.setDeltaMovement(cur.x * 0.65 + flat.x * 0.42, 0.68, cur.z * 0.65 + flat.z * 0.42);
        player.fallDistance = 0.0f;
        player.hurtMarked = true;

        ServerLevel level = player.serverLevel();
        Vec3 p = player.position();
        level.playSound(null, p.x, p.y, p.z, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.0f, 1.35f);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.65f);
        PacketDistributor.sendToPlayersNear(level, null, p.x, p.y + 0.1, p.z, 96.0,
                new VfxPayload(VfxPayload.TYPE_ZEPHYR_JUMP, p.x, p.y + 0.1, p.z, 0, 1, 0, 1.35f));
    }

    // -------------------------------------------------------------------------
    // 7. ПОСОХ ПРИЗМАТИЧЕСКОГО ГРОМА: Цепной разряд до 5 врагов (ПКМ)
    // -------------------------------------------------------------------------
    public static boolean castPrismaticChain(ServerLevel level, ServerPlayer player, Item item) {
        if (!PlayerMagicManager.consumeRawMana(player, 18.0f)) {
            player.displayClientMessage(Component.literal("✦ Нужно 18 Маны для Призматического Разряда!").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        player.getCooldowns().addCooldown(item, 44); // 2.2 сек

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 origin = eye.add(look.scale(1.2)).add(0, -0.1, 0);
        Vec3 end = eye.add(look.scale(18.0));

        // Ищем первую цель вдоль луча взгляда
        LivingEntity first = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2.8),
                ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
            Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double proj = toE.dot(look);
            if (proj < 0.8 || proj > 18.5) continue;
            double perp = e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(eye.add(look.scale(proj)));
            if (perp <= 2.4 + e.getBbWidth() * 0.5) {
                double sc = perp * 3.0 + proj * 0.12;
                if (sc < bestScore) { bestScore = sc; first = e; }
            }
        }

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.55f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 1.65f);

        if (first == null) {
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 missEnd = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : end;
            PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y, origin.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_PRISMATIC_ARC, origin.x, origin.y, origin.z, missEnd.x, missEnd.y, missEnd.z, 1.0f));
            return true;
        }

        float mult = WizardProgressionManager.getEffectiveDamageMultiplier(player);
        Set<UUID> chained = new HashSet<>();
        LivingEntity cur = first;
        Vec3 fromPos = origin;

        for (int bounce = 0; bounce < 5 && cur != null; bounce++) {
            chained.add(cur.getUUID());
            Vec3 toPos = cur.position().add(0, cur.getBbHeight() * 0.55, 0);

            PacketDistributor.sendToPlayersNear(level, null, toPos.x, toPos.y, toPos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_PRISMATIC_ARC, fromPos.x, fromPos.y, fromPos.z, toPos.x, toPos.y, toPos.z,
                            1.15f - bounce * 0.10f));

            boolean wasAlive = cur.isAlive();
            float dmg = (8.8f - bounce * 0.9f) * mult;
            cur.hurt(level.damageSources().lightningBolt(), dmg);
            WizardProgressionManager.grantCombatXp(player, "prismatic_staff", cur, wasAlive && !cur.isAlive(), bounce > 0 ? 2 : 1);

            fromPos = toPos;
            Vec3 searchCenter = cur.position();
            cur = level.getEntitiesOfClass(LivingEntity.class, new AABB(searchCenter, searchCenter).inflate(7.5, 4.5, 7.5),
                            e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && !chained.contains(e.getUUID()))
                    .stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(searchCenter)))
                    .orElse(null);
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // 8. ФОНАРЬ БЛУЖДАЮЩИХ ДУШ: Рой из 5 самонаводящихся душ (ПКМ)
    // -------------------------------------------------------------------------
    public static boolean castSoulSwarm(ServerLevel level, ServerPlayer player, Item item) {
        if (!PlayerMagicManager.consumeRawMana(player, 32.0f)) {
            player.displayClientMessage(Component.literal("✦ Нужно 32 Маны для Зова Блуждающих Огней!").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        player.getCooldowns().addCooldown(item, 240); // 12 сек

        Vec3 origin = player.position().add(0, 1.3, 0);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 1.35f);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.55f);

        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(16.5, 7.0, 16.5),
                        e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(origin)))
                .toList();

        for (int i = 0; i < 5; i++) {
            double ang = i * (Math.PI * 2.0 / 5.0);
            Vec3 start = origin.add(Math.cos(ang) * 1.1, 0.35 + (i % 2) * 0.3, Math.sin(ang) * 1.1);
            LivingEntity tgt = enemies.isEmpty() ? null : enemies.get(i % enemies.size());
            PENDING_TASKS.add(new SoulWispTask(level, player.getUUID(), start, tgt, 5 + i * 3));
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // EVENTS: FALL PROTECTION, MAGIC LIFESTEAL, ELIXIR KILL RECHARGE, PASSIVE TICK
    // -------------------------------------------------------------------------
    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            if (ArcaneEquipmentHelper.hasZephyrBoots(sp) || ArcaneEquipmentHelper.hasFullSolarSeraphSet(sp)) {
                event.setDamageMultiplier(0.0f);
                event.setDistance(0.0f);
            } else if (sp.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).is(ModItems.SERAPH_SABATONS.get())) {
                event.setDamageMultiplier(event.getDamageMultiplier() * 0.50f);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            float glacialRed = ArcaneEquipmentHelper.getGlacialDamageReduction(sp);
            if (glacialRed > 0.0f) {
                event.setAmount(event.getAmount() * (1.0f - glacialRed));
            }
            // Полный сет Ледникового Рыцаря (4/4): Морозная Контратака (замораживает напавшего на 1.8с раз в 5с)!
            if (ArcaneEquipmentHelper.hasFullGlacialKnightSet(sp)
                    && event.getSource().getEntity() instanceof LivingEntity attacker
                    && !attacker.getUUID().equals(sp.getUUID())
                    && !GLACIAL_COUNTER_ICD.containsKey(sp.getUUID())) {
                GLACIAL_COUNTER_ICD.put(sp.getUUID(), 100);
                FreezeManager.freezeEntity(sp.serverLevel(), attacker, 36);
                attacker.hurt(sp.serverLevel().damageSources().freeze(), 4.5f);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        // Пассивный 10% магический вампиризм Амулета Кровавой Луны!
        if (event.getNewDamage() <= 0.5f) return;
        if (event.getSource().getEntity() instanceof ServerPlayer sp
                && !event.getEntity().getUUID().equals(sp.getUUID())) {
            float stealRate = 0.0f;
            if (ArcaneEquipmentHelper.hasCrimsonAmulet(sp)) stealRate += 0.10f;
            if (ArcaneEquipmentHelper.hasFullAshenLichSet(sp)) stealRate += 0.08f;
            if (stealRate > 0.0f) {
                String msgId = event.getSource().getMsgId();
                boolean isMagic = msgId.contains("magic") || msgId.contains("freeze") || msgId.contains("lightning");
                if (isMagic && !LIFESTEAL_ICD.containsKey(sp.getUUID())) {
                    LIFESTEAL_ICD.put(sp.getUUID(), 6);
                    float heal = Math.min(4.5f, event.getNewDamage() * stealRate);
                    if (heal > 0.2f && sp.isAlive()) {
                        sp.heal(heal);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        // Каждые 2 убийства магией возвращают +1 заряд в Вечный Эликсир Арканы!
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            int count = MAGIC_KILL_COUNTER.merge(sp.getUUID(), 1, Integer::sum);
            if (count >= 2) {
                MAGIC_KILL_COUNTER.put(sp.getUUID(), 0);
                var inv = sp.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack st = inv.getItem(i);
                    if (st.is(ModItems.ETERNAL_ELIXIR.get())) {
                        int cur = EternalElixirItem.getCharges(st);
                        if (cur < EternalElixirItem.MAX_CHARGES) {
                            EternalElixirItem.setCharges(st, cur + 1);
                            break;
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Таймеры баффов и ICD
        tickMap(AETHER_SURGE_BUFF);
        tickMap(LIFESTEAL_ICD);
        tickMap(GLACIAL_COUNTER_ICD);

        // 2. Пассивные эффекты экипированных артефактов для всех игроков
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.isAlive()) continue;

            // 4/4 Владыка Пепла: иммунитет к Иссушению
            if (player.tickCount % 10 == 0 && ArcaneEquipmentHelper.hasFullAshenLichSet(player)) {
                if (player.hasEffect(MobEffects.WITHER)) player.removeEffect(MobEffects.WITHER);
            }
            // 4/4 Солнечный Серафим: парение в воздухе при удержании Shift + периодический щит Поглощения каждые 14с!
            if (ArcaneEquipmentHelper.hasFullSolarSeraphSet(player)) {
                if (!player.onGround() && player.isShiftKeyDown() && player.getDeltaMovement().y < -0.05) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, false, false));
                }
                if (player.tickCount % 280 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 260, 0, false, true));
                }
            }
            // 4/4 Астральный Звездочёт: постоянная Скорость I
            if (player.tickCount % 20 == 5 && ArcaneEquipmentHelper.hasFullAstralOracleSet(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, false, false));
            }
            // 4/4 Ледниковый Рыцарь: полный иммунитет к замерзанию и замедлению
            if (player.tickCount % 10 == 2 && ArcaneEquipmentHelper.hasFullGlacialKnightSet(player)) {
                if (player.getTicksFrozen() > 0) player.setTicksFrozen(0);
                if (player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }

            // Сапоги Небесного Зефира: восстановление Двойного Прыжка на земле + Скорость I
            if (ArcaneEquipmentHelper.hasZephyrBoots(player)) {
                if (player.onGround()) {
                    ZEPHYR_JUMP_READY.put(player.getUUID(), true);
                }
                if (player.tickCount % 20 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, false, false));
                }
            }

            // Фонарь Блуждающих Душ: каждые 50 тиков (2.5с) пассивный огонёк-хранитель подсвечивает и бьёт врага в 12 бл.!
            if (player.tickCount % 50 == 12 && ArcaneEquipmentHelper.hasSoulLantern(player)) {
                ServerLevel sl = player.serverLevel();
                Vec3 origin = player.position().add(0, 1.5, 0);
                LivingEntity threat = sl.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(12.5, 5.0, 12.5),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && e instanceof Enemy)
                        .stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(origin)))
                        .orElse(null);
                if (threat != null) {
                    threat.addEffect(new MobEffectInstance(MobEffects.GLOWING, 70, 0, false, false));
                    Vec3 tp = threat.position().add(0, threat.getBbHeight() * 0.55, 0);
                    sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55f, 1.75f);
                    PacketDistributor.sendToPlayersNear(sl, null, origin.x, origin.y, origin.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_SOUL_WISP_FLIGHT, origin.x, origin.y, origin.z, tp.x, tp.y, tp.z, 0.72f));
                    float mult = WizardProgressionManager.getEffectiveDamageMultiplier(player);
                    threat.hurt(sl.damageSources().indirectMagic(player, player), 4.2f * mult);
                }
            }
        }

        // 3. Активные задачи артефактов (CME-безопасная очередь)
        if (!PENDING_TASKS.isEmpty()) {
            TASKS.addAll(PENDING_TASKS);
            PENDING_TASKS.clear();
        }
        if (!TASKS.isEmpty()) {
            Iterator<ArtifactTask> it = TASKS.iterator();
            while (it.hasNext()) {
                if (!it.next().tick()) it.remove();
            }
        }
        if (!PENDING_TASKS.isEmpty()) {
            TASKS.addAll(PENDING_TASKS);
            PENDING_TASKS.clear();
        }
    }

    private static void tickMap(Map<UUID, Integer> map) {
        if (map.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> en = it.next();
            int left = en.getValue() - 1;
            if (left <= 0) it.remove();
            else en.setValue(left);
        }
    }

    // =========================================================================
    // ACTIVE ARTIFACT TASKS
    // =========================================================================

    private static class AstralSlashTask implements ArtifactTask {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        AstralSlashTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) return false;

            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.9, 1.3, 1.9),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    boolean wasAlive = e.isAlive();
                    e.hurt(caster != null ? level.damageSources().indirectMagic(caster, caster) : level.damageSources().magic(), 10.5f * mult);
                    Vec3 kb = vel.normalize();
                    e.setDeltaMovement(kb.x * 0.95, 0.34, kb.z * 0.95);
                    e.hurtMarked = true;
                    if (caster != null) {
                        WizardProgressionManager.grantCombatXp(caster, "astral_greatsword", e, wasAlive && !e.isAlive(), 2);
                    }
                }
            }
            pos = next;
            return age < 10;
        }
    }

    private static class ChronoDomeTask implements ArtifactTask {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 80;
        private static final double RADIUS = 6.5;

        ChronoDomeTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB box = new AABB(center, center).inflate(RADIUS, 5.5, RADIUS);
            // Враги внутри Хроно-Купола почти замирают во времени!
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(center) <= RADIUS) {
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.18));
                    e.hurtMarked = true;
                    if (age % 12 == 1) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 4, false, false));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 24, 1, false, false));
                    }
                }
            }
            // Вражеские снаряды внутри купола практически останавливаются в воздухе!
            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive())) {
                if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                proj.setDeltaMovement(proj.getDeltaMovement().scale(0.12));
                proj.hurtMarked = true;
            }
            return age < DURATION;
        }
    }

    private static class SoulWispTask implements ArtifactTask {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start;
        private final LivingEntity target;
        private int delayTicks;

        SoulWispTask(ServerLevel level, UUID casterId, Vec3 start, LivingEntity target, int delayTicks) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.target = target;
            this.delayTicks = delayTicks;
        }

        @Override
        public boolean tick() {
            delayTicks--;
            if (delayTicks > 0) return true;

            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            LivingEntity prey = (target != null && target.isAlive()) ? target :
                    level.getEntitiesOfClass(LivingEntity.class, new AABB(start, start).inflate(16.0, 6.0, 16.0),
                                    e -> e.isAlive() && !e.getUUID().equals(casterId))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(start)))
                            .orElse(null);

            if (prey == null) return false;
            Vec3 end = prey.position().add(0, prey.getBbHeight() * 0.55, 0);
            level.playSound(null, end.x, end.y, end.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.55f);
            PacketDistributor.sendToPlayersNear(level, null, end.x, end.y, end.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_SOUL_WISP_FLIGHT, start.x, start.y, start.z, end.x, end.y, end.z, 1.15f));

            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
            boolean wasAlive = prey.isAlive();
            prey.hurt(caster != null ? level.damageSources().indirectMagic(caster, caster) : level.damageSources().magic(), 7.2f * mult);
            if (caster != null && caster.isAlive()) {
                caster.heal(3.0f);
                WizardProgressionManager.grantCombatXp(caster, "soul_lantern_relic", prey, wasAlive && !prey.isAlive(), 2);
            }
            return false;
        }
    }
}
