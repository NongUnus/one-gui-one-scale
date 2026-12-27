package com.nongunus.oneguionescale.client;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class HudGuiScalesScreen extends OptionsSubScreen {
	public HudGuiScalesScreen(Screen parent, Options options) {
		super(parent, options, Component.translatable("options.one-gui-one-scale.hudGuiScales"));
	}

	@Override
	protected void addOptions() {
		addScaleOptions(HudScale.windowMaximum(), list::addBig);
	}

	static void addScaleOptions(int windowMaximum, Consumer<OptionInstance<Integer>> addOption) {
		for (HudScale scale : HudScale.values()) {
			addOption.accept(scale.createOption(windowMaximum));
		}
	}
}
