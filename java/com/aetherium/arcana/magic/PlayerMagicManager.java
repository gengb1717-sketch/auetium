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
 * Управляет системой Маны и независимыми перезарядками каждого отдельного заклинания.
 * Игрок может свободно переключаться между заклинаниями и кастовать другие, пока одно в КД!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class PlayerMagicManager {

    private static final Map<UUID, RuntimeState> STATES = new HashMap<>();

    private static class RuntimeState {
        float mana;
        int regenPauseTicks = 0;
        int syncTimer = 0;
        final Map<String, Integer> cooldowns = new HashMap<>();
        String lastCombatSpellId = "";
        int sameSpellStreak = 0;

        RuntimeState(float startMana) {
            this.mana = startMana;
        }
    }

    private static RuntimeState getState(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        return STATES.computeIfAbsent(player.getUUID(), id -> new RuntimeState(wd.getMaxMana()));
    }

    public static float getMana(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        RuntimeState st = getState(player);
        if (st.mana > wd.getMaxMana()) st.mana = wd.getMaxMana();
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
        return getMana(player) >= spell.getManaCost();
    }

    public static void consumeCastResources(ServerPlayer player, Spell spell) {
        RuntimeState st = getState(player);
        if (!player.isCreative()) {
            st.mana = Math.max(0.0f, st.mana - spell.getManaCost());
            st.regenPauseTicks = 24; // 1.2 сек сниженного регена сразу после каста
        }
        // Независимая перезарядка ТОЛЬКО для этого конкретного заклинания!
        st.cooldowns.put(spell.getId(), spell.getCooldownTicks());
        sync(player);
    }

    /**
     * Вычисляет множитель боевого опыта:
     * - Разные заклинания подряд -> x1.45 бонус за комбо!
     * - Спам одного и того же заклинания -> штраф до x0.40.
     */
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
        RuntimeState st = getState(player);
        st.mana = Math.min(wd.getMaxMana(), st.mana + amount);
        st.regenPauseTicks = 0;
        sync(player);
    }

    public static void refillFull(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        RuntimeState st = getState(player);
        st.mana = wd.getMaxMana();
        st.regenPauseTicks = 0;
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        WizardData wd = WizardProgressionManager.get(player);
        RuntimeState st = getState(player);
        float maxMana = wd.getMaxMana();
        if (st.mana > maxMana) st.mana = maxMana;
        PacketDistributor.sendToPlayer(player, new MagicStateSyncPayload(st.mana, maxMana, new HashMap<>(st.cooldowns)));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            RuntimeState st = getState(player);
            WizardData wd = WizardProgressionManager.get(player);
            float maxMana = wd.getMaxMana();
            boolean changed = false;

            if (st.regenPauseTicks > 0) {
                st.regenPauseTicks--;
            }

            // Плавный реген маны каждый тик
            if (player.isCreative()) {
                if (st.mana < maxMana) {
                    st.mana = maxMana;
                    changed = true;
                }
            } else if (st.mana < maxMana) {
                float regenPerTick = wd.getManaRegenPerSecond() / 20.0f;
                if (st.regenPauseTicks > 0) {
                    regenPerTick *= 0.25f;
                }
                st.mana = Math.min(maxMana, st.mana + regenPerTick);
                changed = true;
            }

            // Тик независимых перезарядок каждого заклинания
            if (!st.cooldowns.isEmpty()) {
                Iterator<Map.Entry<String, Integer>> it = st.cooldowns.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<String, Integer> entry = it.next();
                    int left = entry.getValue() - 1;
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
