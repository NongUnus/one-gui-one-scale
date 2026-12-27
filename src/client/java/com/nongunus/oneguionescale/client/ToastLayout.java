package com.nongunus.oneguionescale.client;

import net.minecraft.client.gui.components.toasts.Toast;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public interface ToastLayout {
	Toast ogos$toast();

	int ogos$firstSlotIndex();

	void ogos$setTop(int top);

	void ogos$setRatio(float ratio);

	static void fitStack(List<? extends ToastLayout> stack, int width, int height, float ratio) {
		// A new toast can fill an earlier slot. Keep vanilla's render order intact.
		var ordered = new ArrayList<>(stack);
		ordered.sort(Comparator.comparingInt(ToastLayout::ogos$firstSlotIndex));
		int bottom = 0;
		for (ToastLayout entry : ordered) {
			// A system toast can grow after its slots were allocated.
			int top = Math.max(entry.ogos$firstSlotIndex() * Toast.SLOT_HEIGHT, bottom);
			entry.ogos$setTop(top);
			Toast toast = entry.ogos$toast();
			bottom = top + toast.height();
			ratio = fit(toast.width(), bottom, width, height, ratio);
		}
		// A common ratio keeps adjacent slots aligned even when only one toast needs shrinking.
		for (ToastLayout entry : stack) {
			entry.ogos$setRatio(ratio);
		}
	}

	static float fit(int toastWidth, int bottom, int width, int height, float ratio) {
		float widthLimit = (float) width / toastWidth;
		float heightLimit = (float) height / bottom;
		return Math.min(ratio, Math.min(widthLimit, heightLimit));
	}
}
