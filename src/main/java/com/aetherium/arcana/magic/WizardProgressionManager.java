package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.WizardSyncPayload;
import com.aetherium.arcana.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class WizardProgressionManager {

    public static WizardData get(ServerPlayer player) {
        return player.getData(ModAttachments.WIZARD_DATA);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new WizardSyncPayload(get(player)));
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
            int pct = Math.round((after.getDamageMultiplier() - 1.0f) * 100.0f);
            player.sendSystemMessage(Component.literal("✦ Уровень Волшебника повышен: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Ур. " + after.level() + " (" + after.getRankTitle() + ")")
                            .withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" • Сила магии +" + pct + "%")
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
