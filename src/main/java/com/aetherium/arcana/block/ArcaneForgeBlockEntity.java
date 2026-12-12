package com.aetherium.arcana.block;

import com.aetherium.arcana.magic.ArcaneForgeRecipes;
import com.aetherium.arcana.menu.ArcaneForgeMenu;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ArcaneForgeBlockEntity extends BlockEntity implements MenuProvider {

    private String lastForgedId = "chrono_cube";

    public ArcaneForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_FORGE.get(), pos, state);
    }

    public String getLastForgedId() {
        return lastForgedId;
    }

    public void setLastForgedId(String id) {
        this.lastForgedId = id != null ? id : "chrono_cube";
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public ItemStack getDisplayArtifact() {
        ArcaneForgeRecipes.ForgeRecipe rec = ArcaneForgeRecipes.byId(lastForgedId);
        return rec != null ? rec.createResult() : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("LastForged", lastForgedId);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LastForged")) {
            lastForgedId = tag.getString("LastForged");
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
        return Component.translatable("block.aetherium.arcane_forge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ArcaneForgeMenu(containerId, playerInventory, this);
    }
}
