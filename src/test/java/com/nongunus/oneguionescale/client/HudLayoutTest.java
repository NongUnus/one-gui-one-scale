package com.nongunus.oneguionescale.client;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.nongunus.oneguionescale.client.mixin.HudMixin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayoutTest {
	@Test
	void scaledDimensionMatchesWindowCeilingAcrossOddAndResizedFramebuffers() {
		int[] widths = {320, 480, 640, 853, 854, 855, 1279, 1280, 1281, 1919, 1920, 2559};
		for (int width : widths) {
			for (int scale = 1; scale <= 8; scale++) {
				int expected = (int) Math.ceil((double) width / scale);
				assertEquals(expected, HudLayout.scaledDimension(width, scale));
			}
		}

		// Odd widths like 855 at scale 4 and 1919 at scale 5 match vanilla's centered midpoint.
		int width855 = HudLayout.scaledDimension(855, 4);
		assertEquals(214, width855);
		assertEquals(428, (width855 / 2) * 4);

		int width1919 = HudLayout.scaledDimension(1919, 5);
		assertEquals(384, width1919);
		assertEquals(960, (width1919 / 2) * 5);

		assertEquals(0, HudLayout.scaledDimension(0, 4));
		assertEquals(0, HudLayout.scaledDimension(855, 0));
		assertEquals(0, HudLayout.scaledDimension(-10, 2));
	}

	@Test
	void playerListFitsTallContentAndRestoresScaleWhenSpaceReturns() {
		// 20 rows + 5 header lines + 5 footer lines = 10 + 46 + 180 + 46 = 282 local units.
		float fit = HudLayout.fitPlayerList(480, 300, 20, true, 5, true, 5, 480.0F, 270.0F);
		assertEquals(270.0F / 282.0F, fit, 0.0001F);
		assertEquals(270.0F, 282.0F * fit, 0.001F);

		// Restores full requested scale (fit == 1.0F) once space returns.
		assertEquals(1.0F, HudLayout.fitPlayerList(480, 300, 10, true, 2, true, 2, 480.0F, 270.0F));
		assertEquals(1.0F, HudLayout.fitPlayerList(480, 300, 20, true, 5, true, 5, 480.0F, 360.0F));
	}

	@Test
	void cappedFourColumnListFitsTheLastNameAtScaleTwoOn640By480() {
		int framebufferWidth = 640;
		int framebufferHeight = 480;
		int globalScale = 1;
		int playerScale = 2;
		int screenWidth = HudLayout.scaledDimension(framebufferWidth, playerScale);
		float availableWidth = (float) framebufferWidth / playerScale;
		var players = new HudLayout.PlayerList(80);
		for (int player = 0; player < 80; player++) {
			players.addName(player == 79 ? 100 : 40);
		}
		assertEquals(20, players.rows());
		int slotWidth = (screenWidth - 50) / 4;
		int columnsWidth = 4 * slotWidth + 3 * 5;
		int anchorX = screenWidth / 2;
		int firstX = anchorX - columnsWidth / 2;
		int nameRight = firstX + 3 * (slotWidth + 5) + 9 + 100;
		assertEquals(344, nameRight);
		float backgroundFit = HudLayout.fitPlayerList(screenWidth, columnsWidth, players.rows(),
				false, 0, false, 0, availableWidth, (float) framebufferHeight / playerScale);
		assertEquals(1.0F, backgroundFit);
		float fit = players.fitText(backgroundFit, anchorX, availableWidth, firstX, slotWidth, true, 0);
		assertEquals(160.0F / 184, fit, 0.0001F);
		float projectedRight = (anchorX + (nameRight - anchorX) * fit) * playerScale / globalScale;
		assertEquals(framebufferWidth, projectedRight, 0.001F);

		// A wider framebuffer restores the requested scale, even with the same names.
		assertEquals(1.0F, players.fitText(1.0F, 240, 480, 19, 107, true, 0));
	}

	@Test
	void playerListUsesEachColumnsNamesAndOnlyColumnsWithRenderedScores() {
		var players = new HudLayout.PlayerList(80);
		for (int player = 0; player < 80; player++) {
			players.addName(player == 0 ? 100 : 40);
			if (player == 59) {
				players.markScore();
			}
		}
		// The widest name is in column zero. The last score ends at 163 + 9 + 100 + 1 + 40.
		assertEquals(1.0F, players.fitText(1.0F, 160, 320, 19, 67, true, 40));
		// The 90-unit heart field reaches x=363, even though the last name fits.
		assertEquals(160.0F / 203, players.fitText(1.0F, 160, 320, 19, 67, true, 90), 0.0001F);
		assertEquals(160.0F / 194, players.fitText(1.0F, 160, 320, 19, 67, false, 90), 0.0001F);
	}

	@Test
	void scoreInFinalColumnUsesVanillasSharedScoreField() {
		var players = new HudLayout.PlayerList(80);
		for (int player = 0; player < 80; player++) {
			players.addName(player == 0 ? 100 : 40);
			if (player == 79) {
				players.markScore();
			}
		}
		// The right-aligned score ends at 235 + 9 + 100 + 1 + 40 = 385.
		assertEquals(160.0F / 225, players.fitText(1.0F, 160, 320, 19, 67, true, 40), 0.0001F);
		assertEquals(0.5F, players.fitText(0.5F, 160, 320, 19, 67, true, 40));
	}

	@Test
	void playerListRowsMatchVanillaColumnWrapping() {
		assertEquals(0, HudLayout.playerListRows(-1));
		assertEquals(0, HudLayout.playerListRows(0));
		assertEquals(1, HudLayout.playerListRows(1));
		assertEquals(20, HudLayout.playerListRows(20));
		assertEquals(11, HudLayout.playerListRows(21));
		assertEquals(20, HudLayout.playerListRows(40));
		assertEquals(14, HudLayout.playerListRows(41));
		assertEquals(20, HudLayout.playerListRows(60));
		assertEquals(16, HudLayout.playerListRows(61));
		assertEquals(20, HudLayout.playerListRows(80));
	}

	@Test
	void playerListFitsOddFramebufferWidthAndEmptyHeaderFooterSeparators() {
		// Framebuffer 853 at scale 4 -> screenWidth = 214, anchorX = 107, right space = 106.25.
		int screenWidth = HudLayout.scaledDimension(853, 4);
		float availableWidth = 853.0F / 4.0F;
		float fit = HudLayout.fitPlayerList(screenWidth, 212, 5, false, 0, false, 0, availableWidth, 240.0F);
		assertEquals(106.25F / 107.0F, fit, 0.0001F);
		assertTrue(107.0F + 107.0F * fit <= availableWidth + 0.001F);
		assertTrue(107.0F - 107.0F * fit >= 0.0F);

		// Empty non-null header and footer still add 1-unit vertical separators in vanilla.
		// bottom = 10 + 1 + 20 * 9 + 1 = 192.
		float emptyFit = HudLayout.fitPlayerList(320, 100, 20, true, 0, true, 0, 320.0F, 180.0F);
		assertEquals(180.0F / 192.0F, emptyFit, 0.0001F);
	}

	@Test
	void scoreboardFitsWidthAndHeightAndRestoresScale() {
		// Wide sidebar: total width = 220 + 5 = 225.
		float wideFit = HudLayout.fitScoreboard(220, 5, 400, 300, 2.0F);
		assertEquals(400.0F / 225.0F, wideFit, 0.0001F);
		assertEquals(0.0F, 400.0F - 225.0F * wideFit, 0.001F);

		// Tall 15-entry sidebar on short screen: above = 16 * 9 + 1 - 45 = 100, anchorY = 120.
		float tallFit = HudLayout.fitScoreboard(80, 15, 400, 240, 2.0F);
		assertEquals(120.0F / 100.0F, tallFit, 0.0001F);
		assertEquals(0.0F, 120.0F - 100.0F * tallFit, 0.001F);

		// Title-only (0 entries): above = 10, below = 0.
		assertEquals(2.0F, HudLayout.fitScoreboard(50, 0, 400, 240, 2.0F));
		// Window grows -> requested ratio restored.
		assertEquals(2.0F, HudLayout.fitScoreboard(220, 15, 960, 540, 2.0F));
	}

	@Test
	void titleAndSubtitleFitTogetherWithAndWithoutBackdrop() {
		// Wide title (120px at 4x -> half = 240px each side) in 640px wide screen (center = 320).
		float titleFit = HudLayout.fitTitle(120, true, 80, false, 640, 360, 2.0F);
		assertEquals(320.0F / 240.0F, titleFit, 0.0001F);

		// With 2px backdrop padding per side: (60 + 2) * 4 = 248px each side.
		float backdropFit = HudLayout.fitTitle(120, true, 80, true, 640, 360, 2.0F);
		assertEquals(320.0F / 248.0F, backdropFit, 0.0001F);

		// Wide subtitle (250px at 2x -> half = 250px) limits both lines even when title is short.
		float subtitleFit = HudLayout.fitTitle(40, true, 250, false, 640, 360, 2.0F);
		assertEquals(320.0F / 250.0F, subtitleFit, 0.0001F);

		// Short screen vertical fit: above = 48 with backdrop, centerY = 72 -> 72 / 48 = 1.5.
		float heightFit = HudLayout.fitTitle(20, false, 0, true, 640, 144, 2.0F);
		assertEquals(1.5F, heightFit, 0.0001F);

		// Restores requested scale when space returns.
		assertEquals(2.0F, HudLayout.fitTitle(120, true, 80, true, 1280, 720, 2.0F));
	}

	@Test
	void subtitlesFitHorizontalAndVerticalBoundsAndRestoreScale() {
		// Long caption: maxWidth = 200 -> boxWidth = 202, availableX = 319.
		float wideFit = HudLayout.fitSubtitles(200, 3, 320, 240, 2.0F);
		assertEquals(319.0F / 202.0F, wideFit, 0.0001F);

		// Many simultaneous captions: 20 rows -> height = 200, availableY = 240 - 30 = 210.
		float tallFit = HudLayout.fitSubtitles(80, 20, 640, 240, 2.0F);
		assertEquals(210.0F / 200.0F, tallFit, 0.0001F);
		assertEquals(0.0F, (240 - 30) - 200.0F * tallFit, 0.001F);

		// Fewer captions restore requested scale.
		assertEquals(2.0F, HudLayout.fitSubtitles(80, 5, 640, 240, 2.0F));
	}

	@Test
	void statusEffectsFitRowsAndDemoOffsetAndRestoreScale() {
		// 15 beneficial effects -> width = 25 * 15 - 1 = 374, availableX = 639.
		float wideFit = HudLayout.fitStatusEffects(15, 0, 1, 640, 360, 2.0F);
		assertEquals(639.0F / 374.0F, wideFit, 0.0001F);

		// Harmful row + demo offset (top = 16): height = 50, availableY = 120 - 16 = 104.
		float tallFit = HudLayout.fitStatusEffects(1, 2, 16, 640, 120, 3.0F);
		assertEquals(104.0F / 50.0F, tallFit, 0.0001F);
		assertEquals(120.0F, 16.0F + 50.0F * tallFit, 0.001F);

		// Fewer effects restore requested scale.
		assertEquals(2.0F, HudLayout.fitStatusEffects(4, 1, 1, 640, 360, 2.0F));
	}

	@Test
	void statusEffectWrapperUsesTheOriginalOperationsFilteredList() throws ReflectiveOperationException {
		var handler = HudMixin.class.getDeclaredMethod("scaleStatusEffects", Ordering.class, Iterable.class,
				Operation.class, GuiGraphicsExtractor.class);
		handler.setAccessible(true);
		var ordering = Ordering.<MobEffectInstance>natural().reverse();
		var effects = new ArrayList<MobEffectInstance>();
		var filtered = new ArrayList<MobEffectInstance>();
		Operation<List<MobEffectInstance>> original = arguments -> {
			assertSame(ordering, arguments[0]);
			assertSame(effects, arguments[1]);
			return filtered;
		};

		int saved = HudScale.STATUS_EFFECT.getValue();
		try {
			HudScale.STATUS_EFFECT.setValue(2);
			// A wrapper that filters out every icon must also skip window and pose access.
			assertSame(filtered, handler.invoke(new HudMixin() {}, ordering, effects, original, null));
		} finally {
			HudScale.STATUS_EFFECT.setValue(saved);
		}
	}

	@Test
	void titleUsesIntegerAnchorAndFractionalRightEdgeAt1280By720() {
		float viewportWidth = 1280.0F / 3;
		float viewportHeight = 720.0F / 3;
		int anchorX = HudLayout.scaledDimension(1280, 3) / 2;
		float fit = HudLayout.fitTitle(103, false, 0, true, viewportWidth, viewportHeight, 1.0F);
		assertEquals(213, anchorX);
		assertEquals((viewportWidth - anchorX) / 216, fit, 0.0001F);
		assertEquals(1280.0F, (anchorX + 216 * fit) * 3, 0.001F);
		// A width adjusted by another mod at the subtitle call also limits both lines.
		float subtitleFit = HudLayout.fitTitle(20, true, 220, true, viewportWidth, viewportHeight, 1.0F);
		assertEquals(anchorX / 224.0F, subtitleFit, 0.0001F);
	}

	@Test
	void fractionalViewportConstrainsSidebarsCaptionsAndEffects() {
		float width = 1280.0F / 3;
		float height = 721.0F / 3;
		assertEquals(width / 427, HudLayout.fitScoreboard(422, 1, width, height, 1.0F), 0.0001F);
		assertEquals((width - 1) / 426, HudLayout.fitSubtitles(424, 1, width, height, 1.0F), 0.0001F);
		assertEquals((height - 30) / 220, HudLayout.fitSubtitles(40, 22, width, height, 1.0F), 0.0001F);
		assertEquals((width - 1) / 424, HudLayout.fitStatusEffects(17, 0, 1, width, height, 2.0F), 0.0001F);
		assertEquals((height - 16) / 50, HudLayout.fitStatusEffects(1, 1, 16, width, height, 5.0F), 0.0001F);

		// A small sidebar's scaled one-unit margin can be smaller than the overhang.
		assertEquals(-0.25F, HudLayout.rightEdgeOffset(321, 320.25F, 0.5F));
		assertEquals(0.0F, HudLayout.rightEdgeOffset(321, 320.25F, 1.0F));
	}

	@Test
	void effectiveRatiosAreAlwaysFiniteStrictlyPositiveAndNeverInflated() {
		float[] candidates = {
				HudLayout.fitExtent(0.0F, 0.0F, 2.0F),
				HudLayout.fitExtent(-5.0F, 100.0F, 2.0F),
				HudLayout.fitExtent(100.0F, 0.0F, 2.0F),
				HudLayout.fitExtent(100.0F, -10.0F, 2.0F),
				HudLayout.fitExtent(100.0F, 200.0F, Float.NaN),
				HudLayout.fitExtent(100.0F, 200.0F, Float.POSITIVE_INFINITY),
				HudLayout.fitExtent(100.0F, 200.0F, 0.0F),
				HudLayout.fitExtent(100.0F, 200.0F, -1.0F),
				HudLayout.fitExtent(Float.MAX_VALUE, 1.0F, 2.0F),
				HudLayout.fitPlayerList(0, 0, 0, false, 0, false, 0, 0.0F, 0.0F),
				HudLayout.fitScoreboard(0, 0, 0, 0, 2.0F),
				HudLayout.fitTitle(0, false, 0, false, 0, 0, 2.0F),
				HudLayout.fitSubtitles(0, 0, 0, 20, 2.0F),
				HudLayout.fitStatusEffects(0, 0, 16, 0, 10, 2.0F)
		};
		for (float ratio : candidates) {
			assertTrue(Float.isFinite(ratio) && ratio > 0.0F, "Expected finite positive ratio, got " + ratio);
		}

		// Never inflates a smaller requested ratio.
		assertEquals(0.5F, HudLayout.fitScoreboard(40, 2, 1920, 1080, 0.5F));
		assertEquals(0.5F, HudLayout.fitTitle(40, false, 0, false, 1920, 1080, 0.5F));
		assertEquals(0.5F, HudLayout.fitSubtitles(40, 2, 1920, 1080, 0.5F));
		assertEquals(0.5F, HudLayout.fitStatusEffects(2, 0, 1, 1920, 1080, 0.5F));
	}
}
