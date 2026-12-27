package com.nongunus.oneguionescale.client;

import com.nongunus.oneguionescale.OneGUIOneScale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public class OneGUIOneScaleClient implements ClientModInitializer {
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir()
			.resolve(OneGUIOneScale.MOD_ID + ".properties");
	private static final Properties CONFIG = new Properties();

	@Override
	public void onInitializeClient() {
		if (Files.notExists(CONFIG_PATH)) {
			saveConfig();
			return;
		}

		try (var reader = Files.newBufferedReader(CONFIG_PATH)) {
			CONFIG.load(reader);
		} catch (IOException | IllegalArgumentException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot read HUD scales from {}. Using Unchanged.", CONFIG_PATH, exception);
			return;
		}
		for (HudScale scale : HudScale.values()) {
			scale.load(CONFIG);
		}
	}

	static void saveConfig() {
		for (HudScale scale : HudScale.values()) {
			scale.store(CONFIG);
		}

		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			Path temporary = Files.createTempFile(CONFIG_PATH.getParent(), OneGUIOneScale.MOD_ID, ".tmp");
			try {
				try (var writer = Files.newBufferedWriter(temporary)) {
					CONFIG.store(writer, "HUD GUI scales. Use Unchanged, Auto, or a positive integer.");
				}
				Files.move(temporary, CONFIG_PATH, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} finally {
				Files.deleteIfExists(temporary);
			}
		} catch (IOException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot save HUD scales to {}.", CONFIG_PATH, exception);
		}
	}
}
