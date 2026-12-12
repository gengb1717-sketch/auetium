package com.aetherium.arcana.magic;

import com.aetherium.arcana.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Центральный расчёт бонусов всей экипировки и артефактов Aetherium Arcana:
 * - Шляпа Волшебника (голова): +30 макс. Маны, +20% реген, -10% КД
 * - Плащ Архимага (грудь): +55 макс. Маны, +30% реген, +15% урон, -12% расход Маны
 * - Комплект Шляпа + Плащ: дополнительно -10% КД и +8% урона
 * - Сапоги Небесного Зефира (ноги): +15 макс. Маны, иммунитет к падению, Двойной Прыжок
 * - Кольцо Бесконечного Потока (хотбар / левая рука): +40 макс. Маны, +25% реген, -10% расход Маны
 * - Посох Призматического Грома (в любой руке): +18% урон магии, +15% реген Маны
 * - Хроно-Куб Эфира (хотбар / левая рука): ускоряет тик КД на +20%
 * - Амулет Кровавой Луны (хотбар / левая рука): 10% магический вампиризм
 * - Фонарь Блуждающих Душ (хотбар / левая рука): 2 пассивных 3D-огонька-хранителя
 */
public final class ArcaneEquipmentHelper {

    public static final float HAT_BONUS_MANA = 30.0f;
    public static final float HAT_REGEN_BONUS = 0.20f;
    public static final float HAT_CDR_BONUS = 0.10f;

    public static final float CLOAK_BONUS_MANA = 55.0f;
    public static final float CLOAK_REGEN_BONUS = 0.30f;
    public static final float CLOAK_DAMAGE_BONUS = 0.15f;
    public static final float CLOAK_MANA_COST_REDUCTION = 0.12f;

    public static final float SET_EXTRA_CDR = 0.10f;
    public static final float SET_EXTRA_DAMAGE = 0.08f;

    private ArcaneEquipmentHelper() {}

    public static boolean hasWizardHat(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WIZARD_HAT.get());
    }

    public static boolean hasArchmageCloak(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARCHMAGE_CLOAK.get());
    }

    public static boolean hasZephyrBoots(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ZEPHYR_BOOTS.get());
    }

    public static boolean hasFullArchmageSet(Player player) {
        return hasWizardHat(player) && hasArchmageCloak(player);
    }

    public static boolean hasInHands(Player player, Item item) {
        if (player == null) return false;
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }

    public static boolean hasInHotbarOrOffhand(Player player, Item item) {
        if (player == null) return false;
        if (player.getOffhandItem().is(item)) return true;
        var inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.is(item)) return true;
        }
        return false;
    }

    public static boolean hasRingOfAether(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.RING_OF_AETHER.get());
    }

    public static boolean hasChronoCube(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.CHRONO_CUBE.get());
    }

    public static boolean hasCrimsonAmulet(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.CRIMSON_MOON_AMULET.get());
    }

    public static boolean hasPrismaticStaff(Player player) {
        return hasInHands(player, ModItems.PRISMATIC_STAFF.get());
    }

    public static boolean hasSoulLantern(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.SOUL_LANTERN_RELIC.get());
    }

    public static float getBonusMaxMana(Player player) {
        float bonus = 0.0f;
        if (hasWizardHat(player)) bonus += HAT_BONUS_MANA;
        if (hasArchmageCloak(player)) bonus += CLOAK_BONUS_MANA;
        if (hasZephyrBoots(player)) bonus += 15.0f;
        if (hasRingOfAether(player)) bonus += 40.0f;
        return bonus;
    }

    public static float getEffectiveMaxMana(Player player, WizardData wd) {
        return wd.getMaxMana() + getBonusMaxMana(player);
    }

    public static float getEffectiveManaRegen(Player player, WizardData wd) {
        float mult = 1.0f;
        if (hasWizardHat(player)) mult += HAT_REGEN_BONUS;
        if (hasArchmageCloak(player)) mult += CLOAK_REGEN_BONUS;
        if (hasRingOfAether(player)) mult += 0.25f;
        if (hasPrismaticStaff(player)) mult += 0.15f;
        if (player != null && RuneManager.isOvercharged(player.getUUID())) mult *= 2.2f;
        return wd.getManaRegenPerSecond() * mult;
    }

    public static float getEffectiveDamageMultiplier(Player player, WizardData wd) {
        float mult = wd.getDamageMultiplier();
        if (hasArchmageCloak(player)) mult += CLOAK_DAMAGE_BONUS;
        if (hasFullArchmageSet(player)) mult += SET_EXTRA_DAMAGE;
        if (hasPrismaticStaff(player)) mult += 0.18f;
        if (player != null && ArtifactManager.hasAetherSurgeBuff(player.getUUID())) {
            mult += 0.20f;
        }
        if (player != null && RuneManager.isOvercharged(player.getUUID())) {
            mult += 0.35f;
        }
        return mult;
    }

    public static int getEffectiveManaCost(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = 1.0f;
        if (hasArchmageCloak(player)) mult -= CLOAK_MANA_COST_REDUCTION;
        if (hasRingOfAether(player)) mult -= 0.10f;
        return Math.max(1, Math.round(spell.getManaCost() * Math.max(0.55f, mult)));
    }

    public static int getEffectiveCooldownTicks(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = 1.0f;
        if (hasWizardHat(player)) mult -= HAT_CDR_BONUS;
        if (hasFullArchmageSet(player)) mult -= SET_EXTRA_CDR;
        return Math.max(6, Math.round(spell.getCooldownTicks() * Math.max(0.50f, mult)));
    }
}
