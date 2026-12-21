package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardData;
import com.aetherium.arcana.magic.WizardProgressionManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Locale;

public record AltarActionPayload(BlockPos pos, int actionType, String payloadData) implements CustomPacketPayload {

    public static final int ACTION_ROLL_SCHOOL = 0;
    public static final int ACTION_INFUSE_POINTS = 1;
    public static final int ACTION_UNLOCK_SPELL = 2;
    public static final int ACTION_PURGE_SCHOOL = 3;

    public static final Type<AltarActionPayload> TYPE = new Type<>(AetheriumMod.id("altar_action"));

    public static final StreamCodec<ByteBuf, AltarActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AltarActionPayload::pos,
            ByteBufCodecs.VAR_INT, AltarActionPayload::actionType,
            ByteBufCodecs.STRING_UTF8, AltarActionPayload::payloadData,
            AltarActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static int ritualVfxFor(MagicSchool school) {
        return switch (school) {
            case ICE -> VfxPayload.TYPE_ALTAR_RITUAL_ICE;
            case ICE_AWAKENED -> VfxPayload.TYPE_ALTAR_RITUAL_ICE_AWAKENED;
            case FIRE_AWAKENED -> VfxPayload.TYPE_ALTAR_RITUAL_FIRE_AWAKENED;
            case GRAVITY_AWAKENED -> VfxPayload.TYPE_ALTAR_RITUAL_COSMOS;
            case SLIME -> VfxPayload.TYPE_ALTAR_RITUAL_SLIME;
            case GRAVITY -> VfxPayload.TYPE_ALTAR_RITUAL_GRAVITY;
            case ASH -> VfxPayload.TYPE_ALTAR_RITUAL_ASH;
            case CLOUD -> VfxPayload.TYPE_ALTAR_RITUAL_CLOUD;
            case CLOUD_AWAKENED -> VfxPayload.TYPE_ALTAR_RITUAL_CLOUD_AWAKENED;
            case EARTH -> VfxPayload.TYPE_ALTAR_RITUAL_EARTH;
            case VOID -> VfxPayload.TYPE_ALTAR_RITUAL_VOID;
            case STARS -> VfxPayload.TYPE_ALTAR_RITUAL_STARS;
            case RUNES -> VfxPayload.TYPE_ALTAR_RITUAL_RUNES;
            case TIME -> VfxPayload.TYPE_ALTAR_RITUAL_TIME;
            case GOLEM -> VfxPayload.TYPE_ALTAR_RITUAL_GOLEM;
            case LIGHTNING -> VfxPayload.TYPE_ALTAR_RITUAL_LIGHTNING;
            case ILLUSION -> VfxPayload.TYPE_ALTAR_RITUAL_ILLUSION;
            case DEATH -> VfxPayload.TYPE_ALTAR_RITUAL_DEATH;
            default -> VfxPayload.TYPE_ALTAR_RITUAL;
        };
    }

    private static ChatFormatting chatColorFor(MagicSchool school) {
        return switch (school) {
            case ICE, ICE_AWAKENED -> ChatFormatting.AQUA;
            case FIRE_AWAKENED -> ChatFormatting.GOLD;
            case SLIME -> ChatFormatting.GREEN;
            case GRAVITY, GRAVITY_AWAKENED -> ChatFormatting.LIGHT_PURPLE;
            case ASH -> ChatFormatting.GOLD;
            case CLOUD -> ChatFormatting.WHITE;
            case CLOUD_AWAKENED -> ChatFormatting.YELLOW;
            case EARTH -> ChatFormatting.GOLD;
            case VOID -> ChatFormatting.DARK_PURPLE;
            case STARS -> ChatFormatting.YELLOW;
            case RUNES -> ChatFormatting.GREEN;
            case TIME -> ChatFormatting.YELLOW;
            case GOLEM -> ChatFormatting.GOLD;
            case LIGHTNING -> ChatFormatting.AQUA;
            case ILLUSION -> ChatFormatting.LIGHT_PURPLE;
            case DEATH -> ChatFormatting.GRAY;
            default -> ChatFormatting.YELLOW;
        };
    }

    public static void handle(AltarActionPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5) > 64.0) return;

            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(msg.pos) instanceof ArcaneAltarBlockEntity altar)) return;

            ItemStack grimoire = altar.getGrimoire();
            if (grimoire.isEmpty() || !(grimoire.getItem() instanceof GrimoireItem)) return;

            GrimoireData data = GrimoireItem.getData(grimoire);
            double cx = msg.pos.getX() + 0.5;
            double cy = msg.pos.getY() + 1.15;
            double cz = msg.pos.getZ() + 0.5;

            switch (msg.actionType) {
                case ACTION_ROLL_SCHOOL -> {
                    if (data.isAwakened()) return;

                    boolean isPaidReroll = data.rerollCount() > 0;
                    int xpCost = data.getRollXpCost();
                    int diaCost = data.getRollDiamondCost();

                    if (isPaidReroll && !player.isCreative()) {
                        ItemStack catalyst = altar.getCatalyst();
                        if (!catalyst.is(Items.DIAMOND) || catalyst.getCount() < diaCost) {
                            player.displayClientMessage(
                                    Component.literal("Для повторной крутки нужно " + diaCost + " Алм. в слоте «Ресурс»!")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        if (player.experienceLevel < xpCost) {
                            player.displayClientMessage(
                                    Component.literal("Недостаточно опыта! Требуется " + xpCost + " ур.")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        player.giveExperienceLevels(-xpCost);
                        catalyst.shrink(diaCost);
                    }

                    WizardData wData = WizardProgressionManager.get(player);
                    MagicSchool rolled;
                    int bonusPoints;
                    boolean lockedToBoundSchool = false;

                    if (isPaidReroll) {
                        // Платная перекрутка после «✖ Сброс» — настоящий рандом + обновляем закреплённую школу игрока!
                        rolled = MagicSchool.rollRandom(level.random, wData);
                        bonusPoints = 0;
                        WizardProgressionManager.setBoundSchool(player, rolled);
                    } else if (wData.hasBoundSchool()) {
                        // Анти-абуз: бесплатная крутка на новом Гримуаре ВСЕГДА даёт уже закреплённую школу игрока!
                        rolled = wData.getBoundSchool();
                        bonusPoints = 1;
                        lockedToBoundSchool = true;
                    } else {
                        // Самое первое бесплатное пробуждение игрока: случайная школа навсегда закрепляется за магом!
                        rolled = MagicSchool.rollRandom(level.random, wData);
                        bonusPoints = 1;
                        WizardProgressionManager.setBoundSchool(player, rolled);
                        WizardProgressionManager.grantXp(player, 15, false);
                    }

                    GrimoireData updated = data.awaken(rolled, bonusPoints);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    level.playSound(null, msg.pos, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.85f,
                            rolled == MagicSchool.SLIME ? 1.45f : (rolled == MagicSchool.ICE ? 1.35f : 1.15f));
                    if (rolled == MagicSchool.VOID) {
                        level.playSound(null, msg.pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.85f, 0.72f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.25f);
                    } else if (rolled == MagicSchool.GRAVITY) {
                        level.playSound(null, msg.pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.7f, 1.35f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.15f);
                    } else if (rolled == MagicSchool.RUNES) {
                        level.playSound(null, msg.pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8f, 1.35f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.25f);
                    } else if (rolled == MagicSchool.TIME) {
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.4f, 0.72f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.35f);
                    } else if (rolled == MagicSchool.GOLEM) {
                        level.playSound(null, msg.pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.1f, 0.82f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0f, 1.15f);
                    } else if (rolled == MagicSchool.STARS) {
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.3f, 1.55f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.95f, 1.45f);
                    } else if (rolled == MagicSchool.SLIME) {
                        level.playSound(null, msg.pos, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.2f, 1.0f);
                        level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.9f, 1.35f);
                    } else if (rolled == MagicSchool.DEATH) {
                        level.playSound(null, msg.pos, SoundEvents.WITHER_SHOOT, SoundSource.BLOCKS, 1.1f, 0.72f);
                        level.playSound(null, msg.pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.65f, 0.65f);
                    } else if (rolled == MagicSchool.ILLUSION) {
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.3f, 1.55f);
                        level.playSound(null, msg.pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.85f, 1.45f);
                    } else if (rolled == MagicSchool.LIGHTNING) {
                        level.playSound(null, msg.pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 0.9f, 1.35f);
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 1.65f);
                    } else if (rolled == MagicSchool.CLOUD) {
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.1f, 1.35f);
                        level.playSound(null, msg.pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 0.65f, 1.45f);
                    } else if (rolled == MagicSchool.EARTH) {
                        level.playSound(null, msg.pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.85f, 0.72f);
                        level.playSound(null, msg.pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.2f, 0.65f);
                    } else if (rolled == MagicSchool.ICE) {
                        level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.2f);
                    } else {
                        level.playSound(null, msg.pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 0.8f);
                    }

                    String pct = String.format(Locale.ROOT, "%.0f%%", rolled.getDropChancePercent(wData));
                    if (lockedToBoundSchool) {
                        player.sendSystemMessage(Component.literal("✦ Гримуар настроился на вашу закреплённую школу: ")
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(Component.literal(rolled.getDisplayName()).withStyle(chatColorFor(rolled)))
                                .append(Component.literal(" (+1 очко • для смены используйте «✖ Сброс»)")
                                        .withStyle(ChatFormatting.GRAY)));
                    } else {
                        String bonusStr = bonusPoints > 0 ? " (+1 стартовое очко)" : " (перекрутка #" + data.rerollCount() + ")";
                        player.sendSystemMessage(Component.literal("✦ Гримуар пробудился! Выпала ")
                                .withStyle(ChatFormatting.GOLD)
                                .append(Component.literal(rolled.getDisplayName()).withStyle(chatColorFor(rolled)))
                                .append(Component.literal(" [" + rolled.getRarity().getLabel() + ", " + pct + "]" + bonusStr)
                                        .withStyle(ChatFormatting.GRAY)));
                    }

                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(ritualVfxFor(rolled), cx, cy, cz, 0, 1, 0, 1.6f));
                }

                case ACTION_PURGE_SCHOOL -> {
                    if (!data.isAwakened()) return;

                    if (!player.isCreative()) {
                        ItemStack catalyst = altar.getCatalyst();
                        if (!catalyst.is(Items.DIAMOND) || catalyst.getCount() < GrimoireData.PURGE_DIAMOND_COST) {
                            player.displayClientMessage(
                                    Component.literal("Для удаления школы нужен " + GrimoireData.PURGE_DIAMOND_COST + " Алмаз в слоте «Ресурс»!")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        if (player.experienceLevel < GrimoireData.PURGE_XP_COST) {
                            player.displayClientMessage(
                                    Component.literal("Недостаточно опыта! Для удаления нужно " + GrimoireData.PURGE_XP_COST + " ур.")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        player.giveExperienceLevels(-GrimoireData.PURGE_XP_COST);
                        catalyst.shrink(GrimoireData.PURGE_DIAMOND_COST);
                    }

                    MagicSchool oldSchool = data.getSchool();
                    GrimoireData purged = data.purgeSchool();
                    GrimoireItem.setData(grimoire, purged);
                    altar.syncToClient();

                    level.playSound(null, msg.pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0f, 0.85f);
                    level.playSound(null, msg.pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8f, 1.25f);

                    player.sendSystemMessage(Component.literal("✖ Школа «" + oldSchool.getDisplayName() + "» удалена из Гримуара. ")
                            .withStyle(ChatFormatting.LIGHT_PURPLE)
                            .append(Component.literal("Цена следующей крутки: " + purged.getRollXpCost()
                                    + " ур. XP + " + purged.getRollDiamondCost() + " Алм.")
                                    .withStyle(ChatFormatting.GRAY)));

                    int vfxType = switch (oldSchool) {
                        case ICE, ICE_AWAKENED -> VfxPayload.TYPE_FROST_SHATTER;
            case FIRE_AWAKENED -> VfxPayload.TYPE_SOLAR_IMPACT;
                        case SLIME -> VfxPayload.TYPE_SLIME_SPLASH;
                        case GRAVITY -> VfxPayload.TYPE_GRAV_SHOCKWAVE;
                        case GRAVITY_AWAKENED -> VfxPayload.TYPE_COSMOS_BURST;
                        case ASH -> VfxPayload.TYPE_ASH_BURST;
                        case CLOUD, CLOUD_AWAKENED -> VfxPayload.TYPE_CLOUD_IMPACT;
                        case EARTH -> VfxPayload.TYPE_EARTH_SEISMIC_BURST;
                        case VOID -> VfxPayload.TYPE_VOID_BURST;
                        case STARS -> VfxPayload.TYPE_STAR_BURST;
                        case RUNES -> VfxPayload.TYPE_RUNE_BURST;
                        case TIME -> VfxPayload.TYPE_TIME_BURST;
                        case GOLEM -> VfxPayload.TYPE_GOLEM_BURST;
                        case LIGHTNING -> VfxPayload.TYPE_LIGHTNING_BURST;
                        case ILLUSION -> VfxPayload.TYPE_ILLUSION_BURST;
                        case DEATH -> VfxPayload.TYPE_DEATH_BURST;
                        default -> VfxPayload.TYPE_ALTAR_RITUAL;
                    };
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(vfxType, cx, cy, cz, 0, 1, 0, 1.2f));
                }

                case ACTION_INFUSE_POINTS -> {
                    if (!data.isAwakened()) return;
                    ItemStack catalyst = altar.getCatalyst();
                    if (catalyst.isEmpty() || !ArcaneAltarBlockEntity.isCatalyst(catalyst)) return;

                    int itemCost = ArcaneAltarBlockEntity.getCatalystItemCost(catalyst, data);
                    int xpCost = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst, data);
                    int yield = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);

                    if (!player.isCreative()) {
                        if (catalyst.getCount() < itemCost) {
                            player.displayClientMessage(
                                    Component.literal("Недостаточно ресурса! Требуется " + itemCost + " шт.")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        if (player.experienceLevel < xpCost) {
                            player.displayClientMessage(
                                    Component.literal("Недостаточно опыта! Требуется " + xpCost + " ур.")
                                            .withStyle(ChatFormatting.RED), true);
                            return;
                        }
                        player.giveExperienceLevels(-xpCost);
                        catalyst.shrink(itemCost);
                    }

                    GrimoireData updated = data.addPoints(yield, true);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    level.playSound(null, msg.pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.2f);
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(ritualVfxFor(data.getSchool()), cx, cy, cz, 0, 1, 0, 1.0f));
                }

                case ACTION_UNLOCK_SPELL -> {
                    if (!data.isAwakened()) return;
                    Spell spell = Spell.byId(msg.payloadData);
                    if (spell == null || spell.getSchool() != data.getSchool()) return;
                    if (data.hasSpell(spell) || data.points() < spell.getCost()) return;

                    WizardData wData = WizardProgressionManager.get(player);
                    if (!player.isCreative() && wData.level() < spell.getRequiredWizardLevel()) {
                        player.displayClientMessage(
                                Component.literal("Нужен " + spell.getRequiredWizardLevel()
                                        + " ур. Волшебника! (Ваш уровень: " + wData.level() + ")")
                                        .withStyle(ChatFormatting.RED), true);
                        return;
                    }

                    GrimoireData updated = data.unlockSpell(spell);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    level.playSound(null, msg.pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.3f);
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(ritualVfxFor(data.getSchool()), cx, cy, cz, 0, 1, 0, 1.25f));
                }
            }
        });
    }
}
