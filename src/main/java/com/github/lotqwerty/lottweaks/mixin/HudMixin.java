package com.github.lotqwerty.lottweaks.mixin;

import com.github.lotqwerty.lottweaks.LotTweaks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class HudMixin {
	@Inject(at = @At("TAIL"), method = "renderCrosshair")
	private void renderCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		LotTweaks.ROTATE_KEY.render(context, tickCounter);
	}
}
