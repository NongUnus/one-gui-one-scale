package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SubtitleOverlay.class)
public abstract class SubtitleOverlayMixin {
	@WrapMethod(method = "extractRenderState")
	private void scaleSoundSubtitles(GuiGraphicsExtractor graphics, Operation<Void> original) {
		float ratio = HudScale.SOUND_SUBTITLES.getRatio(Minecraft.getInstance());
		if (ratio == 1.0F) {
			original.call(graphics);
			return;
		}

		// The first row's backdrop ends 1 unit from the right and 30 units above the bottom.
		HudScale.renderAround(graphics, ratio, graphics.guiWidth() - 1, graphics.guiHeight() - 30,
				() -> original.call(graphics));
	}
}
