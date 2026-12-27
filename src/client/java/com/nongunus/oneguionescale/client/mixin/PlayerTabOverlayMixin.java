package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Unique private boolean ogos$pushed;
	@Unique private boolean ogos$appliedFit;
	@Unique private int ogos$screenWidth;
	@Unique private HudLayout.PlayerList ogos$players;
	@Unique private boolean ogos$hasHeader;
	@Unique private int ogos$headerLines;
	@Unique private boolean ogos$hasFooter;
	@Unique private int ogos$footerLines;

	// Vanilla handles visibility and narration before calling extractContents.
	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V")
	)
	private void scalePlayerList(PlayerTabOverlay overlay, GuiGraphicsExtractor graphics, int width,
			Scoreboard scoreboard, Objective objective, Operation<Void> original) {
		if (HudScale.PLAYER_LIST.isUnchanged()) {
			original.call(overlay, graphics, width, scoreboard, objective);
			return;
		}

		Window window = minecraft.getWindow();
		int scale = HudScale.PLAYER_LIST.getScale(minecraft);
		int guiScale = window.getGuiScale();
		if (scale == guiScale || guiScale <= 0) {
			original.call(overlay, graphics, width, scoreboard, objective);
			return;
		}

		// Match Window.setGuiScale's ceiling division for centering, column sizing, and header/footer wrapping.
		float ratio = (float) scale / guiScale;
		int scaledWidth = HudLayout.scaledDimension(window.getWidth(), scale);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scale(ratio, ratio);
			original.call(overlay, graphics, scaledWidth, scoreboard, objective);
		} finally {
			pose.popMatrix();
		}
	}

	@WrapMethod(method = "extractContents")
	private void restorePlayerListTransform(GuiGraphicsExtractor graphics, int screenWidth, Scoreboard scoreboard,
			Objective displayObjective, Operation<Void> original) {
		if (HudScale.PLAYER_LIST.isUnchanged()) {
			original.call(graphics, screenWidth, scoreboard, displayObjective);
			return;
		}

		boolean prevPushed = ogos$pushed;
		boolean prevApplied = ogos$appliedFit;
		int prevScreenWidth = ogos$screenWidth;
		HudLayout.PlayerList prevPlayers = ogos$players;
		boolean prevHasHeader = ogos$hasHeader;
		int prevHeaderLines = ogos$headerLines;
		boolean prevHasFooter = ogos$hasFooter;
		int prevFooterLines = ogos$footerLines;

		ogos$pushed = false;
		ogos$appliedFit = false;
		ogos$screenWidth = screenWidth;
		ogos$players = null;
		ogos$hasHeader = false;
		ogos$headerLines = 0;
		ogos$hasFooter = false;
		ogos$footerLines = 0;
		try {
			original.call(graphics, screenWidth, scoreboard, displayObjective);
		} finally {
			if (ogos$pushed) {
				graphics.pose().popMatrix();
			}
			ogos$pushed = prevPushed;
			ogos$appliedFit = prevApplied;
			ogos$screenWidth = prevScreenWidth;
			ogos$players = prevPlayers;
			ogos$hasHeader = prevHasHeader;
			ogos$headerLines = prevHeaderLines;
			ogos$hasFooter = prevHasFooter;
			ogos$footerLines = prevFooterLines;
		}
	}

	@ModifyExpressionValue(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;getPlayerInfos()Ljava/util/List;")
	)
	private List<?> capturePlayerLayout(List<?> playerInfos) {
		if (!HudScale.PLAYER_LIST.isUnchanged()) {
			ogos$players = new HudLayout.PlayerList(playerInfos.size());
		}
		return playerInfos;
	}

	@ModifyExpressionValue(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I",
					ordinal = 0)
	)
	private int captureNameWidth(int width, @Local PlayerInfo info, @Local(argsOnly = true) Objective objective) {
		if (ogos$players != null) {
			ogos$players.addName(width);
			if (objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS
					&& info.getGameMode() != GameType.SPECTATOR) {
				ogos$players.markScore();
			}
		}
		return width;
	}

	@ModifyExpressionValue(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I",
					ordinal = 1)
	)
	private int captureScoreWidth(int width, @Local PlayerInfo info) {
		if (ogos$players != null && width > 0 && info.getGameMode() != GameType.SPECTATOR) {
			ogos$players.markScore();
		}
		return width;
	}

	@ModifyExpressionValue(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;",
					ordinal = 0)
	)
	private List<FormattedCharSequence> captureHeaderLines(List<FormattedCharSequence> lines) {
		if (!HudScale.PLAYER_LIST.isUnchanged()) {
			ogos$hasHeader = true;
			ogos$headerLines = lines.size();
		}
		return lines;
	}

	@ModifyExpressionValue(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;",
					ordinal = 1)
	)
	private List<FormattedCharSequence> captureFooterLines(List<FormattedCharSequence> lines) {
		if (!HudScale.PLAYER_LIST.isUnchanged()) {
			ogos$hasFooter = true;
			ogos$footerLines = lines.size();
		}
		return lines;
	}

	@WrapOperation(
			method = "extractContents",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V")
	)
	private void fitBeforeFirstFill(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color,
			Operation<Void> original, @Local boolean showHead, @Local(index = 14) int widthForScore,
			@Local(index = 15) int slotWidth, @Local(index = 16) int firstX) {
		// These slots are live at all four fills, including the optional header.
		if (!ogos$appliedFit && ogos$players != null) {
			ogos$appliedFit = true;
			Window window = minecraft.getWindow();
			int scale = HudScale.PLAYER_LIST.getScale(minecraft);
			float availableWidth = (float) window.getWidth() / scale;
			float availableHeight = (float) window.getHeight() / scale;
			int boxWidth = Math.max(0, x2 - x1 - 2);
			float fit = HudLayout.fitPlayerList(ogos$screenWidth, boxWidth, ogos$players.rows(),
					ogos$hasHeader, ogos$headerLines, ogos$hasFooter, ogos$footerLines,
					availableWidth, availableHeight);
			fit = ogos$players.fitText(fit, ogos$screenWidth / 2, availableWidth,
					firstX, slotWidth, showHead, widthForScore);
			if (fit < 1.0F) {
				graphics.pose().pushMatrix();
				graphics.pose().scaleAround(fit, ogos$screenWidth / 2, 0);
				ogos$pushed = true;
			}
		}
		original.call(graphics, x1, y1, x2, y2, color);
	}
}
