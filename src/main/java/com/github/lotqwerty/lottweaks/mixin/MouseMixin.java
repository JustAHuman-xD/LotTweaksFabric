package com.github.lotqwerty.lottweaks.mixin;

import com.github.lotqwerty.lottweaks.LotTweaks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.Scroller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mouse.class)
public class MouseMixin {
	@Shadow @Final private MinecraftClient client;

	@Redirect(method = "onMouseScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/Scroller;scrollCycling(DII)I"))
	private int onScroll(double amount, int selectedIndex, int total) {
		if (!LotTweaks.ROTATE_KEY.onScroll(amount)) {
			return Scroller.scrollCycling(amount, selectedIndex, total);
		}
		return client.player.getInventory().getSelectedSlot();
	}
}
