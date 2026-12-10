package io.github.frequin.sharedmaxhearts.gametest;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.fabric.impl.registry.sync.packet.RegistrySyncPayload;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import io.github.frequin.sharedmaxhearts.ClientModCheck;

/**
 * A client without the mod is refused at login with a clear message (see docs/adr/0004-required-on-the-client.md);
 * a client with the mod gets through. Each test drives a real server-side configuration
 * listener over an in-memory channel and fires Fabric's BEFORE_CONFIGURE, the same event the
 * server fires when a client starts configuration.
 */
public class ClientModCheckGameTests {

	@GameTest
	public void aClientWithoutTheModIsRefusedWithAClearMessage(GameTestHelper helper) {
		FakeClient client = FakeClient.connect(helper, "NoModClient");

		client.startConfiguration(helper);

		ClientboundDisconnectPacket kick = client.firstDisconnectPacket(helper);
		helper.assertTrue(kick.reason().getContents() instanceof TranslatableContents, "the kick message is not translatable");
		TranslatableContents message = (TranslatableContents) kick.reason().getContents();
		helper.assertValueEqual(message.getKey(), "shared_max_hearts.disconnect.missing_mod", "kick message key");
		helper.assertValueEqual(message.getFallback(), ClientModCheck.MISSING_MOD_FALLBACK, "kick message fallback (shown by clients without our lang file)");
		helper.assertTrue(!client.connection.isConnected(), "the client is still connected");
		helper.succeed();
	}

	@GameTest
	public void aClientWithTheModConnectsNormally(GameTestHelper helper) {
		FakeClient client = FakeClient.connect(helper, "ModdedClient");
		// Fabric API's registry sync channel too: with our item registered, Fabric kicks clients that lack it.
		client.announceChannels(List.of(ClientModCheck.HelloPayload.TYPE.id(), RegistrySyncPayload.ID.id()));

		client.startConfiguration(helper);

		helper.assertTrue(client.disconnectPackets().isEmpty(), "the modded client was sent a disconnect packet");
		helper.assertTrue(client.connection.isConnected(), "the modded client was disconnected");
		helper.succeed();
	}

	private record FakeClient(Connection connection, EmbeddedChannel channel, ServerConfigurationPacketListenerImpl listener) {

		static FakeClient connect(GameTestHelper helper, String name) {
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			EmbeddedChannel channel = new EmbeddedChannel(connection);
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
			ServerConfigurationPacketListenerImpl listener = new ServerConfigurationPacketListenerImpl(helper.getLevel().getServer(), connection, cookie);
			return new FakeClient(connection, channel, listener);
		}

		/** What a Fabric client does at the start of configuration: tell the server which channels it can receive. */
		void announceChannels(List<net.minecraft.resources.Identifier> channels) {
			listener.handleCustomPayload(new ServerboundCustomPayloadPacket(new RegistrationPayload(RegistrationPayload.REGISTER, channels)));
		}

		void startConfiguration(GameTestHelper helper) {
			ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.invoker().onSendConfiguration(listener, helper.getLevel().getServer());
		}

		List<ClientboundDisconnectPacket> disconnectPackets() {
			return channel.outboundMessages().stream()
					.filter(ClientboundDisconnectPacket.class::isInstance)
					.map(ClientboundDisconnectPacket.class::cast)
					.toList();
		}

		ClientboundDisconnectPacket firstDisconnectPacket(GameTestHelper helper) {
			List<ClientboundDisconnectPacket> packets = disconnectPackets();
			helper.assertTrue(!packets.isEmpty(), "the client was not sent a disconnect packet");
			return packets.getFirst();
		}

	}

}
