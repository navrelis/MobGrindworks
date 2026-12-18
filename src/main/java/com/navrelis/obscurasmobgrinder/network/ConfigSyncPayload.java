package com.navrelis.obscurasmobgrinder.network;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the server config values. */
public record ConfigSyncPayload(int grindwheelMaxUpgrades, boolean fanBlowsThroughOpenBlocks) implements CustomPacketPayload {
	public static final Type<ConfigSyncPayload> TYPE = new Type<>(MobGrindworks.id("config_sync"));

	public static final StreamCodec<ByteBuf, ConfigSyncPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ConfigSyncPayload::grindwheelMaxUpgrades,
			ByteBufCodecs.BOOL, ConfigSyncPayload::fanBlowsThroughOpenBlocks,
			ConfigSyncPayload::new
	);

	public static ConfigSyncPayload current() {
		return new ConfigSyncPayload(ServerConfig.grindwheelMaxUpgrades(), ServerConfig.fanBlowsThroughOpenBlocks());
	}

	@Override
	public Type<ConfigSyncPayload> type() {
		return TYPE;
	}
}
