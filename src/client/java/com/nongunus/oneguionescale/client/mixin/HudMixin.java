package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
	@WrapMethod(method = "extractEffects")
	private void scaleStatusEffects(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, Operation<Void> original) {
		Minecraft minecraft = Minecraft.getInstance();
		float ratio = HudScale.STATUS_EFFECT.getRatio(minecraft);
		if (ratio == 1.0F) {
			original.call(graphics, deltaTracker);
			return;
		}

		// Keep the first background's top-right corner fixed, including the demo timer's 15-unit offset.
		int top = minecraft.isDemo() ? 16 : 1;
		HudScale.renderAround(graphics, ratio, graphics.guiWidth() - 1, top,
				() -> original.call(graphics, deltaTracker));
	}

	@Inject(
			method = "extractTitle",
			at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;translate(FF)Lorg/joml/Matrix3x2f;",
					shift = At.Shift.AFTER)
	)
	private void scaleTitle(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		// Both lines share this centered pose before vanilla applies their individual scales.
		float ratio = HudScale.TITLE.getRatio(Minecraft.getInstance());
		if (ratio != 1.0F) {
			graphics.pose().scale(ratio, ratio);
		}
	}

	@WrapOperation(
			method = "extractOverlayMessage",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V")
	)
	private void scaleActionBar(GuiGraphicsExtractor graphics, Font font, Component message, int x, int y,
			int width, int color, Operation<Void> original) {
		float ratio = HudScale.ACTION_BAR.getRatio(Minecraft.getInstance());
		if (ratio == 1.0F) {
			original.call(graphics, font, message, x, y, width, color);
			return;
		}

		// Vanilla has already centered the pose. Keep the backdrop's lower edge above the item name.
		int backdropBottom = y + font.lineHeight + 2;
		HudScale.renderAround(graphics, ratio, 0, backdropBottom,
				() -> original.call(graphics, font, message, x, y, width, color));
	}

	@WrapOperation(
			method = "extractTabList",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V")
	)
	private void scalePlayerList(PlayerTabOverlay overlay, GuiGraphicsExtractor graphics, int width,
			Scoreboard scoreboard, Objective objective, Operation<Void> original) {
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		int scale = HudScale.PLAYER_LIST.getScale(minecraft);
		int guiScale = window.getGuiScale();
		if (scale == guiScale) {
			original.call(overlay, graphics, width, scoreboard, objective);
			return;
		}

		// Vanilla uses this width for centering, column sizing and header/footer wrapping.
		float ratio = (float) scale / guiScale;
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scale(ratio, ratio);
			original.call(overlay, graphics, window.getWidth() / scale, scoreboard, objective);
		} finally {
			pose.popMatrix();
		}
	}

	@WrapMethod(method = "displayScoreboardSidebar")
	private void scaleScoreboard(GuiGraphicsExtractor graphics, Objective objective, Operation<Void> original) {
		float ratio = HudScale.SCOREBOARD.getRatio(Minecraft.getInstance());
		if (ratio == 1.0F) {
			original.call(graphics, objective);
			return;
		}

		// Vanilla positions the sidebar relative to the right edge and the vertical midpoint.
		HudScale.renderAround(graphics, ratio, graphics.guiWidth(), graphics.guiHeight() / 2,
				() -> original.call(graphics, objective));
	}
}
