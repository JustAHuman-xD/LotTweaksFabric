package com.github.lotqwerty.lottweaks.renderer;

import java.util.List;

import com.github.lotqwerty.lottweaks.Config;
import com.github.lotqwerty.lottweaks.util.RenderMode;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import com.mojang.blaze3d.systems.RenderSystem;

public final class RotationRenderer {
	private static final int R = 16;

	public static void renderItemStacks(DrawContext context, List<ItemStack> stacks, int x, int y, int t, float pt, int lt, byte direction) {
		if (stacks.isEmpty()) {
			return;
		}

		glInitialize();
		if (Config.RENDER_MODE == RenderMode.CIRCLE) {
			circular(context, stacks, x, y, t, pt, lt, direction);
		} else {
			linear(context, stacks, x, y, t, pt, lt, direction);
		}
		glFinalize();
	}

	private static void circular(DrawContext context, List<ItemStack> stacks, int x, int y, int t, float pt, int lt, byte direction) {
		double maxR = 20 + stacks.size() * 1.2;
		double r = maxR * Math.tanh((t + pt) / 3);
		double afterimage = 1 - Math.tanh((t + pt - lt) / 1.5);

        for (int i = 0; i < stacks.size(); i++) {
            double theta = -((double) i - afterimage * direction) / stacks.size() * 2 * Math.PI + Math.PI / 2;
            double dx = r * Math.cos(theta);
            double dy = r * Math.sin(theta);
            context.drawItem(stacks.get(i), (int) Math.round(x + dx - 8), (int) Math.round(y + dy - 8));
        }
	}

	private static void linear(DrawContext context, List<ItemStack> stacks, int x, int y, int t, float pt, int lt, byte direction) {
		double afterimage = 1 - Math.tanh((t + pt - lt) / 1.5);
        for (int i = 0; i < stacks.size(); i++) {
            context.drawItem(stacks.get(i), x, (int) Math.round(y - i * R + afterimage * direction * R));
        }
	}

	private static void glInitialize() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
	}
	
	private static void glFinalize() {
        RenderSystem.disableBlend();
	}
	
}
