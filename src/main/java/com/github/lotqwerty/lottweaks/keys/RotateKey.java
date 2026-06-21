package com.github.lotqwerty.lottweaks.keys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

import com.github.lotqwerty.lottweaks.Config;
import com.github.lotqwerty.lottweaks.LotTweaks;
import com.github.lotqwerty.lottweaks.renderer.RotationRenderer;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

@Environment(EnvType.CLIENT)
public class RotateKey extends KeyMapping implements ClientTickEvents.EndTick {
	private static final int DOUBLE_TAP_MAX = 5;

	protected int pressTime = 0;
	protected int doubleTapTick = 0;
	protected int lastRotateTime = -1;

	protected byte rotateDirection = 0;

	protected final LinkedList<ItemStack> candidates = new LinkedList<>();
	private int group = 0;

	public RotateKey(String translationKey, int keyCode, String category) {
		super(translationKey, keyCode, KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LotTweaks.MOD_ID, category)));
	}

	public void render(GuiGraphicsExtractor context, DeltaTracker tickCounter) {
		if (this.pressTime == 0) {
			candidates.clear();
			return;
		} else if (candidates.size() < 2) {
			return;
		}

		Window window = Minecraft.getInstance().getWindow();
		int x = window.getGuiScaledWidth() / 2;
		int y = window.getGuiScaledHeight() / 2;
		RotationRenderer.renderItemStacks(context, candidates, x, y, pressTime, tickCounter.getGameTimeDeltaPartialTick(true), lastRotateTime, rotateDirection);
	}

	@Override
	public void onEndTick(@NonNull Minecraft client) {
		if (this.isDown()) {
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

		LocalPlayer player = Minecraft.getInstance().player;
		Inventory inventory = player.getInventory();

		ItemStack itemStack = player.getMainHandItem();
		List<ItemStack> results = Config.getAllRotateResult(itemStack, this.group);
        if (results == null) {
            return;
        }

		if (!player.isCreative()) {
			List<Integer> inventoryHashes = new ArrayList<>();
			for (ItemStack main : inventory.getNonEquipmentItems()) {
				inventoryHashes.add(ItemStack.hashItemAndComponents(main));
			}
			results.removeIf(result -> !inventoryHashes.contains(ItemStack.hashItemAndComponents(result)));
		}

        int hashCode = ItemStack.hashItemAndComponents(itemStack);
        for (int i = 0; i < results.size(); i++) {
            if (ItemStack.hashItemAndComponents(results.get(i)) == hashCode) {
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
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		Inventory inventory = player.getInventory();

		int slot = inventory.findSlotMatchingItem(itemStack);
		if (Inventory.isHotbarSlot(slot)) {
			slot += 36;
		}
		if (slot != -1) {
			player.getMainHandItem().setPopTime(5);
			minecraft.gameMode.handleContainerInput(player.containerMenu.containerId, slot, inventory.getSelectedSlot(), ContainerInput.SWAP, inventory.player);
			player.getMainHandItem().setPopTime(5);
			return;
		}

		if (player.isCreative()) {
			inventory.setItem(inventory.getSelectedSlot(), itemStack);
			minecraft.gameMode.handleCreativeModeItemAdd(itemStack, 36 + inventory.getSelectedSlot());
		}
	}
}