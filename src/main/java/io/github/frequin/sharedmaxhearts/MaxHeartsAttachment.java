package io.github.frequin.sharedmaxhearts;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Where the world keeps its {@link MaxHearts}: a global attachment ({@code server.globalAttachments()}),
 * saved with the world and synced to every client (the client reads it through
 * {@code level.globalAttachments()}, e.g. for the death screen).
 *
 * <p>Registered on both sides. Read and write through {@link TeamMaxHearts} on the server.
 */
public final class MaxHeartsAttachment {

	public static final Codec<MaxHearts> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.intRange(0, Integer.MAX_VALUE).fieldOf("half_hearts").forGetter(MaxHearts::halfHearts),
			Codec.BOOL.optionalFieldOf("game_over", false).forGetter(MaxHearts::gameOver)
	).apply(i, MaxHearts::new));

	public static final StreamCodec<ByteBuf, MaxHearts> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, MaxHearts::halfHearts,
			ByteBufCodecs.BOOL, MaxHearts::gameOver,
			MaxHearts::new);

	public static final AttachmentType<MaxHearts> TYPE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "max_hearts"),
			b -> b.persistent(CODEC).syncWith(STREAM_CODEC, AttachmentSyncPredicate.all()));

	private MaxHeartsAttachment() {
	}

	/** Forces class loading, so the type is registered during mod init. */
	static void register() {
	}
}
