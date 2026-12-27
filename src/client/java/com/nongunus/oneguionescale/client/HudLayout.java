package com.nongunus.oneguionescale.client;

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

	public static float fitScoreboard(int contentWidth, int entriesCount,
			int guiWidth, int guiHeight, float requestedRatio) {
		int entries = Math.max(0, entriesCount);
		int totalWidth = Math.max(0, contentWidth) + 5;
		int below = (entries * FONT_LINE_HEIGHT) / 3;
		int above = (entries + 1) * FONT_LINE_HEIGHT + 1 - below;
		int anchorY = guiHeight / 2;

		float ratio = fitExtent(totalWidth, guiWidth, requestedRatio);
		ratio = fitExtent(above, anchorY, ratio);
		ratio = fitExtent(below, guiHeight - anchorY, ratio);
		return ratio;
	}

	public static float fitTitle(int titleWidth, boolean hasSubtitle, int subtitleWidth,
			boolean hasBackdrop, int guiWidth, int guiHeight, float requestedRatio) {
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

		int centerX = guiWidth / 2;
		int centerY = guiHeight / 2;
		float ratio = fitExtent(left, centerX, requestedRatio);
		ratio = fitExtent(right, guiWidth - centerX, ratio);
		ratio = fitExtent(above, centerY, ratio);
		ratio = fitExtent(below, guiHeight - centerY, ratio);
		return ratio;
	}

	public static float fitSubtitles(int maxWidth, int rows, int guiWidth, int guiHeight, float requestedRatio) {
		int safeRows = Math.max(0, rows);
		int boxWidth = (Math.max(0, maxWidth) / 2) * 2 + 2;
		int boxHeight = safeRows * (FONT_LINE_HEIGHT + 1);

		float ratio = fitExtent(boxWidth, guiWidth - 1, requestedRatio);
		ratio = fitExtent(boxHeight, guiHeight - 30, ratio);
		return ratio;
	}

	public static float fitStatusEffects(int beneficialCount, int harmfulCount, int top,
			int guiWidth, int guiHeight, float requestedRatio) {
		int maxCols = Math.max(Math.max(0, beneficialCount), Math.max(0, harmfulCount));
		if (maxCols <= 0) {
			return fitExtent(0.0F, 0.0F, requestedRatio);
		}
		int width = 25 * maxCols - 1;
		int height = harmfulCount > 0 ? 50 : 24;

		float ratio = fitExtent(width, guiWidth - 1, requestedRatio);
		ratio = fitExtent(height, guiHeight - top, ratio);
		return ratio;
	}
}
