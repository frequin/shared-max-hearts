package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;

/** Client side of {@link ClientModCheck}: receiving the hello channel is how this client tells the server it has the mod. */
public final class ClientModCheckClient {

	private ClientModCheckClient() {
	}

	public static void register() {
		ClientConfigurationNetworking.registerGlobalReceiver(ClientModCheck.HelloPayload.TYPE, (payload, context) -> {
		});
	}

}
