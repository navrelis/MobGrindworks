package com.navrelis.obscurasmobgrinder.bottler;

import com.navrelis.obscurasmobgrinder.machine.MachineBlockEntity;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksTags;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

public class XpBottlerBlockEntity extends MachineBlockEntity {
	public static final int INPUT = 0;
	public static final int OUTPUT = 1;
	public static final int SLOTS = 2;
	public static final long TANK_CAPACITY = 8L * FluidConstants.BUCKET;
	private static final long PULL_PER_TICK = 100 * XpConstants.MB;
	private static final int BOTTLE_INTERVAL = 10;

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
			return variant.getFluid().defaultFluidState().is(GrindworksTags.EXPERIENCE);
		}

		@Override
		protected void onFinalCommit() {
			setChanged();
			sync();
		}
	};

	public XpBottlerBlockEntity(BlockPos pos, BlockState state) {
		super(GrindworksBlockEntities.XP_BOTTLER, pos, state, SLOTS);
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

	/** Pulls every tick and fills a bottle every 10th, unless powered. */
	void serverTick() {
		if (level.hasNeighborSignal(worldPosition)) {
			return;
		}

		pull();

		if (level.getGameTime() % BOTTLE_INTERVAL == 0) {
			fillBottle();
		}
	}

	private void pull() {
		long left = PULL_PER_TICK;

		for (Direction side : Direction.values()) {
			// The tank refuses other fluids and a second variant.
			left -= StorageUtil.move(FluidStorage.SIDED.find(level, worldPosition.relative(side), side.getOpposite()),
					tank, variant -> true, left, null);
		}
	}

	private void fillBottle() {
		ItemStack output = getItem(OUTPUT);

		if (getItem(INPUT).isEmpty() || tank.amount < XpConstants.BOTTLE_COST || !output.isEmpty()
				&& (!output.is(Items.EXPERIENCE_BOTTLE) || output.getCount() >= output.getMaxStackSize())) {
			return;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			tank.extract(tank.variant, XpConstants.BOTTLE_COST, transaction);
			transaction.commit();
		}

		removeItem(INPUT, 1);
		setItem(OUTPUT, new ItemStack(Items.EXPERIENCE_BOTTLE, output.getCount() + 1));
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
		CompoundTag tankTag = new CompoundTag();
		SingleVariantStorage.writeNbt(tank, FluidVariant.CODEC, tankTag, registries);
		tag.put("tank", tankTag);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		SingleVariantStorage.readNbt(tank, FluidVariant.CODEC, FluidVariant::blank, tag.getCompound("tank"), registries);
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input) {
		super.applyImplicitComponents(input);
		TankContents contents = input.get(GrindworksComponents.TANK_CONTENTS);

		if (contents != null) {
			tank.variant = contents.fluid();
			tank.amount = Math.min(contents.amount(), TANK_CAPACITY);
			setChanged();
			sync();
		}
	}

	/** Left off an empty bottler, so that it stacks with crafted ones. */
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

	public static boolean isAllowed(int slot, ItemStack stack) {
		return slot == INPUT && stack.is(Items.GLASS_BOTTLE);
	}

	@Override
	public boolean accepts(int slot, ItemStack stack) {
		return isAllowed(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == OUTPUT;
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return new XpBottlerMenu(id, inventory, worldPosition);
	}
}
