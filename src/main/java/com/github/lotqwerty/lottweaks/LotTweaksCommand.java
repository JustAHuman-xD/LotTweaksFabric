package com.github.lotqwerty.lottweaks;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.github.lotqwerty.lottweaks.util.ItemRotation;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.world.item.ItemStack;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

@Environment(EnvType.CLIENT)
public class LotTweaksCommand implements ClientCommandRegistrationCallback {
	private static final String[] ACTIONS = { "include", "includeHotbar", "includeAll", "exclude", "excludeHotbar", "excludeAll", "retain", "retainHotbar", "retainAll" };

	@Override
	public void register(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext commandBuildContext) {
		LiteralArgumentBuilder<FabricClientCommandSource> builder = literal(LotTweaks.MOD_ID)
				.then(literal("new")
						.then(argument("id", StringArgumentType.string())
								.then(argument("priority", IntegerArgumentType.integer())
										.then(argument("action", StringArgumentType.string())
												.suggests((context, suggestions) -> suggest(List.of(ACTIONS), suggestions))
												.executes(context -> newRotation(
														StringArgumentType.getString(context, "id"),
														IntegerArgumentType.getInteger(context, "priority"),
														StringArgumentType.getString(context, "action")
												))
										)
								)
						)
				)
				.then(literal("edit")
						.then(argument("id", StringArgumentType.string())
								.suggests((context, suggestions) -> suggest(Config.getRotationIds(), suggestions))
								.then(literal("priority")
										.then(argument("priority", IntegerArgumentType.integer())
												.executes(context -> editRotation(
														StringArgumentType.getString(context, "id"),
														"priority",
														IntegerArgumentType.getInteger(context, "priority")
												))
										)
								)
								.then(argument("action", StringArgumentType.string())
										.suggests((context, suggestions) -> suggest(List.of(ACTIONS), suggestions))
										.executes(context -> editRotation(
												StringArgumentType.getString(context, "id"),
												StringArgumentType.getString(context, "action"),
												0
										))
								)
						)
				)
				.then(literal("delete")
						.then(argument("id", StringArgumentType.string())
								.suggests((context, suggestions) -> suggest(Config.getRotationIds(), suggestions))
								.executes(context -> deleteRotation(StringArgumentType.getString(context, "id")))
						)
				)
				.then(literal("reload")
						.executes(context -> executeReload())
				)
		;
		dispatcher.register(builder);
	}

	private int newRotation(String id, int priority, String action) {
		if (!id.endsWith(".json")) {
			id += ".json";
		}

		if (Config.getRotation(id) != null) {
			return Command.SINGLE_SUCCESS;
		}

		ItemRotation rotation = new ItemRotation(id, new ArrayList<>(), priority);
		Config.ROTATE_RESULT_LIST.add(rotation);
		editRotation(id, action, priority);
		return Command.SINGLE_SUCCESS;
	}

	private int editRotation(String id, String action, int priority) {
		ItemRotation rotation = Config.getRotation(id);
		if (action.equals("priority")) {
			rotation.setPriority(priority);
			Config.sortRotation();
			Config.save();
			return Command.SINGLE_SUCCESS;
		}

		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return Command.SINGLE_SUCCESS;
		}

		List<ItemStack> results = rotation.results();
		List<ItemStack> itemStacks = switch(action) {
			case "include", "exclude", "retain" -> List.of(player.getMainHandItem());
			case "includeHotbar", "excludeHotbar", "retainHotbar" -> player.getInventory().getNonEquipmentItems().subList(0, 9);
			case "includeAll", "excludeAll", "retainAll" -> player.getInventory().getNonEquipmentItems();
            default -> List.of();
		};

		if (itemStacks.isEmpty()) {
			return Command.SINGLE_SUCCESS;
		}

		itemStacks = itemStacks.stream()
				.filter(itemStack -> !itemStack.isEmpty())
				.map(itemStack -> itemStack.copyWithCount(1))
				.toList();

		if (action.startsWith("include")) {
			results.addAll(itemStacks);
			for (ItemStack itemStack : itemStacks) {
				Config.ROTATE_RESULT.compute(ItemStack.hashItemAndComponents(itemStack), (_, value) -> {
					if (value == null) {
						value = new ArrayList<>();
					}

					if (!value.contains(rotation)) {
						value.add(rotation);
					}
					return value;
				});
			}
		} else if (action.startsWith("exclude")) {
			results.removeAll(itemStacks);
			for (ItemStack itemStack : itemStacks) {
				Config.ROTATE_RESULT.compute(ItemStack.hashItemAndComponents(itemStack), (key, value) -> {
					if (value == null) {
						return null;
					}

					value.remove(rotation);
					if (value.isEmpty()) {
						return null;
					}
					return value;
				});
			}
		} else {
			results.retainAll(itemStacks);
			for (ItemStack itemStack : itemStacks) {
				Config.ROTATE_RESULT.compute(ItemStack.hashItemAndComponents(itemStack), (key, value) -> {
					if (value == null) {
						return null;
					}

					value.remove(rotation);
					if (value.isEmpty()) {
						return null;
					}
					return value;
				});
			}
		}
		Config.save();
		return Command.SINGLE_SUCCESS;
	}

	private int deleteRotation(String id) {
		ItemRotation rotation = Config.getRotation(id);
		if (rotation != null) {
			Config.ROTATE_RESULT_LIST.remove(rotation);
			for (ItemStack itemStack : rotation.results()) {
				Config.ROTATE_RESULT.compute(ItemStack.hashItemAndComponents(itemStack), (key, value) -> {
					if (value == null) {
						return null;
					}

					value.remove(rotation);
					if (value.isEmpty()) {
						return null;
					}
					return value;
				});
			}
		}
		Config.save();
		return Command.SINGLE_SUCCESS;
	}

	private int executeReload() {
		Config.load();
		return Command.SINGLE_SUCCESS;
	}

	private static CompletableFuture<Suggestions> suggest(Iterable<String> suggestions, SuggestionsBuilder builder) {
		String remaining = builder.getRemaining();
		for (String suggestion : suggestions) {
			if (suggestion.startsWith(remaining)) {
				builder.suggest(suggestion);
			}
		}
		return builder.buildFuture();
	}
}
