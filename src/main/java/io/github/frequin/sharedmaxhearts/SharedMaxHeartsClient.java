package io.github.frequin.sharedmaxhearts;

import net.fabricmc.api.ClientModInitializer;

public class SharedMaxHeartsClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		ClientModCheckClient.register();
		DeathScreenLineClient.register();
	}

}
