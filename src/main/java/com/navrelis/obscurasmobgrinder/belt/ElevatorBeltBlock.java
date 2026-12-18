package com.navrelis.obscurasmobgrinder.belt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An upright belt: a panel at the back of the block that lifts what touches it. */
public class ElevatorBeltBlock extends Block {
	/** The side the belt surface looks at. */
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	private static final VoxelShape NORTH = box(0, 0, 13, 16, 16, 16);
	private static final VoxelShape SOUTH = box(0, 0, 0, 16, 16, 3);
	private static final VoxelShape WEST = box(13, 0, 0, 16, 16, 16);
	private static final VoxelShape EAST = box(0, 0, 0, 3, 16, 16);
	private static final double LIFT = 0.25;
	private static final double GRIP = 0.1;
	private static final double CENTERING = 0.05;
	private static final double CENTERED = 0.1;

	public ElevatorBeltBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (entity.isShiftKeyDown()) {
			return;
		}

		if (entity instanceof Mob mob) {
			mob.setPersistenceRequired();
		} else if (entity instanceof ItemEntity item) {
			item.setExtendedLifetime();
		}

		Direction back = state.getValue(FACING).getOpposite();
		Vec3 motion = atLeast(entity.getDeltaMovement(), Direction.UP, LIFT);
		motion = atLeast(motion, back, GRIP);

		Direction side = back.getClockWise();
		double offset = (entity.getX() - pos.getX() - 0.5) * side.getStepX()
				+ (entity.getZ() - pos.getZ() - 0.5) * side.getStepZ();

		if (Math.abs(offset) > CENTERED) {
			motion = atLeast(motion, offset > 0 ? side.getOpposite() : side, CENTERING);
		}

		entity.setDeltaMovement(motion);
		entity.resetFallDistance();
	}

	// Above the top panel an entity has left the block space but still stands on the panel's edge;
	// without this push it stays there, short of the lower block behind (a conveyor belt).
	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		if (!entity.isShiftKeyDown()) {
			entity.setDeltaMovement(atLeast(entity.getDeltaMovement(), state.getValue(FACING).getOpposite(), GRIP));
		}
	}

	/** Raises the speed towards `direction` to `speed`; never adds up, never slows down. */
	private static Vec3 atLeast(Vec3 motion, Direction direction, double speed) {
		Vec3 unit = Vec3.atLowerCornerOf(direction.getNormal());
		double missing = speed - motion.dot(unit);
		return missing > 0 ? motion.add(unit.scale(missing)) : motion;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return panel(state);
	}

	// As on the conveyor belt: not noOcclusion(), the fan's blow-through mode needs canOcclude.
	@Override
	protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.empty();
	}

	@Override
	protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return panel(state);
	}

	private static VoxelShape panel(BlockState state) {
		return switch (state.getValue(FACING)) {
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			case EAST -> EAST;
			default -> NORTH;
		};
	}
}
