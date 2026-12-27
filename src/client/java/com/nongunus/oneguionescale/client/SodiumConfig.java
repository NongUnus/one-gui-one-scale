package com.nongunus.oneguionescale.client;

import com.nongunus.oneguionescale.OneGUIOneScale;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.ConfigState;
import net.caffeinemc.mods.sodium.api.config.StorageEventHandler;
import net.caffeinemc.mods.sodium.api.config.option.Range;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class SodiumConfig implements ConfigEntryPoint {
	@Override
	public void registerConfigLate(ConfigBuilder builder) {
		// Sodium flushes each shared storage handler once after applying all changed bindings.
		StorageEventHandler storage = OneGUIOneScaleClient::saveConfig;
		var group = builder.createOptionGroup();
		for (HudScale scale : HudScale.values()) {
			var id = OneGUIOneScale.id(scale.name().toLowerCase(Locale.ROOT));
			group.addOption(builder.createIntegerOption(id)
					.setName(scale.getName())
					.setTooltip(scale.getTooltip())
					.setDefaultValue(HudScale.UNCHANGED)
					.setBinding(scale::setValue, scale::getValue)
					.setStorageHandler(storage)
					.setValueFormatter(HudScale::formatValue)
					.setRangeProvider(state -> scaleRange(state.readIntOption(id)),
							ConfigState.UPDATE_ON_REBUILD, ConfigState.UPDATE_ON_APPLY));
		}

		builder.registerOwnModOptions()
				.setName("OGOS")
				.addPage(builder.createOptionPage()
						.setName(Component.translatable("options.one-gui-one-scale.hudScale"))
						.addOptionGroup(group));
	}

	private static Range scaleRange(int savedScale) {
		Minecraft minecraft = Minecraft.getInstance();
		int maximum = minecraft.getWindow().calculateScale(Options.AUTO_GUI_SCALE, minecraft.isEnforceUnicode());
		// A smaller window can limit rendering without invalidating the user's saved choice.
		return new Range(HudScale.UNCHANGED, Math.max(savedScale, maximum), 1);
	}
}
