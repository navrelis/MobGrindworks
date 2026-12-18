package com.navrelis.obscurasmobgrinder.machine;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.stream.IntStream;

/**
 * Block entity with an item inventory (saved under {@code Items}) and a menu.
 * By default every side reaches every slot: insert what {@link #canPlaceItem} allows, extract anything.
 */
public abstract class MachineBlockEntity extends SyncedBlockEntity
		implements WorldlyContainer, ExtendedScreenHandlerFactory<BlockPos> {
	private final NonNullList<ItemStack> items;

	protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
		super(type, pos, state);
		items = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	/** Per-slot filter. */
	public abstract boolean accepts(int slot, ItemStack stack);

	/** Per-slot limit for insertion; stacks already above it stay. */
	public int slotLimit(int slot) {
		return 64;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return accepts(slot, stack) && getItem(slot).getCount() < slotLimit(slot);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return IntStream.range(0, getContainerSize()).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	public int getContainerSize() {
		return items.size();
	}

	@Override
	public boolean isEmpty() {
		return items.stream().allMatch(ItemStack::isEmpty);
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = ContainerHelper.removeItem(items, slot, amount);

		if (!removed.isEmpty()) {
			setChanged();
		}

		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		setChanged();
	}

	@Override
	public void clearContent() {
		items.clear();
		setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		return Container.stillValidBlockEntity(this, player);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items, true, registries);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);

		// Client updates carry no Items and must not clear the inventory.
		if (tag.contains("Items", Tag.TAG_LIST)) {
			items.clear();
			ContainerHelper.loadAllItems(tag, items, registries);
		}
	}

	@Override
	public Component getDisplayName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}
}
