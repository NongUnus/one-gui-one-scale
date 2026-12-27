package com.nongunus.oneguionescale.client;

import com.google.gson.JsonParser;
import com.nongunus.oneguionescale.client.mixin.VideoSettingsScreenMixin;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HudGuiScalesScreenTest {
	@AfterEach
	void resetScales() {
		for (HudScale scale : HudScale.values()) {
			scale.setValue(HudScale.UNCHANGED);
		}
	}

	@Test
	void buttonFollowsDisplayOptionsBeforeQuality() throws ReflectiveOperationException, IOException {
		var handler = VideoSettingsScreenMixin.class.getDeclaredMethod("addHudScales", CallbackInfo.class);
		var injection = handler.getAnnotation(Inject.class);
		assertArrayEquals(new String[]{"addOptions"}, injection.method());
		var point = injection.at()[0];
		assertEquals("INVOKE", point.value());
		assertEquals(0, point.ordinal());
		assertEquals(At.Shift.AFTER, point.shift());

		try (var stream = VideoSettingsScreen.class.getResourceAsStream("VideoSettingsScreen.class")) {
			assertNotNull(stream);
			var method = ClassFile.of().parse(stream.readAllBytes()).methods().stream()
					.filter(m -> m.methodName().equalsString("addOptions")).findFirst().orElseThrow();
			var calls = method.code().orElseThrow().elementStream()
					.filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
			var target = calls.stream().filter(call -> point.target().equals("L" + call.owner().asInternalName()
					+ ";" + call.name().stringValue() + call.type().stringValue())).findFirst().orElseThrow();
			int index = calls.indexOf(target);
			assertEquals("displayOptions", calls.get(index - 1).name().stringValue());
			assertEquals("addHeader", calls.get(index + 1).name().stringValue());
		}
	}

	@Test
	void submenuOffersAllEightNativeControlsInOrderWithVanillaCaptions() throws IOException {
		var options = new ArrayList<OptionInstance<Integer>>();
		HudGuiScalesScreen.addScaleOptions(4, options::add);
		var captions = List.of("playerListScale", "scoreboardScale", "bossBarScale", "actionBarScale",
				"titleScale.vanilla", "soundSubtitlesScale", "statusEffectScale", "toastScale");
		assertEquals(captions.size(), options.size());
		for (int i = 0; i < captions.size(); i++) {
			var button = assertInstanceOf(CycleButton.class, options.get(i).createButton(null, 0, 0, 310));
			var caption = Component.translatable("options.one-gui-one-scale." + captions.get(i));
			assertEquals(CommonComponents.optionNameValue(caption, HudScale.formatValue(HudScale.UNCHANGED)),
					button.getMessage());
		}

		var stream = getClass().getResourceAsStream("/assets/one-gui-one-scale/lang/en_us.json");
		assertNotNull(stream);
		try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			var labels = JsonParser.parseReader(reader).getAsJsonObject();
			assertEquals("HUD GUI Scales...", labels.get("options.one-gui-one-scale.hudGuiScales.open").getAsString());
			assertEquals("HUD GUI Scales", labels.get("options.one-gui-one-scale.hudGuiScales").getAsString());
			assertEquals("Title / Subtitle GUI Scale", labels.get("options.one-gui-one-scale.titleScale.vanilla").getAsString());
		}
	}

	@Test
	void reopeningWithASmallerWindowPreservesIndependentSelections() {
		HudScale.PLAYER_LIST.setValue(6);
		HudScale.SCOREBOARD.setValue(0);
		HudScale.TITLE.setValue(4);
		var options = new ArrayList<OptionInstance<Integer>>();
		HudGuiScalesScreen.addScaleOptions(8, options::add);
		assertEquals(8, options.getFirst().values().validateValue(8).orElseThrow());
		options.clear();
		HudGuiScalesScreen.addScaleOptions(2, options::add);
		assertEquals(List.of(6, 0, -1, -1, 4, -1, -1, -1), options.stream().map(OptionInstance::get).toList());
		assertEquals(6, options.getFirst().values().validateValue(6).orElseThrow());
		assertEquals(2, options.get(1).values().validateValue(6).orElseThrow());
	}
}
