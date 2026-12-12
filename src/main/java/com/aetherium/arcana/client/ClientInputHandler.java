package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.network.ArtifactActionPayload;
import com.aetherium.arcana.network.SelectSpellPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Удобное и мгновенное переключение заклинаний (работает даже во время перезарядки!):
 * - [R] — открыть анимированное Радиальное Колесо Заклинаний
 * - [Shift + Колёсико мыши] или [Alt + Колёсико мыши] — быстрое пролистывание без смены слота хотбара
 * - [V] / [C] — следующее / предыдущее заклинание
 * - [Shift + ПКМ] — классическое быстрое переключение
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientInputHandler {

    private static boolean wasJumpDown = false;
    private static boolean airJumpAvailable = false;

    public static ItemStack findHeldGrimoire(Player player) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof GrimoireItem) return main;
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof GrimoireItem) return off;
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (!mc.isPaused()) {
            ClientMagicState.clientTick(ArcaneEquipmentHelper.getEffectiveManaRegen(mc.player, ClientWizardState.get()));
        }

        if (mc.screen != null) {
            wasJumpDown = false;
            return;
        }

        // Двойной прыжок в воздухе в Сапогах Небесного Зефира!
        boolean jumpNow = mc.options.keyJump.isDown();
        if (mc.player.onGround()) {
            airJumpAvailable = true;
        } else if (jumpNow && !wasJumpDown && airJumpAvailable
                && !mc.player.getAbilities().flying
                && ArcaneEquipmentHelper.hasZephyrBoots(mc.player)) {
            airJumpAvailable = false;
            PacketDistributor.sendToServer(new ArtifactActionPayload(ArtifactActionPayload.ACTION_ZEPHYR_DOUBLE_JUMP));
        }
        wasJumpDown = jumpNow;

        ItemStack grimoire = findHeldGrimoire(mc.player);
        if (grimoire.isEmpty()) {
            // Сбрасываем накопленные клики, если Гримуар не в руках
            while (ModKeybinds.SPELL_WHEEL.consumeClick()) {}
            while (ModKeybinds.NEXT_SPELL.consumeClick()) {}
            while (ModKeybinds.PREV_SPELL.consumeClick()) {}
            return;
        }

        GrimoireData data = GrimoireItem.getData(grimoire);
        if (!data.isAwakened() || data.unlockedSpells().isEmpty()) {
            while (ModKeybinds.SPELL_WHEEL.consumeClick()) {}
            while (ModKeybinds.NEXT_SPELL.consumeClick()) {}
            while (ModKeybinds.PREV_SPELL.consumeClick()) {}
            return;
        }

        // Открытие Радиального Колеса по [R]
        if (ModKeybinds.SPELL_WHEEL.consumeClick()) {
            mc.setScreen(new SpellWheelScreen(grimoire));
            return;
        }

        // Быстрая смена по [V] / [C]
        if (ModKeybinds.NEXT_SPELL.consumeClick() && data.unlockedSpells().size() > 1) {
            ClientMagicState.triggerSwitchAnim(1);
            PacketDistributor.sendToServer(new SelectSpellPayload("", 1));
        }
        if (ModKeybinds.PREV_SPELL.consumeClick() && data.unlockedSpells().size() > 1) {
            ClientMagicState.triggerSwitchAnim(-1);
            PacketDistributor.sendToServer(new SelectSpellPayload("", -1));
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!Screen.hasShiftDown() && !Screen.hasAltDown()) return;

        ItemStack grimoire = findHeldGrimoire(mc.player);
        if (grimoire.isEmpty()) return;

        GrimoireData data = GrimoireItem.getData(grimoire);
        if (!data.isAwakened() || data.unlockedSpells().size() <= 1) return;

        double deltaY = event.getScrollDeltaY();
        if (Math.abs(deltaY) < 0.01) return;

        int dir = deltaY > 0 ? -1 : 1;
        ClientMagicState.triggerSwitchAnim(dir);
        PacketDistributor.sendToServer(new SelectSpellPayload("", dir));
        event.setCanceled(true);
    }
}
