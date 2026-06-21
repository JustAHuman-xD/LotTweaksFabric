package com.github.lotqwerty.lottweaks;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.github.lotqwerty.lottweaks.util.ItemRotation;
import com.github.lotqwerty.lottweaks.util.RenderMode;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.realmsclient.util.JsonUtils;
import com.mojang.serialization.DynamicOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static RenderMode RENDER_MODE = RenderMode.CIRCLE;
	public static final Map<Integer, List<ItemRotation>> ROTATE_RESULT = new HashMap<>();
	public static final List<ItemRotation> ROTATE_RESULT_LIST = new ArrayList<>();

	public static ItemRotation getRotation(String id) {
		return ROTATE_RESULT_LIST.stream().filter(itemRotation -> itemRotation.id().equals(id)).findFirst().orElse(null);
	}

	public static List<String> getRotationIds() {
		return ROTATE_RESULT_LIST.stream().map(ItemRotation::id).toList();
	}

	public static void sortRotation() {
		ROTATE_RESULT.values().forEach(list -> list.sort(Comparator.comparingInt(ItemRotation::priority)));
		ROTATE_RESULT_LIST.sort(Comparator.comparingInt(ItemRotation::priority));
	}

	public static List<ItemStack> getAllRotateResult(ItemStack itemStack, int group) {
		if (itemStack == null || itemStack.isEmpty()) {
			return null;
		}

		List<ItemRotation> result = ROTATE_RESULT.get(ItemStack.hashItemAndComponents(itemStack));
		if (result != null) {
			while (group >= result.size()) {
				group -= result.size();
			}
			return new ArrayList<>(result.get(group).results());
		}
		return null;
	}

	public static void load() {
		ROTATE_RESULT.clear();
		ROTATE_RESULT_LIST.clear();

		File configFolder = getConfigFolder();
		File[] configs = configFolder.listFiles();
		if (configs == null) {
			return;
		}

		for (File config : configs) {
			try(FileReader reader = new FileReader(config)) {
				JsonObject json = GSON.fromJson(reader, JsonObject.class);
				if (config.getName().equals("config.json")) {
					String mode = JsonUtils.getStringOr("render_mode", json, "circle").toLowerCase();
					switch (mode) {
						case "circle" -> RENDER_MODE = RenderMode.CIRCLE;
						case "line" -> RENDER_MODE = RenderMode.LINE;
						default -> LotTweaks.LOGGER.warn("Unknown render mode in config: {}", mode);
					}
					continue;
				}

				int priority = JsonUtils.getIntOr("priority", json, 0);
				List<ItemStack> rotateResult = new ArrayList<>();
				for (JsonElement element : json.getAsJsonArray("items")) {
					if (element instanceof JsonPrimitive primitive && primitive.isString()) {
						try {
							rotateResult.add(BuiltInRegistries.ITEM.getValue(Identifier.tryParse(primitive.getAsString())).getDefaultInstance());
						} catch (Exception e) {
							LotTweaks.LOGGER.error("Failed to load item in item rotation config: {} in file: {}", primitive.getAsString(), config.getName(), e);
						}
					} else if (element instanceof JsonObject object) {
						try {
							ItemStack itemStack = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(object.get("item").getAsString())).getDefaultInstance();
							try {
								if (itemStack.getComponents() instanceof PatchedDataComponentMap components && JsonUtils.getStringOr("components", object, null) != null) {
									String componentsString = JsonUtils.getRequiredString("components", object);
									components.applyPatch(DataComponentPatch.CODEC.decode(withRegistryAccess(NbtOps.INSTANCE), TagParser.parseCompoundFully(componentsString)).getOrThrow().getFirst());
								}
							} catch (Exception e) {
								LotTweaks.LOGGER.error("Failed to load component changes in item rotation config: {} in file: {}", object.get("item").getAsString(), config.getName(), e);
							}
							rotateResult.add(itemStack);
						} catch (Exception e) {
							LotTweaks.LOGGER.error("Failed to load item in item rotation config: {} in file: {}", object.get("item").getAsString(), config.getName(), e);
						}
					}
				}

				ItemRotation itemRotation = new ItemRotation(config.getName(), rotateResult, priority);
				for (ItemStack itemStack : rotateResult) {
					ROTATE_RESULT.compute(ItemStack.hashItemAndComponents(itemStack), (_, value) -> {
						if (value == null) {
							value = new ArrayList<>();
						}
						value.add(itemRotation);
						return value;
					});
				}
				ROTATE_RESULT_LIST.add(itemRotation);
			} catch (Exception e) {
				LotTweaks.LOGGER.error("Failed to load item rotation config: {}", config.getName(), e);
			}
		}
	}

	public static void save() {
		File configFolder = getConfigFolder();
		File[] configs = configFolder.listFiles();
		if (configs != null) {
			for (File config : configs) {
				config.delete();
			}
		}

		JsonObject config = new JsonObject();
		config.addProperty("render_mode", RENDER_MODE.name().toLowerCase(Locale.ROOT));
		try(FileWriter writer = new FileWriter(new File(configFolder, "config.json"))) {
			GSON.toJson(config, writer);
		} catch (Exception e) {
			LotTweaks.LOGGER.error("Failed to save primary config.json", e);
		}

		for (ItemRotation itemRotation : ROTATE_RESULT_LIST) {
			File file = new File(configFolder, itemRotation.id());
			try(FileWriter writer = new FileWriter(file)) {
				JsonObject rotation = new JsonObject();
				JsonArray items = new JsonArray();
				rotation.addProperty("priority", itemRotation.priority());
				rotation.add("items", items);
				for (ItemStack itemStack : itemRotation.results()) {
					String id = BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString();
					DataComponentPatch changes = itemStack.getComponentsPatch();
					if (changes == DataComponentPatch.EMPTY) {
						items.add(new JsonPrimitive(id));
					} else {
						JsonObject object = new JsonObject();
						object.addProperty("item", id);
						object.addProperty("components", DataComponentPatch.CODEC.encodeStart(withRegistryAccess(NbtOps.INSTANCE), changes).getOrThrow().toString());
						items.add(object);
					}
				}
				GSON.toJson(rotation, writer);
			} catch (Exception e) {
                LotTweaks.LOGGER.error("Failed to save item rotation config: {}", itemRotation.id(), e);
			}
		}
	}

	public static File getConfigFolder() {
		File file = FabricLoader.getInstance().getConfigDir().resolve(LotTweaks.MOD_ID).toFile();
		if (!file.exists()) {
			file.mkdirs();
		}
		return file;
	}

	private static <T> DynamicOps<T> withRegistryAccess(DynamicOps<T> ops) {
		Minecraft instance = Minecraft.getInstance();
		if (instance.level == null) {
			return ops;
		}
		return instance.level.registryAccess().createSerializationContext(ops);
	}
}
