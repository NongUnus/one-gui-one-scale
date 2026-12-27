package com.nongunus.oneguionescale.client.mixin;

import com.nongunus.oneguionescale.client.HudScale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VideoSettingsScreen.class)
public abstract class VideoSettingsScreenMixin extends OptionsSubScreen {
	protected VideoSettingsScreenMixin(Screen lastScreen, Options options, Component title) {
		super(lastScreen, options, title);
	}

	@Inject(
			method = "addOptions",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/OptionsList;addSmall([Lnet/minecraft/client/OptionInstance;)V",
					ordinal = 0, shift = At.Shift.AFTER)
	)
	private void addHudScales(CallbackInfo ci) {
		if (FabricLoader.getInstance().isModLoaded("sodium")) {
			return;
		}
		int windowMaximum = HudScale.windowMaximum();
		for (HudScale scale : HudScale.values()) {
			list.addBig(scale.createOption(windowMaximum));
		}
	}
}
