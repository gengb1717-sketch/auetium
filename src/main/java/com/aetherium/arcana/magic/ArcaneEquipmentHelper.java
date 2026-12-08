package com.aetherium.arcana.magic;

import com.aetherium.arcana.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * Рассчитывает магические бонусы экипировки Aetherium Arcana:
 * - Шляпа Волшебника (голова): +30 макс. Маны, +20% реген Маны, -10% КД заклинаний.
 * - Плащ Архимага (грудь): +55 макс. Маны, +30% реген Маны, +15% урон магии, -12% расход Маны.
 * - Полный комплект (Шляпа + Плащ): дополнительно -10% КД и +8% урон магии!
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

    public static boolean hasFullArchmageSet(Player player) {
        return hasWizardHat(player) && hasArchmageCloak(player);
    }

    public static float getBonusMaxMana(Player player) {
        float bonus = 0.0f;
        if (hasWizardHat(player)) bonus += HAT_BONUS_MANA;
        if (hasArchmageCloak(player)) bonus += CLOAK_BONUS_MANA;
        return bonus;
    }

    public static float getEffectiveMaxMana(Player player, WizardData wd) {
        return wd.getMaxMana() + getBonusMaxMana(player);
    }

    public static float getEffectiveManaRegen(Player player, WizardData wd) {
        float mult = 1.0f;
        if (hasWizardHat(player)) mult += HAT_REGEN_BONUS;
        if (hasArchmageCloak(player)) mult += CLOAK_REGEN_BONUS;
        return wd.getManaRegenPerSecond() * mult;
    }

    public static float getEffectiveDamageMultiplier(Player player, WizardData wd) {
        float mult = wd.getDamageMultiplier();
        if (hasArchmageCloak(player)) mult += CLOAK_DAMAGE_BONUS;
        if (hasFullArchmageSet(player)) mult += SET_EXTRA_DAMAGE;
        return mult;
    }

    public static int getEffectiveManaCost(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = hasArchmageCloak(player) ? (1.0f - CLOAK_MANA_COST_REDUCTION) : 1.0f;
        return Math.max(1, Math.round(spell.getManaCost() * mult));
    }

    public static int getEffectiveCooldownTicks(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = 1.0f;
        if (hasWizardHat(player)) mult -= HAT_CDR_BONUS;
        if (hasFullArchmageSet(player)) mult -= SET_EXTRA_CDR;
        return Math.max(6, Math.round(spell.getCooldownTicks() * Math.max(0.5f, mult)));
    }
}
