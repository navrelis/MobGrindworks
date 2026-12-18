package com.navrelis.obscurasmobgrinder.tank;

import com.navrelis.obscurasmobgrinder.registry.GrindworksTags;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Small and Large Tank; full cube. */
public class FluidTankBlock extends Block implements EntityBlock {
	private final long capacity;

	public FluidTankBlock(Properties properties, long capacity) {
		super(properties);
		this.capacity = capacity;
	}

	/** In droplets. */
	public long capacity() {
		return capacity;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return capacity == XpConstants.LARGE_TANK_CAPACITY
				? FluidTankBlockEntity.large(pos, state) : FluidTankBlockEntity.small(pos, state);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank ? fillSignal(tank.amount(), tank.capacity()) : 0;
	}

	/** Comparator level of a tank, as for containers: 15 only when full. */
	public static int fillSignal(long amount, long capacity) {
		return amount <= 0 ? 0 : 1 + (int) (14 * amount / capacity);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		if (level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank && !fillBottle(tank, stack, player)
				&& !level.isClientSide
				&& (stack.isEmpty() || !FluidStorageUtil.interactWithFluidStorage(tank.storage(), player, hand))) {
			player.displayClientMessage(contentsMessage(tank), true);
		}

		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Glass bottle to experience bottle; true if this use was a bottle filling. */
	private static boolean fillBottle(FluidTankBlockEntity tank, ItemStack stack, Player player) {
		FluidVariant variant = tank.variant();

		if (!stack.is(Items.GLASS_BOTTLE) || player.isSpectator()
				|| !variant.getFluid().defaultFluidState().is(GrindworksTags.EXPERIENCE) || tank.amount() < XpConstants.BOTTLE_COST) {
			return false;
		}

		Level level = player.level();

		if (level.isClientSide) {
			return true;
		}

		try (Transaction transaction = Transaction.openOuter()) {
			if (tank.storage().extract(variant, XpConstants.BOTTLE_COST, transaction) != XpConstants.BOTTLE_COST) {
				return false;
			}

			transaction.commit();
		}

		stack.consume(1, player);
		ItemStack bottle = new ItemStack(Items.EXPERIENCE_BOTTLE);

		if (!player.getInventory().add(bottle)) {
			player.drop(bottle, false);
		}

		level.playSound(null, tank.getBlockPos(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
		return true;
	}

	private static Component contentsMessage(FluidTankBlockEntity tank) {
		long capacity = XpConstants.toMillibuckets(tank.capacity());

		if (tank.variant().isBlank() || tank.amount() <= 0L) {
			return Component.translatable("message.obscuras_mob_grinder.tank_empty", capacity);
		}

		return Component.translatable("message.obscuras_mob_grinder.tank_contents",
				FluidVariantAttributes.getName(tank.variant()), XpConstants.toMillibuckets(tank.amount()), capacity);
	}
}
