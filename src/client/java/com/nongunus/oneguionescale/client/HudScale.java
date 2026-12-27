package com.nongunus.oneguionescale.client;

import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.OneGUIOneScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.Properties;

public enum HudScale {
	PLAYER_LIST("playerListScale"),
	SCOREBOARD("scoreboardScale"),
	BOSS_BAR("bossBarScale"),
	ACTION_BAR("actionBarScale"),
	TITLE("titleScale"),
	SOUND_SUBTITLES("soundSubtitlesScale"),
	STATUS_EFFECT("statusEffectScale"),
	TOAST("toastScale");

	static final int UNCHANGED = Options.DEBUG_GUI_SCALE_UNCHANGED;
	private static final int AUTO = Options.AUTO_GUI_SCALE;
	// Bound the vanilla cycle list and Sodium's integer slider span even for hand-edited files.
	static final int MAX_SCALE = 1024;
	private final String key;
	private final String captionKey;
	private int value = UNCHANGED;

	HudScale(String key) {
		this.key = key;
		this.captionKey = "options." + OneGUIOneScale.MOD_ID + "." + key;
	}

	void load(Properties config) {
		String raw = config.getProperty(key, "Unchanged").strip();
		try {
			value = parseScale(raw);
		} catch (IllegalArgumentException exception) {
			OneGUIOneScale.LOGGER.warn("Invalid {} value '{}'. Using Unchanged.", key, raw);
			value = UNCHANGED;
		}
	}

	private static int parseScale(String raw) {
		if (raw.equalsIgnoreCase("Unchanged")) {
			return UNCHANGED;
		}
		if (raw.equalsIgnoreCase("Auto")) {
			return AUTO;
		}
		int scale = Integer.parseInt(raw);
		if (scale < UNCHANGED || scale > MAX_SCALE) {
			throw new IllegalArgumentException("Invalid scale: " + raw);
		}
		return scale;
	}

	void store(Properties config) {
		config.setProperty(key, switch (value) {
			case UNCHANGED -> "Unchanged";
			case AUTO -> "Auto";
			default -> Integer.toString(value);
		});
	}

	int getValue() {
		return value;
	}

	public boolean isUnchanged() {
		return value == UNCHANGED;
	}

	void setValue(int value) {
		this.value = value;
	}

	Component getName() {
		return Component.translatable(captionKey);
	}

	Component getTooltip() {
		return Component.translatable(captionKey + ".tooltip");
	}

	static Component formatValue(int scale) {
		return switch (scale) {
			case UNCHANGED -> Component.translatable("options.debugGuiScale.unchanged");
			case AUTO -> Component.translatable("options.guiScale.auto");
			default -> Component.literal(Integer.toString(scale));
		};
	}

	static int selectionMaximum(int savedScale, int windowMaximum) {
		return Math.min(MAX_SCALE, Math.max(savedScale, windowMaximum));
	}

	public static int windowMaximum() {
		Minecraft minecraft = Minecraft.getInstance();
		return minecraft.getWindow().calculateScale(AUTO, minecraft.isEnforceUnicode());
	}

	public OptionInstance<Integer> createOption(int windowMaximum) {
		// CycleButton snapshots its choices. Keep validation consistent until the screen is rebuilt.
		int maximum = selectionMaximum(value, windowMaximum);
		var scales = new OptionInstance.ClampingLazyMaxIntRange(UNCHANGED, () -> maximum, MAX_SCALE);
		return new OptionInstance<>(
				this == TITLE ? captionKey + ".vanilla" : captionKey,
				OptionInstance.cachedConstantTooltip(getTooltip()),
				(caption, scale) -> formatValue(scale),
				scales,
				value,
				scale -> {
					setValue(scale);
					OneGUIOneScaleClient.saveConfig();
				}
		);
	}

	public int getScale(Minecraft minecraft) {
		Window window = minecraft.getWindow();
		if (isUnchanged()) {
			return window.getGuiScale();
		}

		int scale = window.calculateScale(value, minecraft.isEnforceUnicode());
		return value == AUTO ? Math.max(1, scale / 2) : scale;
	}

	public float getRatio(Minecraft minecraft) {
		if (isUnchanged()) {
			return 1.0F;
		}
		int guiScale = minecraft.getWindow().getGuiScale();
		if (guiScale <= 0) {
			return 1.0F;
		}
		return (float) getScale(minecraft) / guiScale;
	}

	public static void renderAround(GuiGraphicsExtractor graphics, float ratio, int anchorX, int anchorY, Runnable render) {
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scaleAround(ratio, anchorX, anchorY);
			render.run();
		} finally {
			pose.popMatrix();
		}
	}
}
