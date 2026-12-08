package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.AshStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Управляет уникальными механиками Школы Пепла:
 * 1. Тлеющая Метка (Cinder Mark): враги с меткой получают +25% входящего урона от любых атак
 *    и могут быть массово взорваны заклинанием «Детонация Углей».
 * 2. Восстание из Пепла (Ashen Rebirth): защищает мага на 8 сек — при получении смертельного урона
 *    отменяет гибель, лечит 60% ХП, даёт Поглощение III и взрывает пепельную сверхнову!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class AshManager {

    private static final Map<UUID, MarkEntry> MARKS = new HashMap<>();
    private static final Map<UUID, RebirthEntry> REBIRTHS = new HashMap<>();

    private static class MarkEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        MarkEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class RebirthEntry {
        final ServerLevel level;
        final ServerPlayer player;
        int ticksLeft;

        RebirthEntry(ServerLevel level, ServerPlayer player, int ticksLeft) {
            this.level = level;
            this.player = player;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean hasCinderMark(LivingEntity entity) {
        return MARKS.containsKey(entity.getUUID());
    }

    public static void applyCinderMark(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        MarkEntry cur = MARKS.get(entity.getUUID());
        if (cur != null) {
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            MARKS.put(entity.getUUID(), new MarkEntry(level, entity, durationTicks));
        }
        sync(level, entity);
    }

    public static boolean consumeCinderMark(ServerLevel level, LivingEntity entity) {
        MarkEntry removed = MARKS.remove(entity.getUUID());
        if (removed != null) {
            sync(level, entity);
            return true;
        }
        return false;
    }

    public static void activateRebirth(ServerLevel level, ServerPlayer player, int durationTicks) {
        REBIRTHS.put(player.getUUID(), new RebirthEntry(level, player, durationTicks));
        sync(level, player);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        MarkEntry m = MARKS.get(entity.getUUID());
        RebirthEntry r = REBIRTHS.get(entity.getUUID());
        int mTicks = m != null ? m.ticksLeft : 0;
        int rTicks = r != null ? r.ticksLeft : 0;
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new AshStatusSyncPayload(entity.getId(), mTicks, rTicks));
    }

    private static void triggerRebirthBurst(ServerLevel level, ServerPlayer player, boolean savedFromDeath) {
        Vec3 center = player.position().add(0, 0.9, 0);
        if (savedFromDeath) {
            player.setHealth(Math.max(4.0f, player.getMaxHealth() * 0.60f));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 2, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1, false, true));
            player.sendSystemMessage(Component.literal("✦ ВОССТАНИЕ ИЗ ПЕПЛА! Вы возродились в вихре углей!")
                    .withStyle(ChatFormatting.GOLD));
            level.playSound(null, center.x, center.y, center.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.9f);
        }
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 0.78f);
        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_ASH_BURST, center.x, center.y, center.z, 0, 1, 0, savedFromDeath ? 3.2f : 2.1f));

        float dmg = savedFromDeath ? 18.0f : 9.0f;
        float mult = WizardProgressionManager.getEffectiveDamageMultiplier(player);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(savedFromDeath ? 7.5 : 5.5),
                ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
            boolean wasAlive = e.isAlive();
            e.hurt(level.damageSources().indirectMagic(player, player), dmg * mult);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0, false, true));
            applyCinderMark(level, e, 120);
            Vec3 out = e.position().subtract(center);
            Vec3 horiz = new Vec3(out.x, 0, out.z);
            horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
            e.setDeltaMovement(horiz.x * 1.15, 0.50, horiz.z * 1.15);
            e.hurtMarked = true;
            WizardProgressionManager.grantCombatXp(player, "ashen_rebirth", e, wasAlive && !e.isAlive(), savedFromDeath ? 10 : 3);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();

        // 1. Тлеющая Метка: увеличивает ЛЮБОЙ входящий урон на +25%!
        if (MARKS.containsKey(entity.getUUID())) {
            event.setAmount(event.getAmount() * 1.25f);
        }

        // 2. Восстание из Пепла: перехватывает смертельный удар ДО гибели!
        if (entity instanceof ServerPlayer sp && REBIRTHS.containsKey(sp.getUUID())) {
            float incoming = event.getAmount();
            if (sp.getHealth() - incoming <= 1.0f) {
                RebirthEntry entry = REBIRTHS.remove(sp.getUUID());
                event.setCanceled(true);
                if (entry != null) {
                    sync(entry.level, sp);
                    triggerRebirthBurst(entry.level, sp, true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        // Запасной перехват на случай обхода IncomingDamage
        if (entity instanceof ServerPlayer sp && REBIRTHS.containsKey(sp.getUUID())) {
            RebirthEntry entry = REBIRTHS.remove(sp.getUUID());
            event.setCanceled(true);
            if (entry != null) {
                sync(entry.level, sp);
                triggerRebirthBurst(entry.level, sp, true);
            }
            return;
        }
        MarkEntry removed = MARKS.remove(entity.getUUID());
        if (removed != null) {
            sync(removed.level, entity);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!MARKS.isEmpty()) {
            Iterator<Map.Entry<UUID, MarkEntry>> it = MARKS.entrySet().iterator();
            while (it.hasNext()) {
                MarkEntry m = it.next().getValue();
                if (!m.entity.isAlive() || m.entity.isRemoved()) {
                    it.remove();
                    continue;
                }
                m.ticksLeft--;
                if (m.ticksLeft <= 0) {
                    it.remove();
                    sync(m.level, m.entity);
                } else if (m.ticksLeft % 20 == 0) {
                    sync(m.level, m.entity);
                }
            }
        }

        if (!REBIRTHS.isEmpty()) {
            List<RebirthEntry> expired = null;
            Iterator<Map.Entry<UUID, RebirthEntry>> rit = REBIRTHS.entrySet().iterator();
            while (rit.hasNext()) {
                RebirthEntry r = rit.next().getValue();
                if (!r.player.isAlive() || r.player.isRemoved()) {
                    rit.remove();
                    continue;
                }
                r.ticksLeft--;
                if (r.ticksLeft <= 0) {
                    rit.remove();
                    sync(r.level, r.player);
                    if (expired == null) expired = new ArrayList<>();
                    expired.add(r);
                } else if (r.ticksLeft % 20 == 0) {
                    sync(r.level, r.player);
                }
            }
            if (expired != null) {
                for (RebirthEntry r : expired) triggerRebirthBurst(r.level, r.player, false);
            }
        }
    }
}
