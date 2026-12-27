package com.nongunus.oneguionescale.client;

import com.nongunus.oneguionescale.OneGUIOneScale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class OneGUIOneScaleClient implements ClientModInitializer {
	private static final HudScaleConfig CONFIG = new HudScaleConfig(
			FabricLoader.getInstance().getConfigDir().resolve(OneGUIOneScale.MOD_ID + ".properties"));

	@Override
	public void onInitializeClient() {
		CONFIG.load();
	}

	static void saveConfig() {
		CONFIG.save();
	}
}
