package com.nongunus.oneguionescale.client;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudScaleConfigTest {
	@TempDir Path directory;

	@AfterEach
	void resetScales() {
		for (HudScale scale : HudScale.values()) {
			scale.setValue(HudScale.UNCHANGED);
		}
	}

	@ParameterizedTest
	@CsvSource({
			"PLAYER_LIST, playerListScale, Player List GUI Scale",
			"SCOREBOARD, scoreboardScale, Scoreboard GUI Scale",
			"BOSS_BAR, bossBarScale, Boss Bar GUI Scale",
			"ACTION_BAR, actionBarScale, Action Bar GUI Scale",
			"TITLE, titleScale, Title GUI Scale",
			"SOUND_SUBTITLES, soundSubtitlesScale, Closed Captions GUI Scale",
			"STATUS_EFFECT, statusEffectScale, Status Effect Icons GUI Scale",
			"TOAST, toastScale, Toast Notifications GUI Scale"
	})
	void eachSettingKeepsItsConfigKeyAndEnglishTranslations(HudScale scale, String key, String label)
			throws IOException {
		String captionKey = "options.one-gui-one-scale." + key;
		var caption = assertInstanceOf(TranslatableContents.class, scale.getName().getContents());
		var tooltip = assertInstanceOf(TranslatableContents.class, scale.getTooltip().getContents());
		assertEquals(captionKey, caption.getKey());
		assertEquals(captionKey + ".tooltip", tooltip.getKey());

		var resource = getClass().getResourceAsStream("/assets/one-gui-one-scale/lang/en_us.json");
		assertNotNull(resource);
		try (var reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
			var translations = JsonParser.parseReader(reader).getAsJsonObject();
			assertEquals("HUD Scale", translations.get("options.one-gui-one-scale.hudScale").getAsString());
			assertEquals(label, translations.get(captionKey).getAsString());
			assertFalse(translations.get(tooltip.getKey()).getAsString().isBlank());
		}

		var values = Map.of("Unchanged", -1, "Auto", 0, "3", 3);
		for (var entry : values.entrySet()) {
			var input = new Properties();
			input.setProperty(key, entry.getKey());
			scale.load(input);
			assertEquals(entry.getValue(), scale.getValue());
			assertEquals(entry.getValue(), scale.createOption(4).get());
			var output = new Properties();
			scale.store(output);
			assertEquals(input, output);
		}
	}

	@Test
	void recoversValidEntriesOnBothSidesOfMalformedUnicodeAndBacksUpOriginal() throws IOException {
		Path file = directory.resolve("ogos.properties");
		String original = "playerListScale=6\r\nscoreboardScale=\\u12XY\r\n"
				+ "bossBarScale=Au\\\r\n  to\r\nother=keep\r\n";
		Files.writeString(file, original);
		var config = new HudScaleConfig(file);
		config.load();
		assertEquals(6, HudScale.PLAYER_LIST.getValue());
		assertTrue(HudScale.SCOREBOARD.isUnchanged());
		assertEquals(0, HudScale.BOSS_BAR.getValue());
		assertEquals(original, Files.readString(file));

		HudScale.TITLE.setValue(3);
		config.save();
		config.save();
		try (var files = Files.list(directory)) {
			var backups = files.filter(path -> path.toString().endsWith(".bak")).toList();
			assertEquals(1, backups.size());
			assertEquals(original, Files.readString(backups.getFirst()));
		}
		var saved = new Properties();
		try (var reader = Files.newBufferedReader(file)) {
			saved.load(reader);
		}
		assertEquals("6", saved.getProperty("playerListScale"));
		assertEquals("Auto", saved.getProperty("bossBarScale"));
		assertEquals("3", saved.getProperty("titleScale"));
		assertEquals("keep", saved.getProperty("other"));
	}

	@Test
	void failedReadBlocksWritesUntilSuccessfulReload() throws IOException {
		Path file = directory.resolve("ogos.properties");
		byte[] unreadable = { 'x', '=', (byte) 0xff };
		Files.write(file, unreadable);
		var config = new HudScaleConfig(file);
		config.load();
		HudScale.TITLE.setValue(2);
		config.save();
		assertArrayEquals(unreadable, Files.readAllBytes(file));

		Files.writeString(file, "playerListScale=5\n");
		config.load();
		assertEquals(5, HudScale.PLAYER_LIST.getValue());
		HudScale.TITLE.setValue(3);
		config.save();
		assertTrue(Files.readString(file).contains("playerListScale=5"));
		assertTrue(Files.readString(file).contains("titleScale=3"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"-2", "1025", "2147483646", "2147483647", "2147483648", "-2147483648", "invalid"})
	void rejectsInvalidScalesWithoutDiscardingOtherSettings(String value) {
		var config = new Properties();
		config.setProperty("toastScale", value);
		config.setProperty("titleScale", "6");
		HudScale.TOAST.load(config);
		HudScale.TITLE.load(config);
		assertTrue(HudScale.TOAST.isUnchanged());
		assertEquals(6, HudScale.TITLE.getValue());
	}

	@Test
	void acceptsScaleBoundariesAndKeepsSliderSpanSafe() {
		var config = new Properties();
		for (int value : new int[]{-1, 0, 1, HudScale.MAX_SCALE}) {
			config.setProperty("toastScale", Integer.toString(value));
			HudScale.TOAST.load(config);
			assertEquals(value, HudScale.TOAST.getValue());
		}
		int maximum = HudScale.selectionMaximum(Integer.MAX_VALUE, 3);
		assertEquals(HudScale.MAX_SCALE, maximum);
		assertTrue(Math.subtractExact(maximum, HudScale.UNCHANGED) > 0);
	}

	@Test
	void vanillaSelectionSurvivesShrinkAndGrowth() {
		var scale = HudScale.PLAYER_LIST;
		scale.setValue(6);
		var small = scale.createOption(3);
		assertEquals(6, small.get());
		assertEquals(6, small.values().validateValue(6).orElseThrow());
		assertEquals(6, small.values().validateValue(7).orElseThrow());
		var large = scale.createOption(8);
		assertEquals(6, large.get());
		assertEquals(8, large.values().validateValue(8).orElseThrow());
		assertEquals(6, scale.getValue());
	}

	@Test
	void openCycleButtonKeepsItsOriginalRangeWhenSelectionChanges() {
		var scale = HudScale.PLAYER_LIST;
		scale.setValue(6);
		var option = scale.createOption(3);
		scale.setValue(5);
		assertEquals(6, option.values().validateValue(6).orElseThrow());
		assertEquals(5, scale.createOption(3).values().validateValue(6).orElseThrow());
	}
}
