package com.navrelis.obscurasmobgrinder.xp;

import com.navrelis.obscurasmobgrinder.network.SparklePayload;
import com.navrelis.obscurasmobgrinder.registry.GrindworksEffects;
import com.navrelis.obscurasmobgrinder.registry.GrindworksTags;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlock;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class XpTapBlock extends Block implements EntityBlock {
	/** Away from the tank the tap hangs on. */
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	/** Valve open. */
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	private static final int MAX_POINTS = 20;

	public XpTapBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, POWERED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> box(4, 6, 0, 12, 16, 9);
			case WEST -> box(7, 6, 4, 16, 16, 12);
			case EAST -> box(0, 6, 4, 9, 16, 12);
			default -> box(4, 6, 7, 12, 16, 16);
		};
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
		return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
	}

	/** Horizontal, with a tank or another block entity that gives fluid behind it. */
	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction facing = state.getValue(FACING);

		if (!facing.getAxis().isHorizontal()) {
			return false;
		}

		BlockPos source = pos.relative(facing.getOpposite());
		return level.getBlockState(source).getBlock() instanceof FluidTankBlock
				|| level instanceof Level world && world.getBlockEntity(source) != null
						&& FluidStorage.SIDED.find(world, source, facing) instanceof Storage<FluidVariant> found
						&& found.supportsExtraction();
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
		if (!level.isClientSide && !canSurvive(state, level, pos)) {
			level.destroyBlock(pos, true);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide) {
			boolean open = !state.getValue(POWERED);
			level.setBlock(pos, state.setValue(POWERED, open), Block.UPDATE_ALL);
			level.playSound(null, pos, GrindworksEffects.XP_TAP_SOUND, SoundSource.BLOCKS, 0.3F, open ? 0.5F : 0.6F);
		}

		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new XpTapBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide || !state.getValue(POWERED)) {
			return null;
		}

		return (world, pos, blockState, tap) -> {
			if (world.getGameTime() % 3L == 0L) {
				flow((ServerLevel) world, pos, blockState);
			}
		};
	}

	/** One flow step of an open tap: whole points out of the source, one orb of the same worth below. */
	public static void flow(ServerLevel level, BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);

		if (!facing.getAxis().isHorizontal()) {
			return;
		}

		Storage<FluidVariant> source = FluidStorage.SIDED.find(level, pos.relative(facing.getOpposite()), facing);

		if (source == null) {
			return;
		}

		for (StorageView<FluidVariant> view : source) {
			FluidVariant variant = view.getResource();

			if (variant.isBlank() || !variant.getFluid().defaultFluidState().is(GrindworksTags.EXPERIENCE)) {
				continue;
			}

			long available;

			try (Transaction simulation = Transaction.openOuter()) {
				available = source.extract(variant, MAX_POINTS * XpConstants.DROPLETS_PER_XP, simulation);
			}

			int points = (int) (available / XpConstants.DROPLETS_PER_XP);

			if (points < 1) {
				continue;
			}

			int worth = ExperienceOrb.getExperienceValue(points);
			long droplets = worth * XpConstants.DROPLETS_PER_XP;

			try (Transaction transaction = Transaction.openOuter()) {
				if (source.extract(variant, droplets, transaction) != droplets) {
					continue;
				}

				transaction.commit();
			}

			level.addFreshEntity(new FallingXpOrb(level, pos.getX() + 0.5, pos.getY() - 0.125, pos.getZ() + 0.5, worth));
			SparklePayload.send(level, pos);
			return;
		}
	}
}
