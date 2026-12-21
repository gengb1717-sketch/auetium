package com.aetherium.arcana.block;

import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.menu.AwakeningAltarMenu;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public class AwakeningAltarBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_GRIMOIRE = 0;
    public static final int SLOT_RELIC = 1;
    public static final int AWAKEN_XP_COST = 15;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == SLOT_GRIMOIRE) return stack.getItem() instanceof GrimoireItem;
            if (slot == SLOT_RELIC) return isAwakeningRelic(stack);
            return false;
        }
        @Override public int getSlotLimit(int slot) { return 1; }
    };

    public AwakeningAltarBlockEntity(BlockPos pos, BlockState blockState) { super(ModBlockEntities.AWAKENING_ALTAR.get(), pos, blockState); }
    public static boolean isAwakeningRelic(ItemStack stack) { return stack.is(ModItems.SUN_DEITY_AMULET.get()) || stack.is(ModItems.FROST_HEART_RELIC.get()) || stack.is(ModItems.PHOENIX_FEATHER_RELIC.get()) || stack.is(ModItems.SINGULARITY_CORE_RELIC.get()); }
    @Nullable public static Item getRequiredRelicFor(MagicSchool school) { return school == MagicSchool.CLOUD ? ModItems.SUN_DEITY_AMULET.get() : (school == MagicSchool.ICE ? ModItems.FROST_HEART_RELIC.get() : (school == MagicSchool.FIRE ? ModItems.PHOENIX_FEATHER_RELIC.get() : (school == MagicSchool.GRAVITY ? ModItems.SINGULARITY_CORE_RELIC.get() : null))); }
    public ItemStackHandler getInventory() { return inventory; }
    public ItemStack getGrimoire() { return inventory.getStackInSlot(SLOT_GRIMOIRE); }
    public ItemStack getRelic() { return inventory.getStackInSlot(SLOT_RELIC); }
    public void syncToClient() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.saveAdditional(tag, registries); tag.put("Inventory", inventory.serializeNBT(registries)); }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.loadAdditional(tag, registries); if (tag.contains("Inventory")) inventory.deserializeNBT(registries, tag.getCompound("Inventory")); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Nullable @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public Component getDisplayName() { return Component.translatable("block.aetherium.awakening_altar"); }
    @Nullable @Override public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) { return new AwakeningAltarMenu(containerId, playerInventory, this); }
}
