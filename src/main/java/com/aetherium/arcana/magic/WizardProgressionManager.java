package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.WizardSyncPayload;
import com.aetherium.arcana.registry.ModAttachments;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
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

    public static boolean unlockSecretSchool(ServerPlayer player, MagicSchool school) {
        if (school == null || !school.isSecret()) return false;
        WizardData before = get(player);
        if (before.hasUnlockedSecret(school)) return false;

        WizardData after = before.withUnlockedSecret(school);
        player.setData(ModAttachments.WIZARD_DATA, after);
        sync(player);

        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0f, 1.15f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN,
                SoundSource.PLAYERS, 0.7f, 1.35f);

        ChatFormatting col = school == MagicSchool.RUNES ? ChatFormatting.GREEN : (school == MagicSchool.TIME ? ChatFormatting.YELLOW : ChatFormatting.GOLD);
        player.sendSystemMessage(Component.literal("✦ ТАЙНОЕ ЗНАНИЕ ОТКРЫТО! ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(school.getDisplayName()).withStyle(col))
                .append(Component.literal(" теперь может выпасть в Алтаре Арканы!").withStyle(ChatFormatting.YELLOW)));
        return true;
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
            int essenceReward = 0;
            for (int lvl = before.level() + 1; lvl <= after.level(); lvl++) {
                essenceReward += (lvl >= 10) ? 2 : 1;
            }
            if (essenceReward > 0) {
                ItemStack reward = new ItemStack(ModItems.AETHER_ESSENCE.get(), essenceReward);
                if (!player.getInventory().add(reward)) {
                    player.drop(reward, false);
                }
            }
            int pct = Math.round((ArcaneEquipmentHelper.getEffectiveDamageMultiplier(player, after) - 1.0f) * 100.0f);
            int maxMp = Math.round(ArcaneEquipmentHelper.getEffectiveMaxMana(player, after));
            player.sendSystemMessage(Component.literal("✦ Уровень Волшебника повышен: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Ур. " + after.level() + " (" + after.getRankTitle() + ")")
                            .withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(" • Сила +" + pct + "% • Мана " + maxMp + " • +" + essenceReward + " Эссенции")
                            .withStyle(ChatFormatting.YELLOW)));
        }
    }

    @SubscribeEvent
    public static void onBossOrGolemKilled(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        ServerPlayer killer = null;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            killer = sp;
        } else if (victim.getKillCredit() instanceof ServerPlayer sp) {
            killer = sp;
        }
        if (killer == null) return;

        // 1. Убийство Железного Голема -> открывает Тайную Школу Големостроения!
        if (victim instanceof IronGolem) {
            unlockSecretSchool(killer, MagicSchool.GOLEM);
        }
        // 2. Убийство Визера или Вардена -> открывает Тайную Школу Рун!
        if (victim instanceof WitherBoss || victim instanceof Warden) {
            unlockSecretSchool(killer, MagicSchool.RUNES);
        }
        // 3. Убийство Древнего Стража или Дракона Края -> открывает Тайную Школу Времени!
        if (victim instanceof ElderGuardian || victim instanceof EnderDragon) {
            unlockSecretSchool(killer, MagicSchool.TIME);
        }

        // 4. Дроп Эфирной Эссенции с враждебных мобов и боссов (основа прокачки без ванильного XP!)
        int essenceDrop = 0;
        if (victim instanceof WitherBoss || victim instanceof EnderDragon || victim instanceof Warden || victim instanceof ElderGuardian) {
            essenceDrop = 8 + victim.getRandom().nextInt(7);
        } else if (victim instanceof Monster) {
            if (victim.getMaxHealth() >= 40.0f) {
                essenceDrop = 2 + victim.getRandom().nextInt(3);
            } else if (victim.getRandom().nextFloat() < 0.22f) {
                essenceDrop = 1;
            }
        }
        if (essenceDrop > 0) {
            victim.spawnAtLocation(new ItemStack(ModItems.AETHER_ESSENCE.get(), essenceDrop));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }
}
