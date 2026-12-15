package com.aetherium.arcana.item;

import com.aetherium.arcana.magic.RuneManager;
import com.aetherium.arcana.magic.SealedSoulData;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Алмаз Заточения (D&D Imprisonment):
 * - Хранит запечатанного игрока (в Измерении Заточения) или моба (в NBT).
 * - В 3D-виде в руке сквозь полупрозрачный гранёный алмаз виден силуэт заточенной души!
 * - [Shift + ПКМ] разбивает печать и освобождает узника прямо перед владельцем алмаза.
 */
public class SealingDiamondItem extends Item {

    public SealingDiamondItem(Properties properties) {
        super(properties);
    }

    public static SealedSoulData getSoulData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SEALED_SOUL_DATA.get(), SealedSoulData.EMPTY);
    }

    public static void setSoulData(ItemStack stack, SealedSoulData data) {
        stack.set(ModDataComponents.SEALED_SOUL_DATA.get(), data);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getSoulData(stack).hasPrisoner();
    }

    @Override
    public Component getName(ItemStack stack) {
        SealedSoulData data = getSoulData(stack);
        if (data.hasPrisoner()) {
            return Component.literal("Алмаз Заточения [" + data.targetName() + "]").withStyle(ChatFormatting.AQUA);
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        SealedSoulData data = getSoulData(stack);

        if (!data.hasPrisoner()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("✦ Этот Алмаз Заточения пуст.").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.displayClientMessage(
                        Component.literal("✦ Внутри заточен: " + data.targetName() + " • Нажмите [Shift + ПКМ], чтобы освободить!")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            Vec3 flat = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 releasePos = sp.position().add(flat.scale(2.4)).add(0, 0.2, 0);

            if (data.isPlayer()) {
                try {
                    UUID pid = UUID.fromString(data.targetUuid());
                    ServerPlayer prisoner = sl.getServer().getPlayerList().getPlayer(pid);
                    if (prisoner == null) {
                        sp.displayClientMessage(
                                Component.literal("✦ Узник «" + data.targetName() + "» сейчас не в сети — дождитесь его входа!")
                                        .withStyle(ChatFormatting.YELLOW), true);
                        return InteractionResultHolder.fail(stack);
                    }
                    RuneManager.releaseImprisonedPlayer(prisoner, sl, releasePos);
                } catch (IllegalArgumentException ex) {
                    return InteractionResultHolder.fail(stack);
                }
            } else {
                ResourceLocation typeKey = ResourceLocation.tryParse(data.entityTypeId());
                if (typeKey != null) {
                    Optional<EntityType<?>> optType = BuiltInRegistries.ENTITY_TYPE.getOptional(typeKey);
                    if (optType.isPresent()) {
                        Entity restored = optType.get().create(sl);
                        if (restored != null) {
                            CompoundTag tagCopy = data.entityTag().copy();
                            tagCopy.remove("UUID");
                            restored.load(tagCopy);
                            restored.moveTo(releasePos.x, releasePos.y, releasePos.z, sp.getYRot() + 180.0f, 0.0f);
                            sl.addFreshEntity(restored);
                        }
                    }
                }
            }

            sl.playSound(null, releasePos.x, releasePos.y + 0.8, releasePos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.55f, 0.95f);
            sl.playSound(null, releasePos.x, releasePos.y + 0.8, releasePos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.70f, 1.45f);
            PacketDistributor.sendToPlayersNear(sl, null, releasePos.x, releasePos.y + 0.9, releasePos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, releasePos.x, releasePos.y + 0.9, releasePos.z, 0, 1, 0, 2.2f));
            PacketDistributor.sendToPlayersNear(sl, null, releasePos.x, releasePos.y + 0.9, releasePos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_RUNE_BURST, releasePos.x, releasePos.y + 0.9, releasePos.z, 1, 1, 0, 2.6f));

            sp.sendSystemMessage(Component.literal("✦ Печать разбита! Узник «" + data.targetName() + "» освобождён!")
                    .withStyle(ChatFormatting.GREEN));

            if (!sp.isCreative()) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SealedSoulData data = getSoulData(stack);
        tooltip.add(Component.literal("✦ Древний Артефакт Заточения [Школа Рун]").withStyle(ChatFormatting.GREEN));
        if (data.hasPrisoner()) {
            tooltip.add(Component.literal(" • Заточена душа: " + data.targetName()
                    + (data.isPlayer() ? " [Игрок]" : " [Существо]")).withStyle(ChatFormatting.AQUA));
            if (!data.casterName().isEmpty()) {
                tooltip.add(Component.literal(" • Запечатал: " + data.casterName()).withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.literal(" • [Shift + ПКМ]: Разбить алмаз и освободить узника!").withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.literal(" • Пустой кристалл заточения").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
