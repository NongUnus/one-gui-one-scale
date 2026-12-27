package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@WrapMethod(method = "extractRenderState")
	private void scaleBossBars(GuiGraphicsExtractor graphics, Operation<Void> original,
			@Share("scaledHeight") LocalIntRef scaledHeight) {
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		int scale = HudScale.BOSS_BAR.getScale(minecraft);
		int guiScale = window.getGuiScale();
		if (scale == guiScale) {
			original.call(graphics);
			return;
		}

		// Keep the bar and its label centered on vanilla's integer midpoint.
		scaledHeight.set(Math.ceilDiv(window.getHeight(), scale));
		HudScale.renderAround(graphics, (float) scale / guiScale, graphics.guiWidth() / 2, 0,
				() -> original.call(graphics));
	}

	@ModifyExpressionValue(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;guiHeight()I")
	)
	private int adjustStackHeight(int original, @Share("scaledHeight") LocalIntRef scaledHeight) {
		// Vanilla stops adding bars at one third of the available GUI height.
		int height = scaledHeight.get();
		return height > 0 ? height : original;
	}
}
