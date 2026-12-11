package io.github.frequin.sharedmaxhearts;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.fabricmc.api.ModInitializer;

public class SharedMaxHearts implements ModInitializer {

	public static final String MOD_ID = "shared_max_hearts";
	public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ClientModCheck.register();
		ModGameRules.register();
		MaxHeartsAttachment.register();
		TeamMaxHearts.register();
		MaxHeartsCommand.register();
		DeathLoss.register();
		PlayerArrival.register();
		DeathScreenLine.register();
		ModItems.register();
		MaxHeartsCapAttachment.register();
		LOGGER.info("Shared Max Hearts loaded");
	}

}
