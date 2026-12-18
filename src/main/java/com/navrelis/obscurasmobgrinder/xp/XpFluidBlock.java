package com.navrelis.obscurasmobgrinder.xp;

import com.navrelis.obscurasmobgrinder.registry.GrindworksEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public class XpFluidBlock extends LiquidBlock {
	public XpFluidBlock(FlowingFluid fluid, Properties properties) {
		super(fluid, properties);
	}

	/** Ticks between two hunger-for-XP trades of a player standing in the fluid. */
	public static final int TRADE_INTERVAL = 30;

	/** Every 1.5 seconds a player inside trades one hunger point for one XP; not on Peaceful, where hunger refills itself. */
	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (level.isClientSide || level.getDifficulty() == Difficulty.PEACEFUL || !(entity instanceof Player player) || player.isSpectator()) {
			return;
		}

		int food = player.getFoodData().getFoodLevel();

		if (food > 0 && level.getGameTime() % TRADE_INTERVAL == 0L) {
			player.getFoodData().setFoodLevel(food - 1);
			double x = Math.clamp(player.getX(), pos.getX() + 0.2, pos.getX() + 0.8);
			double z = Math.clamp(player.getZ(), pos.getZ() + 0.2, pos.getZ() + 0.8);
			level.addFreshEntity(new FallingXpOrb(level, x, pos.getY() + 0.4, z, 1));
		}
	}

	/** Now and then a sparkle rises from a random spot of an open surface (client only). */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(3) != 0 || !level.getBlockState(pos.above()).isAir()) {
			return;
		}

		// The particle picks its own spot within half a block of the centre.
		level.addParticle(GrindworksEffects.XP_SPARKLE, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
	}
}
