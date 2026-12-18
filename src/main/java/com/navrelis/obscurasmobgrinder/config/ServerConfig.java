package com.navrelis.obscurasmobgrinder.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server config, {@code config/obscuras_mob_grinder-server.json}. While connected, a client uses the
 * server's values (see {@link #applyRemote}).
 */
public final class ServerConfig {
	private ServerConfig() {
	}

	public static final String FILE_NAME = "obscuras_mob_grinder-server.json";

	private static final String KEY_MAX_UPGRADES = "grindwheelMaxUpgrades";
	private static final String KEY_BLOW_THROUGH = "fanBlowsThroughOpenBlocks";

	private static final int DEFAULT_MAX_UPGRADES = 10;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static volatile int maxUpgrades = DEFAULT_MAX_UPGRADES;
	private static volatile boolean blowThrough;

	private static volatile boolean hasRemote;
	private static volatile int remoteMaxUpgrades = DEFAULT_MAX_UPGRADES;
	private static volatile boolean remoteBlowThrough;

	/** Max upgrades per grindwheel slot, 1..64. */
	public static int grindwheelMaxUpgrades() {
		return hasRemote ? remoteMaxUpgrades : maxUpgrades;
	}

	/** The fan's air passes through every non-occluding block. */
	public static boolean fanBlowsThroughOpenBlocks() {
		return hasRemote ? remoteBlowThrough : blowThrough;
	}

	/** Client: use the values a server sent, clamped like local ones. */
	public static void applyRemote(int grindwheelMaxUpgrades, boolean fanBlowsThroughOpenBlocks) {
		remoteMaxUpgrades = clamp(grindwheelMaxUpgrades);
		remoteBlowThrough = fanBlowsThroughOpenBlocks;
		hasRemote = true;
	}

	/** Client disconnect: the local file applies again. */
	public static void clearRemote() {
		hasRemote = false;
	}

	public static void load() {
		load(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
	}

	public static void load(Path path) {
		maxUpgrades = DEFAULT_MAX_UPGRADES;
		blowThrough = false;

		if (!Files.exists(path)) {
			JsonObject defaults = new JsonObject();
			defaults.addProperty(KEY_MAX_UPGRADES, DEFAULT_MAX_UPGRADES);
			defaults.addProperty(KEY_BLOW_THROUGH, false);
			save(path, defaults);
			return;
		}

		JsonObject json;

		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			json = JsonParser.parseReader(reader).getAsJsonObject();
		} catch (Exception e) {
			MobGrindworks.LOGGER.warn("Could not read {} - using defaults", path, e);
			return;
		}

		if (json.get(KEY_MAX_UPGRADES) instanceof JsonPrimitive value && value.isNumber()) {
			maxUpgrades = clamp(value.getAsInt());
		}

		if (json.get(KEY_BLOW_THROUGH) instanceof JsonPrimitive value && value.isBoolean()) {
			blowThrough = value.getAsBoolean();
		}

		// A file that misses a setting or holds unknown ones is rewritten with exactly the settings in use.
		if (json.size() != 2 || !json.has(KEY_MAX_UPGRADES) || !json.has(KEY_BLOW_THROUGH)) {
			JsonObject clean = new JsonObject();
			clean.addProperty(KEY_MAX_UPGRADES, maxUpgrades);
			clean.addProperty(KEY_BLOW_THROUGH, blowThrough);
			save(path, clean);
		}
	}

	private static void save(Path path, JsonObject json) {
		try {
			Files.createDirectories(path.toAbsolutePath().getParent());

			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(json, writer);
			}
		} catch (IOException e) {
			MobGrindworks.LOGGER.warn("Could not write {}", path, e);
		}
	}

	private static int clamp(int value) {
		return Math.max(1, Math.min(64, value));
	}
}
