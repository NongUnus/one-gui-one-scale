package com.nongunus.oneguionescale.client.mixin;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mixin(Hud.class)
public abstract class HudMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow private Component title;
	@Shadow private Component subtitle;
	@Shadow public abstract Font getFont();

	@Unique private boolean ogos$effectsPushed;
	@Unique private boolean ogos$scoreboardPushed;
	@Unique private int ogos$titleWidth = -1;
	@Unique private int ogos$subtitleWidth = -1;

	@WrapMethod(method = "extractEffects")
	private void restoreEffectsTransform(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker,
			Operation<Void> original) {
		if (HudScale.STATUS_EFFECT.isUnchanged()) {
			original.call(graphics, deltaTracker);
			return;
		}

		boolean previouslyPushed = ogos$effectsPushed;
		ogos$effectsPushed = false;
		try {
			original.call(graphics, deltaTracker);
		} finally {
			if (ogos$effectsPushed) {
				graphics.pose().popMatrix();
			}
			ogos$effectsPushed = previouslyPushed;
		}
	}

	@WrapOperation(
			method = "extractEffects",
			at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;")
	)
	private List<MobEffectInstance> scaleStatusEffects(Ordering<MobEffectInstance> ordering,
			Iterable<MobEffectInstance> activeEffects, Operation<List<MobEffectInstance>> original,
			@Local(argsOnly = true) GuiGraphicsExtractor graphics) {
		if (HudScale.STATUS_EFFECT.isUnchanged()) {
			return original.call(ordering, activeEffects);
		}

		int beneficial = 0;
		int harmful = 0;
		List<MobEffectInstance> visible = null;
		int capacity = activeEffects instanceof Collection<?> collection ? collection.size() : 4;
		for (MobEffectInstance effect : activeEffects) {
			if (effect.showIcon()) {
				if (visible == null) {
					visible = new ArrayList<>(capacity);
				}
				visible.add(effect);
				if (effect.getEffect().value().isBeneficial()) {
					beneficial++;
				} else {
					harmful++;
				}
			}
		}
		if (visible == null) {
			return List.of();
		}

		visible.sort(ordering);
		// Keep the first background's top-right corner fixed, including the demo timer's 15-unit offset.
		int top = minecraft.isDemo() ? 16 : 1;
		float ratio = HudLayout.fitStatusEffects(beneficial, harmful, top,
				graphics.guiWidth(), graphics.guiHeight(), HudScale.STATUS_EFFECT.getRatio(minecraft));
		if (ratio != 1.0F) {
			graphics.pose().pushMatrix();
			graphics.pose().scaleAround(ratio, graphics.guiWidth() - 1, top);
			ogos$effectsPushed = true;
		}
		return visible;
	}

	@Inject(
			method = "extractTitle",
			at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;translate(FF)Lorg/joml/Matrix3x2f;",
					shift = At.Shift.AFTER)
	)
	private void scaleTitle(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		ogos$titleWidth = -1;
		ogos$subtitleWidth = -1;
		if (HudScale.TITLE.isUnchanged()) {
			return;
		}

		// Both lines share this centered pose before vanilla applies their individual scales.
		Font font = getFont();
		int titleWidth = font.width(title);
		boolean hasSubtitle = subtitle != null;
		int subtitleWidth = hasSubtitle ? font.width(subtitle) : 0;
		ogos$titleWidth = titleWidth;
		ogos$subtitleWidth = hasSubtitle ? subtitleWidth : -1;

		boolean hasBackdrop = minecraft.options.getBackgroundColor(0.0F) != 0;
		float ratio = HudLayout.fitTitle(titleWidth, hasSubtitle, subtitleWidth, hasBackdrop,
				graphics.guiWidth(), graphics.guiHeight(), HudScale.TITLE.getRatio(minecraft));
		if (ratio != 1.0F) {
			graphics.pose().scale(ratio, ratio);
		}
	}

	@WrapOperation(
			method = "extractTitle",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I")
	)
	private int reuseTitleWidth(Font font, FormattedText text, Operation<Integer> original) {
		if (text == title && ogos$titleWidth >= 0) {
			int width = ogos$titleWidth;
			ogos$titleWidth = -1;
			return width;
		}
		if (text == subtitle && ogos$subtitleWidth >= 0) {
			int width = ogos$subtitleWidth;
			ogos$subtitleWidth = -1;
			return width;
		}
		return original.call(font, text);
	}

	@WrapOperation(
			method = "extractOverlayMessage",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V")
	)
	private void scaleActionBar(GuiGraphicsExtractor graphics, Font font, Component message, int x, int y,
			int width, int color, Operation<Void> original) {
		if (HudScale.ACTION_BAR.isUnchanged()) {
			original.call(graphics, font, message, x, y, width, color);
			return;
		}

		float ratio = HudScale.ACTION_BAR.getRatio(minecraft);
		if (ratio == 1.0F) {
			original.call(graphics, font, message, x, y, width, color);
			return;
		}

		// Vanilla has already centered the pose. Keep the backdrop's lower edge above the item name.
		int backdropBottom = y + font.lineHeight + 2;
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		try {
			pose.scaleAround(ratio, 0, backdropBottom);
			original.call(graphics, font, message, x, y, width, color);
		} finally {
			pose.popMatrix();
		}
	}

	@WrapOperation(
			method = "extractTabList",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V")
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

	@WrapMethod(method = "displayScoreboardSidebar")
	private void restoreScoreboardTransform(GuiGraphicsExtractor graphics, Objective objective,
			Operation<Void> original) {
		if (HudScale.SCOREBOARD.isUnchanged()) {
			original.call(graphics, objective);
			return;
		}

		boolean previouslyPushed = ogos$scoreboardPushed;
		ogos$scoreboardPushed = false;
		try {
			original.call(graphics, objective);
		} finally {
			if (ogos$scoreboardPushed) {
				graphics.pose().popMatrix();
			}
			ogos$scoreboardPushed = previouslyPushed;
		}
	}

	@WrapOperation(
			method = "displayScoreboardSidebar",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V",
					ordinal = 0)
	)
	private void scaleScoreboard(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color,
			Operation<Void> original) {
		if (!HudScale.SCOREBOARD.isUnchanged()) {
			// Vanilla positions the sidebar relative to the right edge and the vertical midpoint.
			int guiWidth = graphics.guiWidth();
			int guiHeight = graphics.guiHeight();
			int contentWidth = Math.max(0, guiWidth - x1 - 5);
			int entriesCount = Math.max(0, (guiHeight / 2 - y1 - 10) / 6);
			float ratio = HudLayout.fitScoreboard(contentWidth, entriesCount,
					guiWidth, guiHeight, HudScale.SCOREBOARD.getRatio(minecraft));
			if (ratio != 1.0F) {
				graphics.pose().pushMatrix();
				graphics.pose().scaleAround(ratio, guiWidth, guiHeight / 2);
				ogos$scoreboardPushed = true;
			}
		}
		original.call(graphics, x1, y1, x2, y2, color);
	}
}
