package io.github.frequin.sharedmaxhearts;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The "Max Hearts: 7 (−1)" line on the death screen of the player whose death cost Max Hearts. */
public final class DeathScreenLine {

	public static final String KEY = SharedMaxHearts.MOD_ID + ".death.screen";

	private DeathScreenLine() {
	}

	/** Common (both sides): declares the payload. */
	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(LossPayload.TYPE, LossPayload.CODEC);
	}

	/**
	 * The line for the loss of the death being shown, or none when that death cost nothing.
	 * Shows the value after the death and the loss, in hearts.
	 */
	public static Optional<Component> text(@Nullable LossPayload loss) {
		if (loss == null) {
			return Optional.empty();
		}
		DeathLoss.Change change = loss.change();
		return Optional.of(Component.translatable(KEY, HeartsText.hearts(change.after()), HeartsText.hearts(change.lost())));
	}

	/** Tells the dead player what their death cost, for their death screen. */
	static void send(ServerPlayer deadPlayer, DeathLoss.Change change) {
		ServerPlayNetworking.send(deadPlayer, new LossPayload(change));
	}

	/** Sent to the dead player only: what their death cost. */
	public record LossPayload(DeathLoss.Change change) implements CustomPacketPayload {
		public static final Type<LossPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "death_loss"));
		public static final StreamCodec<ByteBuf, LossPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, DeathLoss.Change::before,
				ByteBufCodecs.VAR_INT, DeathLoss.Change::after,
				DeathLoss.Change::new)
				.map(LossPayload::new, LossPayload::change);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
