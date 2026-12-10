package io.github.frequin.sharedmaxhearts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import io.github.frequin.sharedmaxhearts.DeathScreenLineClient;

/** Adds the "Max Hearts: 7 (−1)" line under the score of the death screen. */
@Mixin(DeathScreen.class)
abstract class DeathScreenMixin extends Screen {

	/** Below the score line (y = 100). */
	private static final int SHARED_MAX_HEARTS_LINE_Y = 112;

	protected DeathScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void sharedMaxHearts$forgetThePreviousDeath(CallbackInfo ci) {
		DeathScreenLineClient.onDeathScreenOpened();
	}

	@Inject(method = "visitText", at = @At("TAIL"))
	private void sharedMaxHearts$addMaxHeartsLine(ActiveTextCollector output, CallbackInfo ci) {
		DeathScreenLineClient.line().ifPresent(line ->
				output.accept(TextAlignment.CENTER, this.width / 2, SHARED_MAX_HEARTS_LINE_Y, line));
	}
}
