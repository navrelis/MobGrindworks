package com.navrelis.obscurasmobgrinder.xp;

import com.navrelis.obscurasmobgrinder.machine.SyncedBlockEntity;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class XpTapBlockEntity extends SyncedBlockEntity {
	public XpTapBlockEntity(BlockPos pos, BlockState state) {
		super(GrindworksBlockEntities.XP_TAP, pos, state);
	}
}
