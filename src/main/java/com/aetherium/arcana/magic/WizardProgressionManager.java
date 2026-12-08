package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.WizardSyncPayload;
import com.aetherium.arcana.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class WizardProgressionManager {

    public static WizardData get(ServerPlayer player) {
        return player.getData(ModAttachments.WIZARD_DATA);
    }

    public static float getEffectiveDamageMultiplier(ServerPlayer player) {
        if (player == null) return 1.0f;
        return ArcaneEquipmentHelper.getEffectiveDamageMultiplier(player, get(player));
    }

    public static void setBoundSchool(ServerPlayer player, MagicSchool school) {
        WizardData before = get(player);
        WizardData after = before.withBoundSchool(school);
        player.setData(ModAttachments.WIZARD_DATA, after);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new WizardSyncPayload(get(player)));
    }

    public static void recordCastOnly(ServerPlayer player) {
        WizardData before = get(player);
        WizardData after = before.addExperience(0, true);
        player.setData(ModAttachments.WIZARD_DATA, after);
    }

    public static void grantCombatXp(ServerPlayer player, String spellId, LivingEntity target, boolean killed, int extraComboXp) {
        float mult = PlayerMagicManager.computeComboXpMultiplier(player, spellId);
        int base = 5;
        if (killed) {
            base += (target.getMaxHealth() >= 45.0f) ? 75 : 30;
        }
        int total = Math.max(2, Math.round(base * mult) + extraComboXp);
        grantXp(player, total, false);
    }

    public static void grantXp(ServerPlayer player, int amount, boolean countCast) {
        if (amount <= 0 && !countCast) return;
        WizardData before = get(player);
        WizardData after = before.addExperience(amount, countCast);
        player.setData(ModAttachments.WIZARD_DATA, after);
        PacketDistributor.sendToPlayer(player, new WizardSyncPayload(after));

        if (after.level() > before.level()) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, 0.85f, 1.25f);
            PlayerMagicManager.refillFull(player);
            int pct = Math.round((ArcaneEquipmentHelper.getEffectiveDamageMultiplier(player, after) - 1.0f) * 100.0f);
            int maxMp = Math.round(ArcaneEquipmentHelper.getEffectiveMaxMana(player, after));
            player.sendSystemMessage(Component.literal("✦ Уровень Волшебника повышен: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Ур. " + after.level() + " (" + after.getRankTitle() + ")")
                            .withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" • Сила +" + pct + "% • Мана " + maxMp)
                            .withStyle(ChatFormatting.YELLOW)));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sync(sp);
        }
    }
}
