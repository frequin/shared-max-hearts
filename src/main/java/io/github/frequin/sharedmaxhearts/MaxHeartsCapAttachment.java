package io.github.frequin.sharedmaxhearts;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

/**
 * A copy of the cap ({@code max_hearts} gamerule, clamped) synced to every client, which does not
 * receive gamerules. With it and {@link MaxHeartsAttachment}, the client refuses a Life Crystal at
 * the cap without starting the use animation.
 *
 * <p>Not saved: the server rewrites it on start and on every change of the gamerule.
 * Registered on both sides. The server reads the cap through {@link TeamMaxHearts#cap}.
 */
public final class MaxHeartsCapAttachment {

	public static final AttachmentType<Integer> TYPE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "max_hearts_cap"),
			b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	private MaxHeartsCapAttachment() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(MaxHeartsCapAttachment::update);
		GameRuleEvents.changeCallback(ModGameRules.MAX_HEARTS).register((value, server) -> update(server));
	}

	private static void update(MinecraftServer server) {
		server.globalAttachments().setAttached(TYPE, TeamMaxHearts.cap(server));
	}
}
