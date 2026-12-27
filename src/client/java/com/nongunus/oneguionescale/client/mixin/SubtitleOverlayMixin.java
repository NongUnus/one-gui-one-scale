package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(SubtitleOverlay.class)
public abstract class SubtitleOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private List<?> audibleSubtitles;
	@Unique private boolean ogos$pushed;

	@WrapMethod(method = "extractRenderState")
	private void restoreSubtitleTransform(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (HudScale.SOUND_SUBTITLES.isUnchanged()) {
			original.call(graphics);
			return;
		}

		boolean previouslyPushed = ogos$pushed;
		ogos$pushed = false;
		try {
			original.call(graphics);
		} finally {
			if (ogos$pushed) {
				graphics.pose().popMatrix();
			}
			ogos$pushed = previouslyPushed;
		}
	}

	@Inject(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;nextStratum()V")
	)
	private void scaleSoundSubtitles(GuiGraphicsExtractor graphics, CallbackInfo ci, @Local int width) {
		if (HudScale.SOUND_SUBTITLES.isUnchanged()) {
			return;
		}

		// Listener updates and empty checks have already run; anchor at row 0's bottom-right edge.
		Window window = minecraft.getWindow();
		float ratio = HudLayout.fitSubtitles(width, audibleSubtitles.size(),
				HudLayout.viewportWidth(window), HudLayout.viewportHeight(window),
				HudScale.SOUND_SUBTITLES.getRatio(minecraft));
		if (ratio != 1.0F) {
			graphics.pose().pushMatrix();
			graphics.pose().scaleAround(ratio, graphics.guiWidth() - 1, graphics.guiHeight() - 30);
			ogos$pushed = true;
		}
	}
}
