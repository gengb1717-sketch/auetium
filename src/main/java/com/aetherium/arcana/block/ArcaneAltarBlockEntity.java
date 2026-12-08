package com.aetherium.arcana.block;

import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.registry.ModBlockEntities;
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
        return stack.is(Items.AMETHYST_SHARD)
                || stack.is(Items.BLAZE_POWDER)
                || stack.is(Items.LAPIS_LAZULI)
                || stack.is(Items.DIAMOND);
    }

    public static int getCatalystXpCost(ItemStack stack) {
        if (stack.is(Items.DIAMOND)) return 5;
        return 3;
    }

    public static int getCatalystPointsYield(ItemStack stack) {
        if (stack.is(Items.DIAMOND)) return 3;
        return 1;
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
