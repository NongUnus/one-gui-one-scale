package com.nongunus.oneguionescale.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToastLayoutTest {
	@Test
	void fitsWideToastOnSmallWindowWithoutChangingRequestedScale() {
		var toast = new Entry(230, 32, 0);
		float requested = 4.0F;
		ToastLayout.fitStack(List.of(toast), 320, 240, requested);
		assertEquals(320.0F / 230, toast.ratio);
		assertEquals(0.0F, toast.left(320, 1.0F), 0.001F);
		assertEquals(320.0F, toast.left(320, 0.0F));
		assertEquals(160.0F, toast.left(320, 0.5F), 0.001F);

		ToastLayout.fitStack(List.of(toast), 1280, 720, requested);
		assertEquals(requested, toast.ratio);
		assertEquals(360.0F, toast.left(1280, 1.0F));
	}

	@Test
	void fitsFiveSlotsAtOneScaleWhenHeightIsLimiting() {
		var stack = List.of(new Entry(160, 32, 0), new Entry(160, 32, 1), new Entry(160, 32, 2),
				new Entry(160, 32, 3), new Entry(160, 32, 4));
		ToastLayout.fitStack(stack, 480, 240, 8.0F);
		for (Entry toast : stack) {
			assertEquals(1.5F, toast.ratio);
			assertEquals(240.0F, toast.left(480, 1.0F));
			assertEquals(48.0F * toast.slot, toast.yPos(toast.slot) * toast.ratio);
			assertTrue(toast.bottom() <= 240);
		}
		assertEquals(240.0F, stack.getLast().bottom());
	}

	@Test
	void accountsForActualHeightAtNonzeroSlotAndKeepsNeighborsAligned() {
		var first = new Entry(160, 32, 0);
		var tall = new Entry(190, 56, 1);
		var last = new Entry(160, 32, 3);
		ToastLayout.fitStack(List.of(first, tall, last), 640, 240, 3.0F);
		assertEquals(240.0F / 128, first.ratio);
		assertEquals(first.ratio, tall.ratio);
		assertEquals(first.ratio, last.ratio);
		assertTrue(tall.bottom() <= 240);
		assertEquals(240.0F, last.bottom());

		// The tall toast can occupy the last two slots. Its bottom is 4 * 56, not 5 * 32.
		var atEnd = new Entry(190, 56, 3);
		ToastLayout.fitStack(List.of(first, atEnd), 640, 240, 3.0F);
		assertEquals(240.0F / 224, atEnd.ratio);
		assertEquals(atEnd.ratio, first.ratio);
		assertEquals(240.0F, atEnd.bottom(), 0.001F);
	}

	@Test
	void wideToastLimitsEntireStackAndRemovingItRestoresScale() {
		var normal = new Entry(160, 32, 0);
		var wide = new Entry(230, 32, 1);
		ToastLayout.fitStack(List.of(normal, wide), 320, 240, 2.0F);
		assertEquals(320.0F / 230, normal.ratio);
		assertEquals(normal.ratio, wide.ratio);
		assertEquals(0.0F, wide.left(320, 1.0F), 0.001F);
		ToastLayout.fitStack(List.of(normal), 320, 240, 2.0F);
		assertEquals(2.0F, normal.ratio);
	}

	@Test
	void fitsLeftAnchoredToastIndependentlyAndPreservesSmallerScale() {
		var music = new Entry(400, 30, 0);
		assertEquals(0.8F, ToastLayout.fit(music, 0, 320, 240, 3.0F));
		assertEquals(0.5F, ToastLayout.fit(music, 0, 320, 240, 0.5F));
	}

	private static final class Entry implements ToastLayout, Toast {
		private final int width;
		private final int height;
		private final int slot;
		private float ratio;

		Entry(int width, int height, int slot) {
			this.width = width;
			this.height = height;
			this.slot = slot;
		}

		float left(int screenWidth, float visiblePortion) {
			return screenWidth + (xPos(screenWidth, visiblePortion) - screenWidth) * ratio;
		}

		float bottom() {
			return (yPos(slot) + height) * ratio;
		}

		@Override public int width() { return width; }
		@Override public int height() { return height; }
		@Override public Toast ogos$toast() { return this; }
		@Override public int ogos$firstSlotIndex() { return slot; }
		@Override public void ogos$setRatio(float ratio) { this.ratio = ratio; }
		@Override public Visibility getWantedVisibility() { throw new UnsupportedOperationException(); }
		@Override public void update(ToastManager manager, long time) { throw new UnsupportedOperationException(); }
		@Override public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long time) {
			throw new UnsupportedOperationException();
		}
	}
}
