package com.github.lotqwerty.lottweaks.keys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import com.github.lotqwerty.lottweaks.Config;
import com.github.lotqwerty.lottweaks.renderer.RotationRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

@Environment(EnvType.CLIENT)
public class RotateKey extends KeyBinding implements ClientTickEvents.EndTick {
	private static final int DOUBLE_TAP_MAX = 5;

	protected int pressTime = 0;
	protected int doubleTapTick = 0;
	protected int lastRotateTime = -1;

	protected byte rotateDirection = 0;

	protected final LinkedList<ItemStack> candidates = new LinkedList<>();
	private int group = 0;

	public RotateKey(String translationKey, int keyCode, String category) {
		super(translationKey, keyCode, category);
	}

	public void render(DrawContext context, RenderTickCounter tickCounter) {
		if (this.pressTime == 0) {
			candidates.clear();
			return;
		} else if (candidates.size() < 2) {
			return;
		}

		Window window = MinecraftClient.getInstance().getWindow();
		int x = window.getScaledWidth() / 2;
		int y = window.getScaledHeight() / 2;
		RotationRenderer.renderItemStacks(context, candidates, x, y, pressTime, tickCounter.getTickProgress(true), lastRotateTime, rotateDirection);
	}

	@Override
	public void onEndTick(MinecraftClient client) {
		if (this.isPressed()) {
			this.pressTime = Math.min(12345, this.pressTime + 1);
			if (this.pressTime == 1) {
				this.onKeyPressStart();
				this.doubleTapTick = DOUBLE_TAP_MAX;
			}
		} else {
			if (this.pressTime > 0) {
				this.onKeyReleased();
				this.pressTime = 0;
			}
			if (this.doubleTapTick > 0) {
				this.doubleTapTick--;
			}
		}
	}

	protected void onKeyPressStart() {
		this.lastRotateTime = 0;
		this.rotateDirection = 0;
		this.group = this.doubleTapTick == 0 ? 0 : group + 1;
		candidates.clear();

		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		PlayerInventory inventory = player.getInventory();

		ItemStack itemStack = player.getMainHandStack();
		List<ItemStack> results = Config.getAllRotateResult(itemStack, this.group);
        if (results == null) {
            return;
        }

		if (!player.isCreative()) {
			List<Integer> inventoryHashes = new ArrayList<>();
			for (ItemStack main : inventory.getMainStacks()) {
				inventoryHashes.add(ItemStack.hashCode(main));
			}
			results.removeIf(result -> !inventoryHashes.contains(ItemStack.hashCode(result)));
		}

        int hashCode = ItemStack.hashCode(itemStack);
        for (int i = 0; i < results.size(); i++) {
            if (ItemStack.hashCode(results.get(i)) == hashCode) {
                Collections.rotate(results, -i);
                break;
            }
        }
        candidates.addAll(results);
    }

	protected void onKeyReleased() {
		candidates.clear();
	}

	public boolean onScroll(double scrollAmount) {
		if (this.pressTime == 0 || scrollAmount == 0 || candidates.size() < 2) {
			return false;
		}

		this.rotateCandidates(scrollAmount > 0);
		this.updateCurrentItemStack(candidates.getFirst());
		return true;
	}

	protected void rotateCandidates(boolean forward) {
		if (forward) {
			candidates.addFirst(candidates.pollLast());
		} else {
			candidates.addLast(candidates.pollFirst());
		}
		this.lastRotateTime = this.pressTime;
		this.rotateDirection = (byte) (forward ? 1 : -1);
	}

	protected void updateCurrentItemStack(ItemStack itemStack) {
		MinecraftClient minecraft = MinecraftClient.getInstance();
		ClientPlayerEntity player = minecraft.player;
		PlayerInventory inventory = player.getInventory();

		int slot = inventory.getSlotWithStack(itemStack);
		if (PlayerInventory.isValidHotbarIndex(slot)) {
			slot += 36;
		}
		if (slot != -1) {
			player.getMainHandStack().setBobbingAnimationTime(5);
			minecraft.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot, inventory.getSelectedSlot(), SlotActionType.SWAP, inventory.player);
			player.getMainHandStack().setBobbingAnimationTime(5);
			return;
		}

		if (player.isCreative()) {
			inventory.setStack(inventory.getSelectedSlot(), itemStack);
			minecraft.interactionManager.clickCreativeStack(itemStack, 36 + inventory.getSelectedSlot());
		}
	}
}