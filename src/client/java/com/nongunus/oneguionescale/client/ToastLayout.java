package com.nongunus.oneguionescale.client;

import net.minecraft.client.gui.components.toasts.Toast;

import java.util.List;

public interface ToastLayout {
	Toast ogos$toast();

	int ogos$firstSlotIndex();

	void ogos$setRatio(float ratio);

	static void fitStack(List<? extends ToastLayout> stack, int width, int height, float ratio) {
		// A common ratio keeps adjacent slots aligned even when only one toast needs shrinking.
		for (ToastLayout entry : stack) {
			ratio = fit(entry.ogos$toast(), entry.ogos$firstSlotIndex(), width, height, ratio);
		}
		for (ToastLayout entry : stack) {
			entry.ogos$setRatio(ratio);
		}
	}

	static float fit(Toast toast, int firstSlotIndex, int width, int height, float ratio) {
		// Vanilla uses each toast's own height for yPos, even though it allocates 32-unit slots.
		float bottom = toast.yPos(firstSlotIndex) + toast.height();
		float widthLimit = (float) width / toast.width();
		float heightLimit = height / bottom;
		return Math.min(ratio, Math.min(widthLimit, heightLimit));
	}
}
