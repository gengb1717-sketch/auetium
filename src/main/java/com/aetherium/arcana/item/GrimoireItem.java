package com.aetherium.arcana.item;

import com.aetherium.arcana.client.ClientMagicState;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.PlayerMagicManager;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.SpellManager;
import com.aetherium.arcana.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class GrimoireItem extends Item {

    public GrimoireItem(Properties properties) {
        super(properties);
    }

    public static GrimoireData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.GRIMOIRE_DATA.get(), GrimoireData.EMPTY);
    }

    public static void setData(ItemStack stack, GrimoireData data) {
        stack.set(ModDataComponents.GRIMOIRE_DATA.get(), data);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getData(stack).isAwakened();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GrimoireData data = getData(stack);

        if (!data.isAwakened()) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("Поместите Гримуар в Алтарь Арканы, чтобы пробудить школу магии!")
                                .withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        // Shift + ПКМ ВСЕГДА переключает заклинание (даже если текущее на перезарядке!)
        if (player.isShiftKeyDown()) {
            if (data.unlockedSpells().size() > 1) {
                GrimoireData updated = data.cycleSpell(1);
                setData(stack, updated);
                Spell selected = updated.getSelectedSpell();
                if (level.isClientSide) {
                    ClientMagicState.triggerSwitchAnim(1);
                } else if (selected != null) {
                    ChatFormatting col = data.getSchool() == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE : (data.getSchool() == MagicSchool.GRAVITY ? ChatFormatting.LIGHT_PURPLE : (data.getSchool() == MagicSchool.SLIME ? ChatFormatting.GREEN : (data.getSchool() == MagicSchool.CLOUD ? ChatFormatting.WHITE : (data.getSchool() == MagicSchool.EARTH ? ChatFormatting.GOLD : (data.getSchool() == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.GOLD)))));
                    player.displayClientMessage(Component.literal("✦ " + selected.getDisplayName()
                            + " (" + selected.getManaCost() + " Маны)").withStyle(col), true);
                    level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                            SoundSource.PLAYERS, 0.85f, 1.28f);
                }
            } else if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("Откройте больше заклинаний в Алтаре Арканы")
                                .withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        Spell spell = data.getSelectedSpell();
        if (spell == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("Нет открытых заклинаний! Откройте их в Алтаре Арканы.")
                                .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        // Клиентская предпроверка для мгновенной визуальной реакции HUD
        if (level.isClientSide) {
            if (ClientMagicState.getCooldownTicks(spell) > 0) {
                ClientMagicState.triggerCooldownFailAnim();
                return InteractionResultHolder.fail(stack);
            }
            if (!player.isCreative() && ClientMagicState.getMana() < spell.getManaCost()) {
                ClientMagicState.triggerManaFailAnim();
                return InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.success(stack);
        }

        // Серверная проверка независимого КД и Маны
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            int remCd = PlayerMagicManager.getRemainingCooldown(serverPlayer, spell);
            if (remCd > 0) {
                String sec = String.format(Locale.ROOT, "%.1f", remCd / 20.0f);
                serverPlayer.displayClientMessage(
                        Component.literal("⏳ «" + spell.getDisplayName() + "» перезаряжается (" + sec + "с) — переключитесь на другое!")
                                .withStyle(ChatFormatting.GOLD), true);
                return InteractionResultHolder.fail(stack);
            }

            if (!PlayerMagicManager.hasEnoughMana(serverPlayer, spell)) {
                int curMp = (int) Math.floor(PlayerMagicManager.getMana(serverPlayer));
                serverPlayer.displayClientMessage(
                        Component.literal("✦ Недостаточно маны! Нужно " + spell.getManaCost() + " (есть " + curMp + ")")
                                .withStyle(ChatFormatting.AQUA), true);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.5f, 0.6f);
                return InteractionResultHolder.fail(stack);
            }

            PlayerMagicManager.consumeCastResources(serverPlayer, spell);
            SpellManager.castSpell(serverLevel, serverPlayer, spell);
        }

        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GrimoireData data = getData(stack);
        MagicSchool school = data.getSchool();

        if (!data.isAwakened()) {
            tooltip.add(Component.literal("Школа: Не пробуждена").withStyle(ChatFormatting.GRAY));
            if (data.rerollCount() > 0) {
                tooltip.add(Component.literal("Очищенный том (перекруток: " + data.rerollCount() + ")")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                tooltip.add(Component.literal("Новая крутка: " + data.getRollXpCost() + " ур. XP + "
                        + data.getRollDiamondCost() + " Алм.").withStyle(ChatFormatting.AQUA));
            } else {
                tooltip.add(Component.literal("Положите в Алтарь Арканы для 1-й бесплатной крутки")
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        } else {
            ChatFormatting schoolCol = school == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE : (school == MagicSchool.GRAVITY ? ChatFormatting.LIGHT_PURPLE : (school == MagicSchool.SLIME ? ChatFormatting.GREEN : (school == MagicSchool.CLOUD ? ChatFormatting.WHITE : (school == MagicSchool.EARTH ? ChatFormatting.GOLD : (school == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.GOLD)))));
            tooltip.add(Component.literal("Школа: " + school.getDisplayName() + " [" + school.getRarity().getLabel() + "]").withStyle(schoolCol));
            tooltip.add(Component.literal("Очки магии: " + data.points()).withStyle(ChatFormatting.AQUA));
            Spell active = data.getSelectedSpell();
            if (active != null) {
                tooltip.add(Component.literal("Активно: " + active.getDisplayName() + " (" + active.getManaCost() + " Маны)")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                tooltip.add(Component.literal("Заклинания не открыты").withStyle(ChatFormatting.RED));
            }
            tooltip.add(Component.literal("[ПКМ] Каст  |  [R] Колесо  |  [Shift+Колёсико] Сменить").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
