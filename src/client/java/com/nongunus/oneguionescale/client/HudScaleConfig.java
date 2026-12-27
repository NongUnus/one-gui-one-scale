package com.nongunus.oneguionescale.client;

import com.nongunus.oneguionescale.OneGUIOneScale;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

final class HudScaleConfig {
	private final Path path;
	private Properties properties;
	private boolean needsBackup;

	HudScaleConfig(Path path) {
		this.path = path;
	}

	void load() {
		// A failed read must never let a later settings change overwrite an unknown file.
		properties = null;
		needsBackup = false;
		try {
			if (Files.notExists(path)) {
				properties = new Properties();
				save();
				return;
			}

			String contents = Files.readString(path);
			Properties loaded = new Properties();
			try {
				loaded.load(new StringReader(contents));
			} catch (IllegalArgumentException malformed) {
				OneGUIOneScale.LOGGER.warn("Malformed HUD config at {}. Recovering valid entries.", path, malformed);
				loaded = recoverEntries(contents);
				needsBackup = true;
			}
			for (HudScale scale : HudScale.values()) {
				scale.load(loaded);
			}
			properties = loaded;
		} catch (IOException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot read HUD scales from {}. Saving is disabled until a successful load.", path, exception);
		}
	}

	private static Properties recoverEntries(String contents) throws IOException {
		Properties recovered = new Properties();
		StringBuilder entry = new StringBuilder();
		for (String line : contents.lines().toList()) {
			String trimmed = line.stripLeading();
			if (entry.isEmpty() && (trimmed.startsWith("#") || trimmed.startsWith("!"))) {
				continue;
			}
			entry.append(line).append('\n');
			int end = line.length();
			while (end > 0 && line.charAt(end - 1) == '\\') {
				end--;
			}
			if ((line.length() - end) % 2 != 0) {
				continue;
			}
			try {
				recovered.load(new StringReader(entry.toString()));
			} catch (IllegalArgumentException malformed) {
				// Skip the malformed logical entry and continue after it.
			}
			entry.setLength(0);
		}
		return recovered;
	}

	void save() {
		if (properties == null) {
			return;
		}
		for (HudScale scale : HudScale.values()) {
			scale.store(properties);
		}

		try {
			Files.createDirectories(path.getParent());
			Path temporary = Files.createTempFile(path.getParent(), OneGUIOneScale.MOD_ID, ".tmp");
			try {
				try (var writer = Files.newBufferedWriter(temporary)) {
					properties.store(writer, "HUD GUI scales. Use Unchanged, Auto, or a positive integer.");
				}
				if (needsBackup) {
					Path backup = Files.createTempFile(path.getParent(), path.getFileName() + ".", ".bak");
					Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
					OneGUIOneScale.LOGGER.warn("Preserved the original HUD config at {}.", backup);
					needsBackup = false;
				}
				Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} finally {
				Files.deleteIfExists(temporary);
			}
		} catch (IOException exception) {
			OneGUIOneScale.LOGGER.warn("Cannot save HUD scales to {}.", path, exception);
		}
	}
}
