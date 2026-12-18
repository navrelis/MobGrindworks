package com.navrelis.obscurasmobgrinder.network;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.machine.MachineButtons;
import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Client to server: a screen button was pressed. */
public record ButtonPayload(BlockPos pos, int button) implements CustomPacketPayload {
	public static final Type<ButtonPayload> TYPE = new Type<>(MobGrindworks.id("button"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ButtonPayload> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, ButtonPayload::pos,
			ByteBufCodecs.VAR_INT, ButtonPayload::button,
			ButtonPayload::new
	);

	/** Acts only for a player with this machine's menu open and within 8 blocks; otherwise does nothing. */
	public void handle(ServerPlayer player) {
		if (player.containerMenu instanceof MachineMenu menu && menu.pos().equals(pos)
				&& player.distanceToSqr(pos.getCenter()) <= 64.0
				&& player.level().isLoaded(pos)
				&& player.level().getBlockEntity(pos) instanceof MachineButtons machine) {
			machine.pressButton(button);
		}
	}

	@Override
	public Type<ButtonPayload> type() {
		return TYPE;
	}
}
