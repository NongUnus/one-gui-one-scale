package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private Map<?, ?> events;
	@Unique private int ogos$scaledHeight;

	@WrapMethod(method = "extractRenderState")
	private void scaleBossBars(GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (events.isEmpty() || HudScale.BOSS_BAR.isUnchanged()) {
			original.call(graphics);
			return;
		}

		Window window = minecraft.getWindow();
		int scale = HudScale.BOSS_BAR.getScale(minecraft);
		int guiScale = window.getGuiScale();
		if (scale == guiScale || guiScale <= 0) {
			original.call(graphics);
			return;
		}

		// Keep the bar and its label centered on vanilla's integer midpoint.
		int previousHeight = ogos$scaledHeight;
		ogos$scaledHeight = HudLayout.scaledDimension(window.getHeight(), scale);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scaleAround((float) scale / guiScale, graphics.guiWidth() / 2, 0);
			original.call(graphics);
		} finally {
			ogos$scaledHeight = previousHeight;
			pose.popMatrix();
		}
	}

	@ModifyExpressionValue(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;guiHeight()I")
	)
	private int adjustStackHeight(int original) {
		// Vanilla stops adding bars at one third of the available GUI height.
		int height = ogos$scaledHeight;
		return height > 0 ? height : original;
	}
}
