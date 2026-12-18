package com.navrelis.obscurasmobgrinder.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class NetworkConfigTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void serverValuesOverrideAndAreClamped(GameTestHelper helper) {
		int local = ServerConfig.grindwheelMaxUpgrades();

		ServerConfig.applyRemote(100, true);
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == 64, "not clamped to 64");
		helper.assertTrue(ServerConfig.fanBlowsThroughOpenBlocks(), "remote flag ignored");
		ServerConfig.applyRemote(0, false);
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == 1, "not clamped to 1");
		ServerConfig.clearRemote();
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == local, "local value not restored");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void fileValuesAreClamped(GameTestHelper helper) {
		load("{\"grindwheelMaxUpgrades\": 999, \"fanBlowsThroughOpenBlocks\": true}");
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == 64, "999 not clamped");
		helper.assertTrue(ServerConfig.fanBlowsThroughOpenBlocks(), "flag not read");
		load("{\"grindwheelMaxUpgrades\": -3}");
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == 1, "-3 not clamped");
		ServerConfig.load();
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void missingKeysAreAdded(GameTestHelper helper) {
		JsonObject written = load("{\"grindwheelMaxUpgrades\": 7, \"unknownSetting\": true}");
		helper.assertTrue(ServerConfig.grindwheelMaxUpgrades() == 7 && !ServerConfig.fanBlowsThroughOpenBlocks(), "values");
		helper.assertTrue(written.get("grindwheelMaxUpgrades").getAsInt() == 7
				&& !written.get("fanBlowsThroughOpenBlocks").getAsBoolean() && written.size() == 2, "file not cleaned: " + written);
		ServerConfig.load();
		helper.succeed();
	}

	/** Loads a temporary config file and returns it as it is afterwards. */
	private static JsonObject load(String json) {
		try {
			Path file = Files.createTempFile("grindworks", ".json");

			try {
				Files.writeString(file, json);
				ServerConfig.load(file);
				return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			} finally {
				Files.delete(file);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
