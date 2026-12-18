package com.navrelis.obscurasmobgrinder.tank;

import com.navrelis.obscurasmobgrinder.machine.SyncedBlockEntity;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** One class for the three tanks; capacity is {@link FluidTankBlock#capacity()}. */
public class FluidTankBlockEntity extends SyncedBlockEntity {
	private static final String TANK = "tank";

	private final SingleFluidStorage storage;

	private FluidTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		storage = SingleFluidStorage.withFixedCapacity(((FluidTankBlock) state.getBlock()).capacity(), this::contentChanged);
	}

	public static FluidTankBlockEntity small(BlockPos pos, BlockState state) {
		return new FluidTankBlockEntity(GrindworksBlockEntities.SMALL_TANK, pos, state);
	}

	public static FluidTankBlockEntity large(BlockPos pos, BlockState state) {
		return new FluidTankBlockEntity(GrindworksBlockEntities.LARGE_TANK, pos, state);
	}

	public static FluidTankBlockEntity drain(BlockPos pos, BlockState state) {
		return new FluidTankBlockEntity(GrindworksBlockEntities.XP_DRAIN_TANK, pos, state);
	}

	public SingleFluidStorage storage() {
		return storage;
	}

	public FluidVariant variant() {
		return storage.variant;
	}

	/** In droplets. */
	public long amount() {
		return storage.amount;
	}

	/** In droplets. */
	public long capacity() {
		return storage.getCapacity();
	}

	private void contentChanged() {
		setChanged();
		sync();
	}

	private void clamp() {
		storage.amount = Math.min(storage.amount, capacity());
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		storage.readNbt(tag.getCompound(TANK), registries);
		clamp();
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		writeTank(tag, registries);
	}

	@Override
	protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
		writeTank(tag, registries);
	}

	private void writeTank(CompoundTag tag, HolderLookup.Provider registries) {
		CompoundTag tank = new CompoundTag();
		storage.writeNbt(tank, registries);
		tag.put(TANK, tank);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input) {
		super.applyImplicitComponents(input);
		TankContents contents = input.get(GrindworksComponents.TANK_CONTENTS);

		if (contents != null) {
			storage.variant = contents.fluid();
			storage.amount = contents.amount();
			clamp();
			contentChanged();
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		builder.set(GrindworksComponents.TANK_CONTENTS, new TankContents(storage.variant, storage.amount));
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		tag.remove(TANK);
	}
}
