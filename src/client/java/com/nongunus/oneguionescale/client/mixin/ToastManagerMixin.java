package com.nongunus.oneguionescale.client.mixin;

import com.mojang.blaze3d.platform.Window;
import com.nongunus.oneguionescale.client.HudLayout;
import com.nongunus.oneguionescale.client.HudScale;
import com.nongunus.oneguionescale.client.ToastLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ToastManager.class)
public abstract class ToastManagerMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private List<ToastLayout> visibleToasts;

	@Inject(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;nextStratum()V")
	)
	private void fitVisibleToasts(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (!HudScale.TOAST.isUnchanged()) {
			Window window = minecraft.getWindow();
			ToastLayout.fitStack(visibleToasts, HudLayout.viewportWidth(window), HudLayout.viewportHeight(window),
					HudScale.TOAST.getRatio(minecraft));
		}
	}
}
