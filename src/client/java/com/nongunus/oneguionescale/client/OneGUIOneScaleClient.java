package com.nongunus.oneguionescale.client;

import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.OneGUIOneScale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

public class OneGUIOneScaleClient implements ClientModInitializer {
	private static final int UNCHANGED = -1;
	private static final int AUTO = 0;
	private static int playerListScale = UNCHANGED;

	@Override
	public void onInitializeClient() {
		Path config = FabricLoader.getInstance().getConfigDir().resolve(OneGUIOneScale.MOD_ID + ".properties");
		try {
			if (Files.notExists(config)) {
				Files.createDirectories(config.getParent());
				Files.writeString(config, """
						# Player List (Tab) GUI scale. Restart Minecraft after editing.
						# Unchanged uses the global GUI scale. Auto uses the debug overlay's automatic scale.
						# A positive integer selects a fixed scale within Minecraft's window limits.
						playerListScale=Unchanged
						""", StandardOpenOption.CREATE_NEW);
				return;
			}

			Properties properties = new Properties();
			try (var reader = Files.newBufferedReader(config)) {
				properties.load(reader);
			}
			playerListScale = parseScale(properties.getProperty("playerListScale", "Unchanged").strip());
		} catch (IOException | IllegalArgumentException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot read player list scale from {}. Using Unchanged.", config, exception);
		}
	}

	private static int parseScale(String value) {
		if (value.equalsIgnoreCase("Unchanged")) {
			return UNCHANGED;
		}
		if (value.equalsIgnoreCase("Auto")) {
			return AUTO;
		}
		int scale = Integer.parseInt(value);
		if (scale < UNCHANGED) {
			throw new IllegalArgumentException("Invalid playerListScale: " + value);
		}
		return scale;
	}

	public static int getPlayerListScale(Minecraft minecraft) {
		Window window = minecraft.getWindow();
		if (playerListScale == UNCHANGED) {
			return window.getGuiScale();
		}

		int scale = window.calculateScale(playerListScale, minecraft.isEnforceUnicode());
		// Match DebugScreenOverlay's Auto mode, including a usable scale on small windows.
		return playerListScale == AUTO ? Math.max(1, scale / 2) : scale;
	}
}
