package io.github.frequin.sharedmaxhearts;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * {@code /maxhearts}: {@code get} for everyone, {@code set <half-hearts>} for ops (level 2).
 */
public final class MaxHeartsCommand {

	private static final String KEY = SharedMaxHearts.MOD_ID + ".command";
	public static final String GET_KEY = KEY + ".get";
	public static final String GET_GAME_OVER_KEY = GET_KEY + ".game_over";
	public static final String SET_KEY = KEY + ".set";
	public static final String SET_GAME_OVER_KEY = SET_KEY + ".game_over";
	public static final String SET_GAME_OVER_LIFTED_KEY = SET_KEY + ".game_over_lifted";
	public static final String SET_ABOVE_CAP_KEY = SET_KEY + ".above_cap";

	private MaxHeartsCommand() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(build());
	}

	static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("maxhearts")
				.then(Commands.literal("get").executes(MaxHeartsCommand::get))
				.then(Commands.literal("set")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.argument("half_hearts", IntegerArgumentType.integer(0))
								.executes(MaxHeartsCommand::set)));
	}

	/**
	 * Sets the value and reapplies it to every connected player (ordinary decrease rule). Refused
	 * above the cap. 0 starts Game Over like a death; above 0 lifts it, changing no game mode.
	 * Replies show hearts and, since the op typed half-hearts, half-hearts too.
	 */
	private static int set(CommandContext<CommandSourceStack> context) {
		MinecraftServer server = context.getSource().getServer();
		int halfHearts = IntegerArgumentType.getInteger(context, "half_hearts");
		int cap = TeamMaxHearts.cap(server);
		if (halfHearts > cap) {
			context.getSource().sendFailure(Component.translatable(SET_ABOVE_CAP_KEY, HeartsText.hearts(cap), cap));
			return 0;
		}
		boolean wasOver = TeamMaxHearts.get(server).gameOver();
		String key;
		if (halfHearts == 0) {
			if (!wasOver) {
				GameOver.begin(server);
			}
			key = SET_GAME_OVER_KEY;
		} else {
			TeamMaxHearts.set(server, new MaxHearts(halfHearts, false));
			key = wasOver ? SET_GAME_OVER_LIFTED_KEY : SET_KEY;
		}
		Component message = Component.translatable(key, HeartsText.hearts(halfHearts), halfHearts);
		context.getSource().sendSuccess(() -> message, true);
		return 1;
	}

	private static int get(CommandContext<CommandSourceStack> context) {
		MinecraftServer server = context.getSource().getServer();
		MaxHearts value = TeamMaxHearts.get(server);
		Component message = Component.translatable(
				value.gameOver() ? GET_GAME_OVER_KEY : GET_KEY,
				HeartsText.hearts(value.halfHearts()),
				HeartsText.hearts(TeamMaxHearts.cap(server)));
		context.getSource().sendSuccess(() -> message, false);
		return value.halfHearts();
	}
}
