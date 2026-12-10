package io.github.frequin.sharedmaxhearts;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * {@code /maxhearts}: {@code get} for everyone.
 */
public final class MaxHeartsCommand {

	private static final String KEY = SharedMaxHearts.MOD_ID + ".command";
	public static final String GET_KEY = KEY + ".get";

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
				.then(Commands.literal("get").executes(MaxHeartsCommand::get));
	}

	private static int get(CommandContext<CommandSourceStack> context) {
		MinecraftServer server = context.getSource().getServer();
		MaxHearts value = TeamMaxHearts.get(server);
		Component message = Component.translatable(GET_KEY,
				HeartsText.hearts(value.halfHearts()),
				HeartsText.hearts(TeamMaxHearts.cap(server)));
		context.getSource().sendSuccess(() -> message, false);
		return value.halfHearts();
	}
}
