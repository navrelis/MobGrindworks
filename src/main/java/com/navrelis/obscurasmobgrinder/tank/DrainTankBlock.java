package com.navrelis.obscurasmobgrinder.tank;

import com.navrelis.obscurasmobgrinder.network.SparklePayload;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.xp.PlayerXp;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** XP Drain Tank: takes XP from players standing on it. */
public class DrainTankBlock extends FluidTankBlock {
	public DrainTankBlock(Properties properties, long capacity) {
		super(properties, capacity);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return FluidTankBlockEntity.drain(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide ? null
				: (world, pos, blockState, tank) -> drain((ServerLevel) world, pos, (FluidTankBlockEntity) tank);
	}

	/** One tick: one XP point from every player whose feet are on the lid, as long as the tank has room. */
	public static void drain(ServerLevel level, BlockPos pos, FluidTankBlockEntity tank) {
		FluidVariant xp = FluidVariant.of(GrindworksFluids.XP_FLUID);

		if (!tank.variant().isBlank() && !tank.variant().equals(xp)) {
			return;
		}

		// A thin slab just above the lid: only feet resting on the tank count.
		AABB lid = new AABB(pos.getX(), pos.getY() + 0.9, pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.4, pos.getZ() + 1.0);
		boolean drained = false;

		for (Player player : level.getEntitiesOfClass(Player.class, lid, p -> p.isAlive() && !p.isSpectator())) {
			int total = PlayerXp.total(player);

			if (total <= 0) {
				continue;
			}

			try (Transaction transaction = Transaction.openOuter()) {
				if (tank.storage().insert(xp, XpConstants.DROPLETS_PER_XP, transaction) != XpConstants.DROPLETS_PER_XP) {
					break;
				}

				transaction.commit();
			}

			PlayerXp.setTotal(player, total - 1);
			drained = true;
		}

		// A soft gurgle a few times a second instead of a sound on every tick.
		if (drained && level.getGameTime() % 8L == 0L) {
			level.playSound(null, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS,
					0.25F, 1.4F + level.random.nextFloat() * 0.3F);
			SparklePayload.send(level, pos.above());
		}
	}
}
