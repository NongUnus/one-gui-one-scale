package com.nongunus.oneguionescale.client;

import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.OneGUIOneScale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public class OneGUIOneScaleClient implements ClientModInitializer {
	private static final int UNCHANGED = -1;
	private static final int AUTO = 0;
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir()
			.resolve(OneGUIOneScale.MOD_ID + ".properties");
	private static final Properties CONFIG = new Properties();
	private static int playerListScale = UNCHANGED;

	@Override
	public void onInitializeClient() {
		if (Files.notExists(CONFIG_PATH)) {
			savePlayerListScale(UNCHANGED);
			return;
		}

		try (var reader = Files.newBufferedReader(CONFIG_PATH)) {
			CONFIG.load(reader);
			playerListScale = parseScale(CONFIG.getProperty("playerListScale", "Unchanged").strip());
		} catch (IOException | IllegalArgumentException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot read player list scale from {}. Using Unchanged.", CONFIG_PATH, exception);
		}
	}

	public static OptionInstance<Integer> createPlayerListScaleOption(Options options) {
		// The debug scale's value set supplies the current window limits and vanilla cycle button.
		var scales = options.debugGuiScale().values();
		return new OptionInstance<>(
				"options.one-gui-one-scale.playerListScale",
				OptionInstance.cachedConstantTooltip(Component.translatable("options.one-gui-one-scale.playerListScale.tooltip")),
				(caption, scale) -> switch (scale) {
					case UNCHANGED -> Component.translatable("options.debugGuiScale.unchanged");
					case AUTO -> Component.translatable("options.guiScale.auto");
					default -> Component.literal(Integer.toString(scale));
				},
				scales,
				scales.validateValue(playerListScale).orElse(UNCHANGED),
				OneGUIOneScaleClient::savePlayerListScale
		);
	}

	private static void savePlayerListScale(int scale) {
		playerListScale = scale;
		CONFIG.setProperty("playerListScale", switch (scale) {
			case UNCHANGED -> "Unchanged";
			case AUTO -> "Auto";
			default -> Integer.toString(scale);
		});

		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			Path temporary = Files.createTempFile(CONFIG_PATH.getParent(), OneGUIOneScale.MOD_ID, ".tmp");
			try {
				try (var writer = Files.newBufferedWriter(temporary)) {
					CONFIG.store(writer, "Player List (Tab) GUI scale. Use Unchanged, Auto, or a positive integer.");
				}
				Files.move(temporary, CONFIG_PATH, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} finally {
				Files.deleteIfExists(temporary);
			}
		} catch (IOException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot save player list scale to {}.", CONFIG_PATH, exception);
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
