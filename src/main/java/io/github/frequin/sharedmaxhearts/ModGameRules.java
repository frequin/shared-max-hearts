package io.github.frequin.sharedmaxhearts;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** The mod's namespaced gamerules (see docs/adr/0002-settings-as-gamerules-in-half-hearts.md). All in half-hearts, category "player". */
public final class ModGameRules {

	/** The bounds of every rule below, kept as they are built. */
	private static final Map<GameRule<Integer>, IntBounds> BOUNDS = new HashMap<>();

	/** The cap, and the starting value of a new world. */
	public static final GameRule<Integer> MAX_HEARTS = boundedInteger("max_hearts", MaxHearts.DEFAULT_CAP, MaxHearts.CAP_BOUNDS);

	/** Max Hearts lost per death, by difficulty at the moment of death (0 = death without loss). */
	private static final IntBounds DEATH_LOSS_BOUNDS = new IntBounds(0, 40);
	public static final GameRule<Integer> DEATH_LOSS_PEACEFUL = boundedInteger("death_loss_peaceful", 1, DEATH_LOSS_BOUNDS);
	public static final GameRule<Integer> DEATH_LOSS_EASY = boundedInteger("death_loss_easy", 1, DEATH_LOSS_BOUNDS);
	public static final GameRule<Integer> DEATH_LOSS_NORMAL = boundedInteger("death_loss_normal", 2, DEATH_LOSS_BOUNDS);
	public static final GameRule<Integer> DEATH_LOSS_HARD = boundedInteger("death_loss_hard", 4, DEATH_LOSS_BOUNDS);

	private ModGameRules() {
	}

	/** Forces class loading, so the rules are registered during mod init. */
	static void register() {
	}

	/**
	 * Reads one of these rules brought back to its bounds. {@code GameRules.set} does not validate,
	 * so a value set through code can be out of bounds; the codec covers saved data and
	 * the brigadier argument covers {@code /gamerule}.
	 */
	public static int getClamped(MinecraftServer server, GameRule<Integer> rule) {
		return clamp(rule, server.getGameRules().get(rule));
	}

	/** A value of one of these rules brought back to its bounds. */
	public static int clamp(GameRule<Integer> rule, int value) {
		return BOUNDS.get(rule).clamp(value);
	}

	/**
	 * An integer rule whose out-of-bounds values are brought back to the nearest bound
	 * (instead of being rejected) when read from saved data. The rule keeps its bounds for {@link #clamp}.
	 */
	private static GameRule<Integer> boundedInteger(String path, int defaultValue, IntBounds bounds) {
		GameRule<Integer> rule = GameRuleBuilder.forInteger(defaultValue)
				.category(GameRuleCategory.PLAYER)
				.range(bounds.min(), bounds.max())
				.codec(Codec.INT.xmap(bounds::clamp, v -> v))
				.buildAndRegister(Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, path));
		BOUNDS.put(rule, bounds);
		return rule;
	}
}
