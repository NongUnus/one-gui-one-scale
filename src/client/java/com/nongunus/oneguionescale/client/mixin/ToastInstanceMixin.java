package com.nongunus.oneguionescale.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import com.nongunus.oneguionescale.client.ToastLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.NowPlayingToast;
import net.minecraft.client.gui.components.toasts.Toast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager$ToastInstance")
public abstract class ToastInstanceMixin implements ToastLayout {
	@Shadow @Final private Toast toast;
	@Shadow @Final private int firstSlotIndex;
	@Unique private int ogos$stackTop;
	@Unique private float ogos$stackRatio = 1.0F;

	@Override
	public Toast ogos$toast() {
		return toast;
	}

	@Override
	public int ogos$firstSlotIndex() {
		return firstSlotIndex;
	}

	@Override
	public void ogos$setTop(int top) {
		ogos$stackTop = top;
	}

	@Override
	public void ogos$setRatio(float ratio) {
		ogos$stackRatio = ratio;
	}

	@Inject(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;",
					shift = At.Shift.AFTER)
	)
	private void scaleToast(GuiGraphicsExtractor graphics, int screenWidth, CallbackInfo ci) {
		if (HudScale.TOAST.isUnchanged()) {
			return;
		}

		// Now Playing is outside the regular stack and enters from the left.
		boolean nowPlaying = toast instanceof NowPlayingToast;
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		float ratio = nowPlaying
				? ToastLayout.fit(toast.width(), toast.height(), HudLayout.viewportWidth(window),
						HudLayout.viewportHeight(window), HudScale.TOAST.getRatio(minecraft))
				: ogos$stackRatio;
		if (!nowPlaying) {
			// The slide animation uses the integer screen width, including its fractional overhang.
			float offset = HudLayout.rightEdgeOffset(screenWidth, HudLayout.viewportWidth(window), 0);
			if (offset != 0.0F) {
				graphics.pose().translate(offset, 0);
			}
		}
		if (ratio != 1.0F) {
			graphics.pose().scaleAround(ratio, nowPlaying ? 0 : screenWidth, 0);
		}
	}

	@ModifyExpressionValue(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/Toast;yPos(I)F")
	)
	private float positionToast(float original) {
		return HudScale.TOAST.isUnchanged() || toast instanceof NowPlayingToast ? original : ogos$stackTop;
	}
}
