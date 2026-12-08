package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.Spell;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Мгновенное переключение активного заклинания на Гримуаре (из Колеса, Колёсика мыши или Горячих клавиш).
 * Работает ВСЕГДА, даже если текущее заклинание находится на перезарядке!
 */
public record SelectSpellPayload(String spellId, int cycleDelta) implements CustomPacketPayload {

    public static final Type<SelectSpellPayload> TYPE = new Type<>(AetheriumMod.id("select_spell"));

    public static final StreamCodec<ByteBuf, SelectSpellPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectSpellPayload::spellId,
            ByteBufCodecs.VAR_INT, SelectSpellPayload::cycleDelta,
            SelectSpellPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectSpellPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof GrimoireItem)) {
                stack = player.getOffhandItem();
                if (!(stack.getItem() instanceof GrimoireItem)) return;
            }

            GrimoireData data = GrimoireItem.getData(stack);
            if (!data.isAwakened() || data.unlockedSpells().isEmpty()) return;

            GrimoireData updated = data;
            if (!msg.spellId.isEmpty()) {
                updated = data.selectSpell(msg.spellId);
            } else if (msg.cycleDelta != 0) {
                updated = data.cycleSpell(msg.cycleDelta);
            }

            if (!updated.selectedSpellId().equals(data.selectedSpellId())) {
                GrimoireItem.setData(stack, updated);
                Spell selected = updated.getSelectedSpell();
                if (selected != null) {
                    player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN,
                            SoundSource.PLAYERS, 0.75f, 1.32f);
                }
            }
        });
    }
}
