package com.nongunus.oneguionescale;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OneGUIOneScale {
	public static final String MOD_ID = "one-gui-one-scale";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private OneGUIOneScale() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
