package com.aetherium.arcana.client;

import com.aetherium.arcana.magic.Spell;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Клиентское состояние Маны, независимых перезарядок всех заклинаний и плавных анимаций HUD.
 * Не содержит клиентских импортов Minecraft, поэтому безопасно вызывается из общего кода.
 */
public final class ClientMagicState {

    private static volatile float mana = 100.0f;
    private static volatile float maxMana = 100.0f;
    private static volatile float displayedMana = 100.0f;
    private static volatile float trailingMana = 100.0f;
    private static final Map<String, Float> COOLDOWNS = new ConcurrentHashMap<>();

    // Таймеры визуальных откликов и анимаций интерфейса
    private static volatile long lastSwitchTimeMs = 0L;
    private static volatile int lastSwitchDir = 1;
    private static volatile long lastManaFailTimeMs = 0L;
    private static volatile long lastCdFailTimeMs = 0L;

    public static void applyServerSync(float serverMana, float serverMaxMana, Map<String, Integer> serverCooldowns) {
        mana = serverMana;
        maxMana = Math.max(1.0f, serverMaxMana);
        COOLDOWNS.clear();
        for (Map.Entry<String, Integer> e : serverCooldowns.entrySet()) {
            if (e.getValue() > 0) {
                COOLDOWNS.put(e.getKey(), (float) e.getValue());
            }
        }
    }

    public static void clientTick(float regenPerSecond) {
        // Плавная локальная докрутка КД между серверными пакетами
        Iterator<Map.Entry<String, Float>> it = COOLDOWNS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Float> e = it.next();
            float next = e.getValue() - 1.0f;
            if (next <= 0.0f) {
                it.remove();
            } else {
                e.setValue(next);
            }
        }
        // Плавная интерполяция маны
        if (mana < maxMana) {
            mana = Math.min(maxMana, mana + (regenPerSecond / 20.0f) * 0.5f);
        }
    }

    public static void updateRenderSmoothing(float deltaSec) {
        float k = Math.min(1.0f, deltaSec * 14.0f);
        displayedMana += (mana - displayedMana) * k;

        // Медленный «шлейф» потраченной маны (как в лучших RPG)
        if (trailingMana < displayedMana) {
            trailingMana = displayedMana;
        } else {
            float trailK = Math.min(1.0f, deltaSec * 4.2f);
            trailingMana += (displayedMana - trailingMana) * trailK;
        }
    }

    public static float getMana() {
        return mana;
    }

    public static float getMaxMana() {
        return maxMana;
    }

    public static float getDisplayedMana() {
        return displayedMana;
    }

    public static float getTrailingMana() {
        return trailingMana;
    }

    public static float getCooldownTicks(Spell spell) {
        if (spell == null) return 0.0f;
        return COOLDOWNS.getOrDefault(spell.getId(), 0.0f);
    }

    public static float getCooldownPercent(Spell spell) {
        if (spell == null || spell.getCooldownTicks() <= 0) return 0.0f;
        return getCooldownPercent(spell, spell.getCooldownTicks());
    }

    public static float getCooldownPercent(Spell spell, int effectiveMaxTicks) {
        if (spell == null || effectiveMaxTicks <= 0) return 0.0f;
        float rem = getCooldownTicks(spell);
        return Math.max(0.0f, Math.min(1.0f, rem / (float) effectiveMaxTicks));
    }

    public static void triggerSwitchAnim(int dir) {
        lastSwitchTimeMs = System.currentTimeMillis();
        lastSwitchDir = dir >= 0 ? 1 : -1;
    }

    public static void triggerManaFailAnim() {
        lastManaFailTimeMs = System.currentTimeMillis();
    }

    public static void triggerCooldownFailAnim() {
        lastCdFailTimeMs = System.currentTimeMillis();
    }

    public static float getSwitchAnimProgress() {
        long elapsed = System.currentTimeMillis() - lastSwitchTimeMs;
        if (elapsed >= 240L) return 1.0f;
        return elapsed / 240.0f;
    }

    public static int getLastSwitchDir() {
        return lastSwitchDir;
    }

    public static float getManaFailFlash() {
        long elapsed = System.currentTimeMillis() - lastManaFailTimeMs;
        if (elapsed >= 450L) return 0.0f;
        return 1.0f - (elapsed / 450.0f);
    }

    public static float getCdFailFlash() {
        long elapsed = System.currentTimeMillis() - lastCdFailTimeMs;
        if (elapsed >= 400L) return 0.0f;
        return 1.0f - (elapsed / 400.0f);
    }
}
