package io.github.frequin.sharedmaxhearts;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * The one place that tells whether the world is hardcore. In hardcore the mod is inactive:
 * vanilla max health, no loss, no Game Over, no Life Crystal (recipe and use), and
 * {@code /maxhearts set} refused.
 *
 * <p>The flag is the world's own ({@link MinecraftServer#isHardcore()}). The gametest server is
 * never hardcore, so tests force it server-wide through {@link #forceForTests}, which only works
 * on a gametest server.
 */
public final class Hardcore {

	/** Set by Fabric's gametest runner ({@code ./gradlew runGameTest}), never in a real game. */
	private static final boolean GAMETEST_SERVER = System.getProperty("fabric-api.gametest") != null;

	private static volatile boolean forcedForTests;

	private Hardcore() {
	}

	/** Whether the mod is inactive on this server because the world is hardcore. */
	public static boolean isOn(MinecraftServer server) {
		return forcedForTests || server.isHardcore();
	}

	/** Same, from either side: the client reads the flag it got at login. */
	public static boolean isOn(Level level) {
		if (level.isClientSide()) {
			return level.getLevelData().isHardcore();
		}
		return isOn(level.getServer());
	}

	/**
	 * Test seam: makes every server count as hardcore until reset to false.
	 *
	 * @throws IllegalStateException outside a gametest server, so it cannot leak into a real game
	 */
	public static void forceForTests(boolean hardcore) {
		if (!GAMETEST_SERVER) {
			throw new IllegalStateException("Hardcore can only be forced on a gametest server");
		}
		forcedForTests = hardcore;
	}
}
