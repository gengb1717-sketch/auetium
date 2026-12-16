package com.aetherium.arcana.menu;

import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
import com.aetherium.arcana.registry.ModBlocks;
import com.aetherium.arcana.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.SlotItemHandler;

public class AwakeningAltarMenu extends AbstractContainerMenu {
    public final AwakeningAltarBlockEntity blockEntity;
    private final Level level;
    public AwakeningAltarMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) { this(containerId, playerInv, getAltar(playerInv, extraData.readBlockPos())); }
    private static AwakeningAltarBlockEntity getAltar(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof AwakeningAltarBlockEntity altar) return altar;
        throw new IllegalStateException("AwakeningAltarBlockEntity not found at " + pos);
    }
    public AwakeningAltarMenu(int containerId, Inventory playerInv, AwakeningAltarBlockEntity blockEntity) {
        super(ModMenus.AWAKENING_ALTAR.get(), containerId);
        this.blockEntity = blockEntity;
        this.level = playerInv.player.level();
        this.addSlot(new SlotItemHandler(blockEntity.getInventory(), AwakeningAltarBlockEntity.SLOT_GRIMOIRE, 36, 48));
        this.addSlot(new SlotItemHandler(blockEntity.getInventory(), AwakeningAltarBlockEntity.SLOT_RELIC, 36, 98));
        int invX = 76, invY = 148;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) this.addSlot(new Slot(playerInv, col + row * 9 + 9, invX + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(playerInv, col, invX + col * 18, invY + 58));
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < 2) { if (!this.moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY; }
            else { if (!this.moveItemStackTo(stack, 0, 2, false)) return ItemStack.EMPTY; }
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        }
        return copy;
    }
    @Override public boolean stillValid(Player player) { return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()), player, ModBlocks.AWAKENING_ALTAR.get()); }
}
