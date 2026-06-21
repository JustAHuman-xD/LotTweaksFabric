package com.github.lotqwerty.lottweaks.mixin;

import com.github.lotqwerty.lottweaks.LotTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MouseHandler.class)
public class MouseMixin {
	@Shadow @Final private Minecraft minecraft;

	@Redirect(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ScrollWheelHandler;getNextScrollWheelSelection(DII)I"))
	private int onScroll(double wheel, int currentSelected, int limit) {
		if (!LotTweaks.ROTATE_KEY.onScroll(wheel)) {
			return ScrollWheelHandler.getNextScrollWheelSelection(wheel, currentSelected, limit);
		}
		return minecraft.player.getInventory().getSelectedSlot();
	}
}
