package com.aetherium.arcana.item;

import com.aetherium.arcana.client.ClientMagicState;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
import com.aetherium.arcana.magic.CloudManager;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.PlayerMagicManager;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.SpellManager;
import com.aetherium.arcana.magic.CosmosSpells;
import com.aetherium.arcana.magic.TimeSpells;
import com.aetherium.arcana.magic.WizardData;
import com.aetherium.arcana.magic.WizardProgressionManager;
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

    /**
     * Анти-абуз бесплатной перекрутки через крафт новых Гримуаров:
     * если игрок уже пробуждал свою школу ранее, каждый новый скрафченный Гримуар
     * сразу получает ту же закреплённую школу (+1 стартовое очко).
     */
    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            GrimoireData data = getData(stack);
            if (!data.isAwakened()) {
                WizardData wData = WizardProgressionManager.get(sp);
                if (wData.hasBoundSchool()) {
                    MagicSchool bound = wData.getBoundSchool();
                    setData(stack, data.awaken(bound, 1));
                    sp.displayClientMessage(
                            Component.literal("✦ Новый Гримуар настроился на вашу школу: " + bound.getDisplayName()
                                            + " (сменить школу можно через «✖ Сброс» в Алтаре)")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }
        }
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

        if (player.isShiftKeyDown()) {
            if (data.unlockedSpells().size() > 1) {
                GrimoireData updated = data.cycleSpell(1);
                setData(stack, updated);
                Spell selected = updated.getSelectedSpell();
                if (level.isClientSide) {
                    ClientMagicState.triggerSwitchAnim(1);
                } else if (selected != null) {
                    int effCost = ArcaneEquipmentHelper.getEffectiveManaCost(player, selected);
                    ChatFormatting col = data.getSchool() == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE : ((data.getSchool() == MagicSchool.GRAVITY || data.getSchool() == MagicSchool.GRAVITY_AWAKENED) ? ChatFormatting.LIGHT_PURPLE : (data.getSchool() == MagicSchool.RUNES ? ChatFormatting.GREEN : (data.getSchool() == MagicSchool.TIME ? ChatFormatting.YELLOW : (data.getSchool() == MagicSchool.GOLEM ? ChatFormatting.GOLD : (data.getSchool() == MagicSchool.STARS ? ChatFormatting.YELLOW : (data.getSchool() == MagicSchool.SLIME ? ChatFormatting.GREEN : (data.getSchool() == MagicSchool.DEATH ? ChatFormatting.GRAY : (data.getSchool() == MagicSchool.ILLUSION ? ChatFormatting.LIGHT_PURPLE : (data.getSchool() == MagicSchool.LIGHTNING ? ChatFormatting.AQUA : ((data.getSchool() == MagicSchool.CLOUD || data.getSchool() == MagicSchool.CLOUD_AWAKENED) ? ChatFormatting.WHITE : (data.getSchool() == MagicSchool.EARTH ? ChatFormatting.GOLD : ((data.getSchool() == MagicSchool.ICE || data.getSchool() == MagicSchool.ICE_AWAKENED) ? ChatFormatting.AQUA : ChatFormatting.GOLD))))))))))));
                    player.displayClientMessage(Component.literal("✦ " + selected.getDisplayName()
                            + " (" + effCost + " Маны)").withStyle(col), true);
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

        // Приоритет 1: если игрок держит в руке схваченную гигантскую молнию -> ПКМ мгновенно метает её (0 Маны, без КД)!
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (CloudManager.isHoldingLightning(sp)) {
                SpellManager.launchThrownGiantLightning(sl, sp);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
            if (CloudManager.hasCatchableBolt(sp.getUUID()) && data.getSelectedSpell() == Spell.AWAKENED_THUNDERHEAD) {
                if (CloudManager.tryCatchDescendingLightning(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Если у игрока уже расцвёл Ледяной Лотос -> повторный ПКМ мгновенно захлопывает его для взрыва (0 Маны, без КД)!
            if (data.getSelectedSpell() == Spell.AWAKENED_ICEBERG_DROP) {
                if (SpellManager.trySnapFrostLotus(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Если активна «Печать Огненной Лисы» -> повторный ПКМ мгновенно меняет связанных врагов местами и взрывает печать (0 MP)!
            if (data.getSelectedSpell() == Spell.AWAKENED_FOX_DASH) {
                if (SpellManager.tryTriggerKitsuneSwap(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Если открыты первые «Врата Пекла» -> второй ПКМ бесплатно ставит Врата II (0 MP, без КД)!
            if (data.getSelectedSpell() == Spell.AWAKENED_SOLAR_FLARES) {
                if (SpellManager.tryPlaceSecondInfernoGate(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Если у плеча парит «Сердце Вулкана» -> повторный ПКМ метает глыбу вперёд (0 MP, без КД)!
            if (data.getSelectedSpell() == Spell.AWAKENED_EARTH_ERUPTION) {
                if (SpellManager.tryLaunchMoltenBoulder(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Если игрок летит в «Полёте Феникса» -> повторный ПКМ запускает пронзающий рывок-стрелу (0 MP, без КД)!
            if (data.getSelectedSpell() == Spell.AWAKENED_PHOENIX_REBIRTH) {
                if (SpellManager.tryTriggerPhoenixSwoop(sl, sp)) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Повторные [ПКМ] (0 MP, без КД) Тайной Школы Времени
            if (data.getSelectedSpell() != null && data.getSelectedSpell().getSchool() == MagicSchool.TIME) {
                if (TimeSpells.tryHandleRecast(sl, sp, data.getSelectedSpell())) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
            // Повторные [ПКМ] (0 MP, без КД) Пробуждённой Школы Гравитации (Первозданный Космос)
            if (data.getSelectedSpell() != null && data.getSelectedSpell().getSchool() == MagicSchool.GRAVITY_AWAKENED) {
                if (CosmosSpells.tryHandleRecast(sl, sp, data.getSelectedSpell())) {
                    return InteractionResultHolder.sidedSuccess(stack, false);
                }
            }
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

        int effManaCost = ArcaneEquipmentHelper.getEffectiveManaCost(player, spell);

        if (level.isClientSide) {
            if (ClientMagicState.getCooldownTicks(spell) > 0) {
                ClientMagicState.triggerCooldownFailAnim();
                return InteractionResultHolder.fail(stack);
            }
            if (!player.isCreative() && ClientMagicState.getMana() < effManaCost) {
                ClientMagicState.triggerManaFailAnim();
                return InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.success(stack);
        }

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
                        Component.literal("✦ Недостаточно маны! Нужно " + effManaCost + " (есть " + curMp + ")")
                                .withStyle(ChatFormatting.AQUA), true);
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(),
                        SoundSource.PLAYERS, 0.5f, 0.6f);
                return InteractionResultHolder.fail(stack);
            }

            PlayerMagicManager.consumeCastResources(serverPlayer, spell);
            if (spell.getSchool() == MagicSchool.TIME) {
                TimeSpells.castSpell(serverLevel, serverPlayer, spell);
            } else if (spell.getSchool() == MagicSchool.GRAVITY_AWAKENED) {
                CosmosSpells.castSpell(serverLevel, serverPlayer, spell);
            } else {
                SpellManager.castSpell(serverLevel, serverPlayer, spell);
            }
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
                tooltip.add(Component.literal("Новая крутка: " + GrimoireData.REROLL_ESSENCE_COST
                        + " Эссенции или " + GrimoireData.REROLL_DIAMOND_COST + " Алмаз").withStyle(ChatFormatting.AQUA));
            } else {
                tooltip.add(Component.literal("Положите в Алтарь Арканы для пробуждения школы")
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        } else {
            ChatFormatting schoolCol = school == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE : ((school == MagicSchool.GRAVITY || school == MagicSchool.GRAVITY_AWAKENED) ? ChatFormatting.LIGHT_PURPLE : (school == MagicSchool.RUNES ? ChatFormatting.GREEN : (school == MagicSchool.TIME ? ChatFormatting.YELLOW : (school == MagicSchool.GOLEM ? ChatFormatting.GOLD : (school == MagicSchool.STARS ? ChatFormatting.YELLOW : (school == MagicSchool.SLIME ? ChatFormatting.GREEN : (school == MagicSchool.DEATH ? ChatFormatting.GRAY : (school == MagicSchool.ILLUSION ? ChatFormatting.LIGHT_PURPLE : (school == MagicSchool.LIGHTNING ? ChatFormatting.AQUA : ((school == MagicSchool.CLOUD || school == MagicSchool.CLOUD_AWAKENED) ? ChatFormatting.WHITE : (school == MagicSchool.EARTH ? ChatFormatting.GOLD : ((school == MagicSchool.ICE || school == MagicSchool.ICE_AWAKENED) ? ChatFormatting.AQUA : ChatFormatting.GOLD))))))))))));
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
