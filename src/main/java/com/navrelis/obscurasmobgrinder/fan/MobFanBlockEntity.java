package com.navrelis.obscurasmobgrinder.fan;

import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.machine.MachineBlockEntity;
import com.navrelis.obscurasmobgrinder.machine.MachineButtons;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MobFanBlockEntity extends MachineBlockEntity implements MachineButtons {
	public static final int SLOTS = 3;

	private static final String KEY_SHOW_AREA = "show_area";
	/** Client data only: min and max corner of the push area, relative to the fan. */
	private static final String KEY_AREA = "area";

	private boolean showArea;
	private AABB pushArea;
	private boolean areaDirty = true;

	public MobFanBlockEntity(BlockPos pos, BlockState state) {
		super(GrindworksBlockEntities.MOB_FAN, pos, state, SLOTS);
		pushArea = new AABB(pos);
	}

	/** Slot order: width, height, range. */
	public static boolean isUpgradeFor(int slot, ItemStack stack) {
		return stack.is(switch (slot) {
			case 0 -> GrindworksItems.FAN_WIDTH_UPGRADE;
			case 1 -> GrindworksItems.FAN_HEIGHT_UPGRADE;
			default -> GrindworksItems.FAN_RANGE_UPGRADE;
		});
	}

	public static int upgradeLimit(int slot) {
		return slot == 2 ? 10 : 3;
	}

	@Override
	public boolean accepts(int slot, ItemStack stack) {
		return isUpgradeFor(slot, stack);
	}

	@Override
	public int slotLimit(int slot) {
		return upgradeLimit(slot);
	}

	/** No automation. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return new int[0];
	}

	/** The block-aligned box whose living entities are pushed, in world coordinates. */
	public AABB pushArea() {
		return pushArea;
	}

	public boolean showArea() {
		return showArea;
	}

	private void setShowArea(boolean show) {
		if (show == showArea) {
			return;
		}

		showArea = show;

		// The area box is part of the chunk mesh: rebuild it now.
		if (level != null && level.isClientSide) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
		}
	}

	@Override
	public void pressButton(int button) {
		if (button == MobFanMenu.BUTTON_SHOW_AREA) {
			setShowArea(!showArea);
			setChanged();
			sync();
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		areaDirty = true;
	}

	void tick() {
		long time = level.getGameTime();

		if (!level.isClientSide && (areaDirty || Math.floorMod(time + worldPosition.hashCode(), 5) == 0)) {
			updateArea();
		}

		if (time % 2 == 0 && getBlockState().getValue(MobFanBlock.POWERED)) {
			pushEntities();
		}
	}

	private int modifier(int slot) {
		return isUpgradeFor(slot, getItem(slot)) ? getItem(slot).getCount() : 0;
	}

	private void updateArea() {
		areaDirty = false;
		Direction facing = getBlockState().getValue(MobFanBlock.FACING);
		int width = modifier(0);
		int height = modifier(1);
		int maxReach = 4 + modifier(2);
		int reach = 1;

		while (reach <= maxReach && !blocks(level.getBlockState(worldPosition.relative(facing, reach)))) {
			reach++;
		}

		AABB cells = AABB.encapsulatingFullBlocks(worldPosition.relative(facing), worldPosition.relative(facing, reach));
		AABB area = switch (facing.getAxis()) {
			case X -> cells.inflate(0, height, width);
			case Y -> cells.inflate(height, 0, width);
			case Z -> cells.inflate(width, height, 0);
		};

		if (!area.equals(pushArea)) {
			pushArea = area;
			sync();
		}
	}

	private static boolean blocks(BlockState state) {
		if (state.isAir()) {
			return false;
		}

		return ServerConfig.fanBlowsThroughOpenBlocks() ? state.canOcclude()
				: !state.is(BlockTags.REPLACEABLE_BY_TREES) && !state.is(BlockTags.SMALL_FLOWERS);
	}

	/** One push of every living entity in the area. */
	public void pushEntities() {
		Direction facing = getBlockState().getValue(MobFanBlock.FACING);

		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, pushArea, entity -> !entity.isSpectator())) {
			Vec3 motion = entity.getDeltaMovement();

			switch (facing) {
				case UP -> {
					entity.setDeltaMovement(motion.x, 0.125 + 0.25, motion.z);
					entity.resetFallDistance();
				}
				case DOWN -> entity.setDeltaMovement(motion.add(0, -0.2, 0));
				default -> entity.setDeltaMovement(motion.add(facing.getStepX() * 0.5, 0, facing.getStepZ() * 0.5));
			}
		}
	}

	@Override
	protected void writeClientData(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putBoolean(KEY_SHOW_AREA, showArea);
		BlockPos pos = worldPosition;
		tag.putIntArray(KEY_AREA, new int[] {
				(int) pushArea.minX - pos.getX(), (int) pushArea.minY - pos.getY(), (int) pushArea.minZ - pos.getZ(),
				(int) pushArea.maxX - pos.getX(), (int) pushArea.maxY - pos.getY(), (int) pushArea.maxZ - pos.getZ()});
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putBoolean(KEY_SHOW_AREA, showArea);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		if (tag.contains(KEY_AREA, Tag.TAG_INT_ARRAY)) {
			int[] area = tag.getIntArray(KEY_AREA);
			pushArea = new AABB(area[0], area[1], area[2], area[3], area[4], area[5]).move(worldPosition);
		}

		setShowArea(tag.getBoolean(KEY_SHOW_AREA));
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return new MobFanMenu(id, inventory, worldPosition);
	}
}
