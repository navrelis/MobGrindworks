package com.navrelis.obscurasmobgrinder.network;

import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class GrindworksNetwork {
	private GrindworksNetwork() {
	}

	/** Payloads, receivers, and config loading with its sync to clients. */
	public static void init() {
		PayloadTypeRegistry.playC2S().register(ButtonPayload.TYPE, ButtonPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(SparklePayload.TYPE, SparklePayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ButtonPayload.TYPE,
				(payload, context) -> payload.handle(context.player()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendConfig(handler.player));

		ServerConfig.load();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ServerConfig.load());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			ServerConfig.load();
			server.getPlayerList().getPlayers().forEach(GrindworksNetwork::sendConfig);
		});
	}

	private static void sendConfig(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, ConfigSyncPayload.TYPE)) {
			ServerPlayNetworking.send(player, ConfigSyncPayload.current());
		}
	}
}
