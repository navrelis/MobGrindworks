package com.navrelis.obscurasmobgrinder.network;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Server to client: spawn one XP sparkle at a position. */
public record SparklePayload(BlockPos pos) implements CustomPacketPayload {
	public static final Type<SparklePayload> TYPE = new Type<>(MobGrindworks.id("sparkle"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SparklePayload> STREAM_CODEC =
			StreamCodec.composite(BlockPos.STREAM_CODEC, SparklePayload::pos, SparklePayload::new);

	/** Sends to every player within 30 blocks who can receive it. */
	public static void send(ServerLevel level, BlockPos pos) {
		SparklePayload payload = new SparklePayload(pos);

		for (ServerPlayer player : PlayerLookup.around(level, pos.getCenter(), 30.0)) {
			if (ServerPlayNetworking.canSend(player, TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	@Override
	public Type<SparklePayload> type() {
		return TYPE;
	}
}
