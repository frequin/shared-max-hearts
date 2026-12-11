package io.github.frequin.sharedmaxhearts.gametest;

import com.mojang.serialization.MapCodec;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;

import io.github.frequin.sharedmaxhearts.Hardcore;

/**
 * Test environment type {@code shared_max_hearts_gametest:hardcore}: the server counts as
 * hardcore for the whole batch, and stops at teardown. The gametest server is never hardcore
 * itself, and the flag is server-wide, so hardcore tests get their own batch through it.
 */
public final class HardcoreTestEnvironment implements TestEnvironmentDefinition<Unit>, ModInitializer {

	public static final MapCodec<HardcoreTestEnvironment> CODEC = MapCodec.unit(HardcoreTestEnvironment::new);

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.TEST_ENVIRONMENT_DEFINITION_TYPE,
				Identifier.fromNamespaceAndPath("shared_max_hearts_gametest", "hardcore"), CODEC);
	}

	@Override
	public Unit setup(ServerLevel level) {
		Hardcore.forceForTests(true);
		return Unit.INSTANCE;
	}

	@Override
	public void teardown(ServerLevel level, Unit saveData) {
		Hardcore.forceForTests(false);
	}

	@Override
	public MapCodec<HardcoreTestEnvironment> codec() {
		return CODEC;
	}
}
