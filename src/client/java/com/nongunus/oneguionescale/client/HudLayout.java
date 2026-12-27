package com.nongunus.oneguionescale.client;

import com.mojang.blaze3d.platform.Window;

public final class HudLayout {
	private static final int FONT_LINE_HEIGHT = 9;
	private static final int BACKDROP_PADDING = 2;

	private HudLayout() {
	}

	public static int scaledDimension(int framebufferSize, int scale) {
		if (framebufferSize <= 0 || scale <= 0) {
			return 0;
		}
		return Math.ceilDiv(framebufferSize, scale);
	}

	// GuiRenderer projects the framebuffer at its exact size. Window rounds up for layout.
	public static float viewportWidth(Window window) {
		return (float) window.getWidth() / Math.max(1, window.getGuiScale());
	}

	public static float viewportHeight(Window window) {
		return (float) window.getHeight() / Math.max(1, window.getGuiScale());
	}

	// A right-anchored overlay can extend past the projected edge even after
	// fitting its width. Only correct the part outside the framebuffer.
	public static float rightEdgeOffset(int guiWidth, float viewportWidth, float inset) {
		return Math.min(0.0F, viewportWidth - (guiWidth - inset));
	}

	public static int playerListRows(int playerCount) {
		int count = Math.max(0, playerCount);
		int rows = count;
		int cols = 1;
		while (rows > 20) {
			cols++;
			rows = (count + cols - 1) / cols;
		}
		return rows;
	}

	public static float fitExtent(float extent, float available, float requestedRatio) {
		if (!Float.isFinite(requestedRatio) || requestedRatio <= 0.0F) {
			return 1.0F;
		}
		if (!Float.isFinite(extent) || !Float.isFinite(available) || extent <= 0.0F || available <= 0.0F) {
			return requestedRatio;
		}
		float limit = available / extent;
		if (!Float.isFinite(limit) || limit <= 0.0F) {
			return requestedRatio;
		}
		return Math.min(requestedRatio, limit);
	}

	public static float fitPlayerList(int screenWidth, int maxLineWidth, int rows,
			boolean hasHeader, int headerLines, boolean hasFooter, int footerLines,
			float availableWidth, float availableHeight) {
		int bottom = 10;
		if (hasHeader) {
			bottom += Math.max(0, headerLines) * FONT_LINE_HEIGHT + 1;
		}
		bottom += Math.max(0, rows) * FONT_LINE_HEIGHT;
		if (hasFooter) {
			bottom += 1 + Math.max(0, footerLines) * FONT_LINE_HEIGHT;
		}

		float anchorX = Math.max(0, screenWidth) / 2;
		float halfSpan = Math.max(0, maxLineWidth) / 2 + 1;
		float fit = fitExtent(halfSpan, anchorX, 1.0F);
		fit = fitExtent(halfSpan, availableWidth - anchorX, fit);
		fit = fitExtent(bottom, availableHeight, fit);
		return fit;
	}

	// Vanilla measures the names before it caps slotWidth. Keep the widest name in
	// each column, since the last column need not contain the widest name overall.
	public static final class PlayerList {
		private final int rows;
		private final int[] nameWidths;
		private int players;
		private int maxNameWidth;
		private int lastScoreColumn = -1;

		public PlayerList(int playerCount) {
			rows = playerListRows(playerCount);
			nameWidths = new int[rows == 0 ? 0 : Math.ceilDiv(playerCount, rows)];
		}

		public int rows() {
			return rows;
		}

		public void addName(int width) {
			int column = players++ / rows;
			nameWidths[column] = Math.max(nameWidths[column], width);
			maxNameWidth = Math.max(maxNameWidth, width);
		}

		public void markScore() {
			lastScoreColumn = (players - 1) / rows;
		}

		public float fitText(float fit, int anchorX, float availableWidth, int firstX,
				int slotWidth, boolean showHead, int widthForScore) {
			int headWidth = showHead ? 9 : 0;
			int nameX = firstX + headWidth;
			int right = firstX;
			for (int width : nameWidths) {
				right = Math.max(right, nameX + width);
				nameX += slotWidth + 5;
			}
			// Scores are right-aligned in a shared field after the widest name.
			if (lastScoreColumn >= 0 && widthForScore > 5) {
				int scoreRight = firstX + lastScoreColumn * (slotWidth + 5)
						+ headWidth + maxNameWidth + 1 + widthForScore;
				right = Math.max(right, scoreRight);
			}
			return fitExtent(right - anchorX, availableWidth - anchorX, fit);
		}
	}

	public static float fitScoreboard(int contentWidth, int entriesCount,
			float viewportWidth, float viewportHeight, float requestedRatio) {
		int entries = Math.max(0, entriesCount);
		int totalWidth = Math.max(0, contentWidth) + 5;
		int below = (entries * FONT_LINE_HEIGHT) / 3;
		int above = (entries + 1) * FONT_LINE_HEIGHT + 1 - below;
		int anchorY = (int) Math.ceil(viewportHeight) / 2;

		float ratio = fitExtent(totalWidth, viewportWidth, requestedRatio);
		ratio = fitExtent(above, anchorY, ratio);
		ratio = fitExtent(below, viewportHeight - anchorY, ratio);
		return ratio;
	}

	public static float fitTitle(int titleWidth, boolean hasSubtitle, int subtitleWidth,
			boolean hasBackdrop, float viewportWidth, float viewportHeight, float requestedRatio) {
		int pad = hasBackdrop ? BACKDROP_PADDING : 0;
		int safeTitleWidth = Math.max(0, titleWidth);
		int safeSubtitleWidth = hasSubtitle ? Math.max(0, subtitleWidth) : 0;

		int left = (safeTitleWidth / 2 + pad) * 4;
		int right = (safeTitleWidth - safeTitleWidth / 2 + pad) * 4;
		int above = (10 + pad) * 4;
		int below = Math.max(0, (pad - 1) * 4);

		if (hasSubtitle) {
			left = Math.max(left, (safeSubtitleWidth / 2 + pad) * 2);
			right = Math.max(right, (safeSubtitleWidth - safeSubtitleWidth / 2 + pad) * 2);
			below = Math.max(below, (5 + FONT_LINE_HEIGHT + pad) * 2);
		}

		int centerX = (int) Math.ceil(viewportWidth) / 2;
		int centerY = (int) Math.ceil(viewportHeight) / 2;
		float ratio = fitExtent(left, centerX, requestedRatio);
		ratio = fitExtent(right, viewportWidth - centerX, ratio);
		ratio = fitExtent(above, centerY, ratio);
		ratio = fitExtent(below, viewportHeight - centerY, ratio);
		return ratio;
	}

	public static float fitSubtitles(int maxWidth, int rows, float viewportWidth, float viewportHeight,
			float requestedRatio) {
		int safeRows = Math.max(0, rows);
		int boxWidth = (Math.max(0, maxWidth) / 2) * 2 + 2;
		int boxHeight = safeRows * (FONT_LINE_HEIGHT + 1);

		float ratio = fitExtent(boxWidth, viewportWidth - 1, requestedRatio);
		ratio = fitExtent(boxHeight, viewportHeight - 30, ratio);
		return ratio;
	}

	public static float fitStatusEffects(int beneficialCount, int harmfulCount, int top,
			float viewportWidth, float viewportHeight, float requestedRatio) {
		int maxCols = Math.max(Math.max(0, beneficialCount), Math.max(0, harmfulCount));
		if (maxCols <= 0) {
			return fitExtent(0.0F, 0.0F, requestedRatio);
		}
		int width = 25 * maxCols - 1;
		int height = harmfulCount > 0 ? 50 : 24;

		float ratio = fitExtent(width, viewportWidth - 1, requestedRatio);
		ratio = fitExtent(height, viewportHeight - top, ratio);
		return ratio;
	}
}
