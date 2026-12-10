package io.github.frequin.sharedmaxhearts;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

/**
 * Client side of {@link DeathScreenLine}: keeps what the death being shown cost.
 *
 * <p>The death screen opens (on the kill packet) before the server applies the loss and sends the
 * payload, so the screen asks for its line on every frame. Both run on the client thread, in
 * packet order: a new death screen forgets the previous death, then the payload of this death
 * (if any) arrives.
 */
public final class DeathScreenLineClient {

	private static DeathScreenLine.@Nullable LossPayload lastLoss;

	private DeathScreenLineClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(DeathScreenLine.LossPayload.TYPE, (payload, context) -> lastLoss = payload);
	}

	/** A death screen opened: the line now belongs to this death, which has cost nothing so far. */
	public static void onDeathScreenOpened() {
		lastLoss = null;
	}

	/** The line to show on the open death screen, if this death cost Max Hearts. */
	public static Optional<Component> line() {
		return DeathScreenLine.text(lastLoss);
	}
}
