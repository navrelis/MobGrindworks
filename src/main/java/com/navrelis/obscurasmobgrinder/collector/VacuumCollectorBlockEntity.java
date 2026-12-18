package com.navrelis.obscurasmobgrinder.collector;

import com.navrelis.obscurasmobgrinder.machine.MachineBlockEntity;
import com.navrelis.obscurasmobgrinder.machine.MachineButtons;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlock;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;


import java.util.Arrays;
import java.util.stream.IntStream;

public class VacuumCollectorBlockEntity extends MachineBlockEntity implements MachineButtons {
	/** Slot 0 holds the range upgrade, the rest buffer items. */
	public static final int SLOTS = 17;
	public static final int MAX_RANGE_UPGRADES = 6;
	public static final int FILTER_SLOTS = 9;
	public static final long TANK_CAPACITY = 16L * FluidConstants.BUCKET;
	private static final long FLUID_OUTPUT_PER_TICK = 100 * XpConstants.MB;

	private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
		@Override
		protected FluidVariant getBlankVariant() {
			return FluidVariant.blank();
		}

		@Override
		protected long getCapacity(FluidVariant variant) {
			return TANK_CAPACITY;
		}

		@Override
		protected boolean canInsert(FluidVariant variant) {
			return variant.isOf(GrindworksFluids.XP_FLUID);
		}

		@Override
		protected void onFinalCommit() {
			changed();
		}
	};

	/** In {@code Direction} order. */
	private final SideMode[] sideModes = new SideMode[6];
	private boolean showArea;
	/** Ghost entries of one item each: not part of this container, so never dropped or automated. */
	private final SimpleContainer filter = new SimpleContainer(FILTER_SLOTS);
	/** Whether the filter lists what to take rather than what to skip. */
	private boolean filterAllow;
	/** As stored (x, y, z); read it through {@link #offset()}. */
	private final int[] offset = new int[3];
	/** Count of slot 0, capped; on the client, where the slots stay empty, as sent by the server. */
	private int upgrades;

	public VacuumCollectorBlockEntity(BlockPos pos, BlockState state) {
		super(GrindworksBlockEntities.VACUUM_COLLECTOR, pos, state, SLOTS);
		filter.addListener(container -> setChanged());
		Arrays.fill(sideModes, SideMode.NONE);
	}

	public SingleVariantStorage<FluidVariant> tank() {
		return tank;
	}

	public FluidVariant tankVariant() {
		return tank.variant;
	}

	public long tankAmount() {
		return tank.amount;
	}

	public SideMode sideMode(Direction side) {
		return sideModes[side.ordinal()];
	}

	public boolean showArea() {
		return showArea;
	}

	public Container filter() {
		return filter;
	}

	public boolean filterAllow() {
		return filterAllow;
	}

	/** By item only; an empty filter takes everything. */
	private boolean passesFilter(ItemStack stack) {
		return filter.isEmpty() || filter.hasAnyMatching(entry -> entry.is(stack.getItem())) == filterAllow;
	}

	public int upgradeCount() {
		return upgrades;
	}

	/** The effective offset: the stored one, limited by the current upgrades. */
	public Vec3i offset() {
		return new Vec3i(offset(0), offset(1), offset(2));
	}

	private int offset(int axis) {
		return Math.clamp(offset[axis], -(4 + upgrades), 4 + upgrades);
	}

	/** Where items and orbs are collected. */
	public AABB collectionArea() {
		return new AABB(worldPosition).inflate(3 + upgrades).move(offset(0), offset(1), offset(2));
	}

	/** Comparator level: the higher of the XP tank's and the item buffer's, the upgrade slot not counted. */
	int analogSignal() {
		float filled = 0;

		for (int slot = 1; slot < SLOTS; slot++) {
			ItemStack stack = getItem(slot);
			filled += (float) stack.getCount() / getMaxStackSize(stack);
		}

		return Math.max(FluidTankBlock.fillSignal(tank.amount, TANK_CAPACITY), Mth.lerpDiscrete(filled / (SLOTS - 1), 0, 15));
	}

	public void cycleSide(Direction side) {
		sideModes[side.ordinal()] = sideMode(side).next();
		changed();
	}

	private void setShowArea(boolean show) {
		if (show == showArea) {
			return;
		}

		showArea = show;

		// The box decides at chunk section build time whether it is drawn from off screen.
		if (level != null && level.isClientSide) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
		}
	}

	private void moveArea(int axis, int step) {
		int value = offset(axis);

		if (step < 0 ? value >= -(3 + upgrades) : value <= 3 + upgrades) {
			offset[axis] = value + step;
			changed();
		}
	}

	private void changed() {
		setChanged();
		sync();
	}

	/** Every way of changing slot 0 (menu, shift-click, automation) ends up here. */
	@Override
	public void setChanged() {
		super.setChanged();

		// The client's slots stay empty; there only the synced count is right.
		if (level != null && level.isClientSide) {
			return;
		}

		int count = Math.min(getItem(0).getCount(), MAX_RANGE_UPGRADES);

		if (count != upgrades) {
			upgrades = count;
			sync();
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		writeSettings(tag, registries);
		ListTag entries = new ListTag();

		for (int i = 0; i < FILTER_SLOTS; i++) {
			entries.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(filter.getItem(i).getItem()).toString()));
		}

		tag.put("filter", entries);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input) {
		super.applyImplicitComponents(input);
		TankContents contents = input.get(GrindworksComponents.TANK_CONTENTS);

		if (contents != null) {
			tank.variant = contents.fluid();
			tank.amount = Math.min(contents.amount(), TANK_CAPACITY);
			changed();
		}
	}

	/** Left off an empty collector, so that it stacks with crafted ones. */
	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);

		if (tank.amount > 0) {
			builder.set(GrindworksComponents.TANK_CONTENTS, new TankContents(tank.variant, tank.amount));
		}
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag) {
		tag.remove("tank");
	}

	@Override
	protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
		writeSettings(tag, registries);
		tag.putInt("upgrades", upgrades);
	}

	private void writeSettings(CompoundTag tag, HolderLookup.Provider registries) {
		byte[] modes = new byte[sideModes.length];

		for (int i = 0; i < modes.length; i++) {
			modes[i] = sideModes[i].id();
		}

		tag.putByteArray("side_modes", modes);
		tag.putBoolean("show_area", showArea);
		tag.putIntArray("offset", offset.clone());
		tag.putBoolean("filter_allow", filterAllow);

		CompoundTag tankTag = new CompoundTag();
		SingleVariantStorage.writeNbt(tank, FluidVariant.CODEC, tankTag, registries);
		tag.put("tank", tankTag);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);

		byte[] modes = tag.getByteArray("side_modes");

		for (Direction side : Direction.values()) {
			int i = side.ordinal();
			sideModes[i] = SideMode.byId(i < modes.length ? modes[i] : 0);
		}

		int[] stored = tag.getIntArray("offset");

		for (int i = 0; i < offset.length; i++) {
			offset[i] = i < stored.length ? stored[i] : 0;
		}

		SingleVariantStorage.readNbt(tank, FluidVariant.CODEC, FluidVariant::blank, tag.getCompound("tank"), registries);

		// Before upgrades: setting an entry recounts them from slot 0.
		filterAllow = tag.getBoolean("filter_allow");
		ListTag entries = tag.getList("filter", Tag.TAG_STRING);

		for (int i = 0; i < FILTER_SLOTS; i++) {
			ResourceLocation id = ResourceLocation.tryParse(entries.getString(i));
			// Unknown ids come out of the registry as air.
			Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
			filter.setItem(i, new ItemStack(item));
		}

		upgrades = tag.contains("Items", Tag.TAG_LIST)
				? Math.min(getItem(0).getCount(), MAX_RANGE_UPGRADES)
				: tag.getInt("upgrades");

		setShowArea(tag.getBoolean("show_area"));
	}

	public static boolean isAllowed(int slot, ItemStack stack) {
		return slot != 0 || stack.is(GrindworksItems.COLLECTOR_RANGE_UPGRADE);
	}

	@Override
	public boolean accepts(int slot, ItemStack stack) {
		return isAllowed(slot, stack);
	}

	@Override
	public int slotLimit(int slot) {
		return slot == 0 ? MAX_RANGE_UPGRADES : 64;
	}

	/** Automation never sees the upgrade slot. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return IntStream.range(1, SLOTS).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot != 0 && super.canPlaceItemThroughFace(slot, stack, side);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot != 0;
	}

	/** The screen may also call {@link VacuumCollectorMenu#BUTTON_SHOW_AREA} on the client to flip the box at once. */
	@Override
	public void pressButton(int button) {
		if (button >= 0 && button < sideModes.length) {
			cycleSide(Direction.values()[button]);
			return;
		}

		switch (button) {
			case VacuumCollectorMenu.BUTTON_SHOW_AREA -> {
				setShowArea(!showArea);
				changed();
			}
			case VacuumCollectorMenu.BUTTON_Y_DOWN -> moveArea(1, -1);
			case VacuumCollectorMenu.BUTTON_Y_UP -> moveArea(1, 1);
			case VacuumCollectorMenu.BUTTON_Z_DOWN -> moveArea(2, -1);
			case VacuumCollectorMenu.BUTTON_Z_UP -> moveArea(2, 1);
			case VacuumCollectorMenu.BUTTON_X_DOWN -> moveArea(0, -1);
			case VacuumCollectorMenu.BUTTON_X_UP -> moveArea(0, 1);
			case VacuumCollectorMenu.BUTTON_FILTER_MODE -> {
				filterAllow = !filterAllow;
				changed();
			}
			default -> {
			}
		}
	}

	/** Collects every 3rd tick unless powered; outputs items every 8th tick and fluid every tick. */
	void serverTick() {
		long time = level.getGameTime();

		if (time % 3 == 0 && !level.hasNeighborSignal(worldPosition)) {
			collectItems();
			collectXp();
		}

		for (Direction side : Direction.values()) {
			if (sideMode(side) == SideMode.ITEM && time % 8 == 0) {
				outputItems(side);
			} else if (sideMode(side) == SideMode.FLUID) {
				outputFluid(side);
			}
		}
	}

	private void collectItems() {
		// A side view of this block: the buffer slots only, never the upgrade slot.
		Storage<ItemVariant> buffer = InventoryStorage.of(this, Direction.DOWN);

		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, collectionArea(), ItemEntity::isAlive)) {
			ItemStack stack = entity.getItem();

			if (!passesFilter(stack)) {
				continue;
			}

			int taken;

			try (Transaction transaction = Transaction.openOuter()) {
				taken = (int) buffer.insert(ItemVariant.of(stack), stack.getCount(), transaction);
				transaction.commit();
			}

			if (taken == stack.getCount()) {
				entity.discard();
			} else if (taken > 0) {
				// A new stack, so that the change reaches clients.
				entity.setItem(stack.copyWithCount(stack.getCount() - taken));
			}
		}
	}

	/** An orb stands for {@code count} units of {@code value} XP; only whole units are taken. */
	private void collectXp() {
		for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, collectionArea(), ExperienceOrb::isAlive)) {
			long unit = orb.value * XpConstants.DROPLETS_PER_XP;

			if (unit <= 0) {
				continue;
			}

			long units = Math.min(orb.count, (TANK_CAPACITY - tank.amount) / unit);

			if (units <= 0) {
				continue;
			}

			try (Transaction transaction = Transaction.openOuter()) {
				FluidVariant xp = FluidVariant.of(GrindworksFluids.XP_FLUID);

				// Refused (all or nothing) while the tank holds another fluid.
				if (tank.insert(xp, units * unit, transaction) != units * unit) {
					continue;
				}

				transaction.commit();
			}

			orb.count -= (int) units;

			if (orb.count <= 0) {
				orb.discard();
			}
		}
	}

	/** Offers the neighbour one item of every buffer slot. */
	private void outputItems(Direction side) {
		Storage<ItemVariant> target = ItemStorage.SIDED.find(level, worldPosition.relative(side), side.getOpposite());

		if (target == null) {
			return;
		}

		InventoryStorage inventory = InventoryStorage.of(this, null);

		for (int slot = 1; slot < SLOTS; slot++) {
			if (!getItem(slot).isEmpty()) {
				StorageUtil.move(inventory.getSlot(slot), target, variant -> true, 1, null);
			}
		}
	}

	private void outputFluid(Direction side) {
		if (tank.amount > 0) {
			StorageUtil.move(tank, FluidStorage.SIDED.find(level, worldPosition.relative(side), side.getOpposite()),
					variant -> true, FLUID_OUTPUT_PER_TICK, null);
		}
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return new VacuumCollectorMenu(id, inventory, worldPosition);
	}
}
