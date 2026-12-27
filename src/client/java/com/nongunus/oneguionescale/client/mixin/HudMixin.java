package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public abstract class HudMixin {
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
		Minecraft minecraft = Minecraft.getInstance();
		int scale = HudScale.SCOREBOARD.getScale(minecraft);
		int guiScale = minecraft.getWindow().getGuiScale();
		if (scale == guiScale) {
			original.call(graphics, objective);
			return;
		}

		// Vanilla positions the sidebar relative to the right edge and the vertical midpoint.
		float ratio = (float) scale / guiScale;
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scaleAround(ratio, graphics.guiWidth(), graphics.guiHeight() / 2);
			original.call(graphics, objective);
		} finally {
			pose.popMatrix();
		}
	}
}
