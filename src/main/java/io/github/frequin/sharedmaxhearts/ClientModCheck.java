package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

/**
 * The mod is required on both sides: a client without it is refused at login with a clear message.
 */
public final class ClientModCheck {

	public static final String MISSING_MOD_KEY = SharedMaxHearts.MOD_ID + ".disconnect.missing_mod";
	public static final String MISSING_MOD_FALLBACK = "This server requires the Shared Max Hearts mod on your client.";

	/**
	 * Runs before Fabric's default BEFORE_CONFIGURE phase, so our message wins over Fabric registry sync's own
	 * (English-only) kick of clients that lack Fabric API.
	 */
	private static final Identifier EARLY_PHASE = Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "client_mod_check");

	private ClientModCheck() {
	}

	/** Common (both sides): declares the hello channel and, on the server, refuses clients that cannot receive it. */
	public static void register() {
		PayloadTypeRegistry.clientboundConfiguration().register(HelloPayload.TYPE, HelloPayload.CODEC);
		ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.addPhaseOrdering(EARLY_PHASE, Event.DEFAULT_PHASE);
		ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register(EARLY_PHASE, (handler, server) -> refuseIfMissingMod(handler));
	}

	private static void refuseIfMissingMod(ServerConfigurationPacketListenerImpl handler) {
		if (!ServerConfigurationNetworking.canSend(handler, HelloPayload.TYPE)) {
			// The client has no lang file for our keys: the English fallback is what it shows.
			handler.disconnect(Component.translatableWithFallback(MISSING_MOD_KEY, MISSING_MOD_FALLBACK));
		}
	}

	/** Empty configuration-phase payload. Only its channel matters: a client with the mod advertises it. */
	public record HelloPayload() implements CustomPacketPayload {
		public static final Type<HelloPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "hello"));
		public static final StreamCodec<FriendlyByteBuf, HelloPayload> CODEC = StreamCodec.unit(new HelloPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

}
