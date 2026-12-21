package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.MagicStateSyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Управляет системой Маны и независимыми перезарядками каждого отдельного заклинания,
 * с учётом бонусов экипировки (Шляпа Волшебника + Плащ Архимага).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class PlayerMagicManager {

    private static final Map<UUID, RuntimeState> STATES = new HashMap<>();

    private static class RuntimeState {
        float mana;
        float lastSyncedMaxMana;
        int regenPauseTicks = 0;
        int syncTimer = 0;
        final Map<String, Integer> cooldowns = new HashMap<>();
        String lastCombatSpellId = "";
        int sameSpellStreak = 0;

        RuntimeState(float startMana) {
            this.mana = startMana;
            this.lastSyncedMaxMana = startMana;
        }
    }

    private static RuntimeState getState(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        float maxMp = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        return STATES.computeIfAbsent(player.getUUID(), id -> new RuntimeState(maxMp));
    }

    public static float getMana(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        float maxMp = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        RuntimeState st = getState(player);
        if (st.mana > maxMp) st.mana = maxMp;
        return st.mana;
    }

    public static int getRemainingCooldown(ServerPlayer player, Spell spell) {
        return getState(player).cooldowns.getOrDefault(spell.getId(), 0);
    }

    public static boolean isOnCooldown(ServerPlayer player, Spell spell) {
        return getRemainingCooldown(player, spell) > 0;
    }

    public static boolean hasEnoughMana(ServerPlayer player, Spell spell) {
        if (player.isCreative()) return true;
        return getMana(player) >= ArcaneEquipmentHelper.getEffectiveManaCost(player, spell);
    }

    public static void consumeCastResources(ServerPlayer player, Spell spell) {
        RuntimeState st = getState(player);
        int effectiveCost = ArcaneEquipmentHelper.getEffectiveManaCost(player, spell);
        int effectiveCd = ArcaneEquipmentHelper.getEffectiveCooldownTicks(player, spell);
        if (!player.isCreative()) {
            float paid = effectiveCost;
        if (ArcaneEquipmentHelper.hasFullAstralOracleSet(player) && player.getRandom().nextFloat() < 0.22f) {
            paid = effectiveCost * 0.60f;
        }
        st.mana = Math.max(0.0f, st.mana - paid);
            st.regenPauseTicks = 24;
        }
        st.cooldowns.put(spell.getId(), effectiveCd);
        sync(player);
    }

    public static boolean consumeRawMana(ServerPlayer player, float cost) {
        if (player.isCreative()) return true;
        RuntimeState st = getState(player);
        if (st.mana < cost) return false;
        st.mana = Math.max(0.0f, st.mana - cost);
        st.regenPauseTicks = 18;
        sync(player);
        return true;
    }

    public static void resetAllCooldowns(ServerPlayer player) {
        RuntimeState st = getState(player);
        st.cooldowns.clear();
        sync(player);
    }

    public static void reduceOtherCooldowns(ServerPlayer player, String excludeSpellId, int ticks) {
        if (ticks <= 0) return;
        RuntimeState st = getState(player);
        if (st.cooldowns.isEmpty()) return;
        boolean changed = false;
        Iterator<Map.Entry<String, Integer>> it = st.cooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> entry = it.next();
            if (excludeSpellId != null && excludeSpellId.equals(entry.getKey())) continue;
            int left = entry.getValue() - ticks;
            if (left <= 0) it.remove();
            else entry.setValue(left);
            changed = true;
        }
        if (changed) sync(player);
    }

    public static float computeComboXpMultiplier(ServerPlayer player, String spellId) {
        RuntimeState st = getState(player);
        if (!spellId.equals(st.lastCombatSpellId)) {
            st.lastCombatSpellId = spellId;
            st.sameSpellStreak = 1;
            return 1.45f;
        }
        st.sameSpellStreak++;
        if (st.sameSpellStreak <= 3) return 1.0f;
        if (st.sameSpellStreak <= 6) return 0.70f;
        return 0.40f;
    }

    public static void restoreMana(ServerPlayer player, float amount) {
        if (amount <= 0.0f) return;
        WizardData wd = WizardProgressionManager.get(player);
        float maxMp = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        RuntimeState st = getState(player);
        st.mana = Math.min(maxMp, st.mana + amount);
        st.regenPauseTicks = 0;
        sync(player);
    }

    public static void refillFull(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        float maxMp = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        RuntimeState st = getState(player);
        st.mana = maxMp;
        st.regenPauseTicks = 0;
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        RuntimeState st = getState(player);
        float maxMana = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
        if (st.mana > maxMana) st.mana = maxMana;
        st.lastSyncedMaxMana = maxMana;
        PacketDistributor.sendToPlayer(player, new MagicStateSyncPayload(st.mana, maxMana, new HashMap<>(st.cooldowns)));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            RuntimeState st = getState(player);
            WizardData wd = WizardProgressionManager.get(player);
            float maxMana = ArcaneEquipmentHelper.getEffectiveMaxMana(player, wd);
            boolean changed = false;

            if (Math.abs(maxMana - st.lastSyncedMaxMana) > 0.01f) {
                if (st.mana > maxMana) st.mana = maxMana;
                changed = true;
            }

            if (st.regenPauseTicks > 0) {
                st.regenPauseTicks--;
            }

            if (player.isCreative()) {
                if (st.mana < maxMana) {
                    st.mana = maxMana;
                    changed = true;
                }
            } else if (st.mana < maxMana) {
                float regenPerTick = ArcaneEquipmentHelper.getEffectiveManaRegen(player, wd) / 20.0f;
                if (st.regenPauseTicks > 0) {
                    regenPerTick *= 0.25f;
                }
                st.mana = Math.min(maxMana, st.mana + regenPerTick);
                changed = true;
            }

            if (!st.cooldowns.isEmpty()) {
                int step = (ArcaneEquipmentHelper.hasChronoCube(player) && (player.tickCount % 5 == 0)) ? 2 : 1;
                Iterator<Map.Entry<String, Integer>> it = st.cooldowns.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<String, Integer> entry = it.next();
                    int left = entry.getValue() - step;
                    if (left <= 0) {
                        it.remove();
                    } else {
                        entry.setValue(left);
                    }
                }
                changed = true;
            }

            st.syncTimer++;
            if (changed && st.syncTimer >= 4) {
                st.syncTimer = 0;
                sync(player);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            refillFull(sp);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }
}
