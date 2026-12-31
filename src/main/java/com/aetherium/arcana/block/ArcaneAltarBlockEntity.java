package com.aetherium.arcana.block;

import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.registry.ModBlockEntities;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class ArcaneAltarBlockEntity extends BlockEntity implements MenuProvider {

    public static final int SLOT_GRIMOIRE = 0;
    public static final int SLOT_CATALYST = 1;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_GRIMOIRE) {
                return stack.getItem() instanceof GrimoireItem;
            }
            if (slot == SLOT_CATALYST) {
                return isCatalyst(stack);
            }
            return false;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_GRIMOIRE ? 1 : 64;
        }
    };

    public ArcaneAltarBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.ARCANE_ALTAR.get(), pos, blockState);
    }

    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(ModItems.AETHER_ESSENCE.get())
                || stack.is(Items.AMETHYST_SHARD)
                || stack.is(Items.BLAZE_POWDER)
                || stack.is(Items.LAPIS_LAZULI)
                || stack.is(Items.GLOWSTONE_DUST)
                || stack.is(Items.ENDER_PEARL)
                || stack.is(Items.EMERALD)
                || stack.is(Items.DIAMOND)
                || stack.is(Items.ECHO_SHARD)
                || stack.is(Items.NETHER_STAR);
    }

    /**
     * Фиксированная справедливая стоимость вливания (0 XP, цена НЕ растёт!):
     * - Эфирная Эссенция: 1 шт. -> +1 очко
     * - Лазурит / Аметист / Огн. порошок / Светопыль: 3 шт. -> +1 очко
     * - Жемчуг Края / Изумруд: 2 шт. -> +1 очко
     * - Алмаз: 1 шт. -> +2 очка
     * - Осколок эха: 1 шт. -> +4 очка
     * - Звезда Незера: 1 шт. -> +10 очков
     */
    public static int getCatalystPointsYield(ItemStack stack) {
        if (stack.is(Items.NETHER_STAR)) return 10;
        if (stack.is(Items.ECHO_SHARD)) return 4;
        if (stack.is(Items.DIAMOND)) return 2;
        return 1;
    }

    public static int getCatalystItemCost(ItemStack stack, GrimoireData data) {
        if (stack.is(ModItems.AETHER_ESSENCE.get()) || stack.is(Items.DIAMOND)
                || stack.is(Items.ECHO_SHARD) || stack.is(Items.NETHER_STAR)) {
            return 1;
        }
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.EMERALD)) {
            return 2;
        }
        return 3;
    }

    public static int getCatalystXpCost(ItemStack stack, GrimoireData data) {
        return 0;
    }

    public static int getAvailableBatches(ItemStack stack, GrimoireData data) {
        if (stack.isEmpty() || !isCatalyst(stack)) return 0;
        int cost = getCatalystItemCost(stack, data);
        return cost > 0 ? (stack.getCount() / cost) : 0;
    }

    public static boolean isRerollFuel(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ModItems.AETHER_ESSENCE.get()) || stack.is(Items.DIAMOND));
    }

    public static int getRerollFuelCost(ItemStack stack) {
        return stack.is(Items.DIAMOND) ? GrimoireData.REROLL_DIAMOND_COST : GrimoireData.REROLL_ESSENCE_COST;
    }

    public static boolean canAffordReroll(ItemStack stack) {
        return isRerollFuel(stack) && stack.getCount() >= getRerollFuelCost(stack);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public ItemStack getGrimoire() {
        return inventory.getStackInSlot(SLOT_GRIMOIRE);
    }

    public ItemStack getCatalyst() {
        return inventory.getStackInSlot(SLOT_CATALYST);
    }

    public void syncToClient() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.aetherium.arcane_altar");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ArcaneAltarMenu(containerId, playerInventory, this);
    }
}
