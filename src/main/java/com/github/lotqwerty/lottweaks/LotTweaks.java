package com.github.lotqwerty.lottweaks;

import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import org.lwjgl.glfw.GLFW;

import com.github.lotqwerty.lottweaks.keys.RotateKey;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import org.slf4j.Logger;

public class LotTweaks implements ClientModInitializer {
	public static final RotateKey ROTATE_KEY = new RotateKey("key.lottweaks.rotation_key", GLFW.GLFW_KEY_R, "LotTweaks");
	public static final Logger LOGGER = LogUtils.getLogger();
	public static final String MOD_ID = "lottweaks";

	@Override
	public void onInitializeClient() {
		Config.load();
		KeyBindingHelper.registerKeyBinding(ROTATE_KEY);
		ClientTickEvents.END_CLIENT_TICK.register(ROTATE_KEY);
		ClientCommandRegistrationCallback.EVENT.register(new LotTweaksCommand());
	}
}
