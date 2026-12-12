package com.aetherium.arcana.menu;

import com.aetherium.arcana.block.ArcaneForgeBlockEntity;
import com.aetherium.arcana.registry.ModBlocks;
import com.aetherium.arcana.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ArcaneForgeMenu extends AbstractContainerMenu {

    public final ArcaneForgeBlockEntity blockEntity;
    private final Level level;

    public ArcaneForgeMenu(int containerId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(containerId, playerInv, getForge(playerInv, extraData.readBlockPos()));
    }

    private static ArcaneForgeBlockEntity getForge(Inventory playerInv, BlockPos pos) {
        if (playerInv.player.level().getBlockEntity(pos) instanceof ArcaneForgeBlockEntity forge) {
            return forge;
        }
        throw new IllegalStateException("ArcaneForgeBlockEntity not found at " + pos);
    }

    public ArcaneForgeMenu(int containerId, Inventory playerInv, ArcaneForgeBlockEntity blockEntity) {
        super(ModMenus.ARCANE_FORGE.get(), containerId);
        this.blockEntity = blockEntity;
        this.level = playerInv.player.level();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()), player, ModBlocks.ARCANE_FORGE.get());
    }
}
