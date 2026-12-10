package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.MaxHeartsCapAttachment;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.ModItems;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * The Life Crystal.
 *
 * <p>The Max Hearts and the cap are server-wide and the tests of a batch run in the same tick,
 * so each test sets the state it needs, asserts synchronously, and puts the defaults back.
 */
public class LifeCrystalGameTests {

	@GameTest
	public void theCrystalIsARareStackOf16WithoutGlint(GameTestHelper helper) {
		ItemStack crystal = new ItemStack(ModItems.LIFE_CRYSTAL);
		helper.assertValueEqual(crystal.getMaxStackSize(), 16, "stack size");
		helper.assertValueEqual(crystal.getRarity(), Rarity.RARE, "rarity");
		helper.assertTrue(!crystal.hasFoil(), "the crystal has an enchantment glint");
		helper.assertValueEqual(crystal.getUseDuration(helper.makeMockPlayer(GameType.SURVIVAL)), 32, "use duration in ticks");
		helper.assertTrue(crystal.has(DataComponents.CONSUMABLE), "the crystal is not consumable");
		helper.succeed();
	}

	@GameTest
	public void theRecipeGivesOneCrystal(GameTestHelper helper) {
		ItemStack o = new ItemStack(Items.GOLD_INGOT);
		ItemStack a = new ItemStack(Items.AMETHYST_SHARD);
		ItemStack p = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
		CraftingInput grid = CraftingInput.of(3, 3, List.of(
				o, a, o,
				a, p, a,
				o, a, o));

		var recipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());

		helper.assertTrue(recipe.isPresent(), "no recipe for the Life Crystal layout");
		ItemStack result = recipe.get().value().assemble(grid);
		helper.assertTrue(result.is(ModItems.LIFE_CRYSTAL), "the recipe does not give a Life Crystal: " + result);
		helper.assertValueEqual(result.getCount(), 1, "crystals crafted");
		helper.succeed();
	}

	@GameTest
	public void theRecipeNeedsTheEnchantedGoldenApple(GameTestHelper helper) {
		ItemStack o = new ItemStack(Items.GOLD_INGOT);
		ItemStack a = new ItemStack(Items.AMETHYST_SHARD);
		ItemStack p = new ItemStack(Items.GOLDEN_APPLE);
		List<ItemStack> items = new ArrayList<>(List.of(o, a, o, a, p, a, o, a, o));
		CraftingInput grid = CraftingInput.of(3, 3, items);

		var recipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());

		helper.assertTrue(recipe.isEmpty() || !recipe.get().value().assemble(grid).is(ModItems.LIFE_CRYSTAL),
				"a plain golden apple makes a Life Crystal");
		helper.succeed();
	}

	@GameTest
	public void at8HeartsTheTeamGoesTo9AndEveryoneIsTold(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 16);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		ListeningPlayer teammate = ListeningPlayer.join(helper, "Steve");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));

		InteractionResult started = alex.useCrystal(helper);
		helper.assertTrue(started.consumesAction(), "the use did not start: " + started);
		helper.assertTrue(alex.player.isUsingItem(), "the player is not holding the use");
		alex.finishUsing(helper);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(18, false), "Max Hearts after the crystal");
		helper.assertValueEqual(teammate.player.getMaxHealth(), 18.0f, "the teammate's max health");
		helper.assertValueEqual(alex.player.getMainHandItem().getCount(), 1, "crystals left");
		String told = "Alex used a Life Crystal: Max Hearts 8 → 9";
		helper.assertTrue(alex.chat.contains(told), "the user was not told: " + alex.chat);
		helper.assertTrue(teammate.chat.contains(told), "the teammate was not told: " + teammate.chat);
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void theUseIsSilent(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 16);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));

		alex.useCrystal(helper);
		alex.holdUse(helper);
		alex.finishUsing(helper);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(18, false), "the use did not go through");
		helper.assertTrue(alex.sounds.stream().allMatch(s -> s == SoundEvents.EMPTY), "the use made sounds: " + alex.sounds);
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void atTheCapTheCrystalIsRefusedAndKept(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 20);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));

		InteractionResult started = alex.useCrystal(helper);

		helper.assertTrue(started instanceof InteractionResult.Fail, "the use was not refused: " + started);
		helper.assertTrue(!alex.player.isUsingItem(), "the refused use still animates");
		helper.assertValueEqual(alex.player.getMainHandItem().getCount(), 2, "crystals left");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(20, false), "Max Hearts");
		helper.assertTrue(alex.actionBar.contains("Max Hearts already at the cap"), "no action bar refusal: " + alex.actionBar);
		helper.assertTrue(alex.chat.stream().noneMatch(m -> m.contains("Life Crystal")), "a refusal was sent to the chat: " + alex.chat);
		helper.succeed();
	}

	@GameTest
	public void duringGameOverTheCrystalIsRefusedWithoutMessage(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		server.getGameRules().set(ModGameRules.MAX_HEARTS, 20, server);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		TeamMaxHearts.set(server, new MaxHearts(0, true));
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));

		InteractionResult started = alex.useCrystal(helper);
		alex.finishUsing(helper); // even if a use got through

		helper.assertTrue(started instanceof InteractionResult.Fail, "the use was not refused: " + started);
		helper.assertValueEqual(alex.player.getMainHandItem().getCount(), 2, "crystals left");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(0, true), "Max Hearts");
		helper.assertTrue(alex.actionBar.isEmpty(), "a refusal message was shown: " + alex.actionBar);
		reset(server, 20, 20);
		server.getPlayerList().remove(alex.player);
		helper.succeed();
	}

	@GameTest
	public void halfAHeartBelowTheCapTheCrystalReachesTheCapAndIsUsedUp(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 19);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 1));

		alex.useCrystal(helper);
		alex.finishUsing(helper);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(20, false), "Max Hearts");
		helper.assertTrue(alex.player.getMainHandItem().isEmpty(), "the crystal was not used up");
		helper.assertTrue(alex.chat.contains("Alex used a Life Crystal: Max Hearts 9.5 → 10"), "message: " + alex.chat);
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void reachingTheCapDuringTheUseRefusesItAtTheEnd(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 20, 18);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));
		alex.useCrystal(helper);

		TeamMaxHearts.set(server, new MaxHearts(20, false)); // a teammate's crystal got there first
		alex.finishUsing(helper);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(20, false), "Max Hearts");
		helper.assertValueEqual(alex.player.getMainHandItem().getCount(), 2, "crystals left");
		helper.assertTrue(alex.actionBar.contains("Max Hearts already at the cap"), "no action bar refusal: " + alex.actionBar);
		helper.succeed();
	}

	@GameTest
	public void theRefusalFollowsARaisedCap(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 24, 20);
		ListeningPlayer alex = ListeningPlayer.join(helper, "Alex");
		alex.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 1));

		alex.useCrystal(helper);
		alex.finishUsing(helper);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(22, false), "Max Hearts under a cap raised to 12 hearts");
		reset(server, 20, 20);
		helper.succeed();
	}

	@GameTest
	public void clientsKnowTheCapSoTheyRefuseWithoutAnimation(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 14, 14);
		helper.assertValueEqual(server.globalAttachments().getAttached(MaxHeartsCapAttachment.TYPE), 14, "synced cap");
		helper.assertTrue(MaxHeartsCapAttachment.TYPE.isSynced(), "the cap is not synced");
		reset(server, 20, 20);
		helper.assertValueEqual(server.globalAttachments().getAttached(MaxHeartsCapAttachment.TYPE), 20, "synced cap after the change");
		helper.succeed();
	}

	@GameTest
	public void theTooltipSaysWhatTheCrystalDoes(GameTestHelper helper) {
		ItemStack crystal = new ItemStack(ModItems.LIFE_CRYSTAL);
		List<Component> lines = crystal.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);

		Component line = lines.stream()
				.filter(l -> l.getString().equals("Hold right click: +1 Max Heart for all players"))
				.findFirst().orElse(null);
		helper.assertTrue(line != null, "tooltip: " + lines);
		helper.assertValueEqual(line.getStyle().getColor(), TextColor.fromLegacyFormat(ChatFormatting.GRAY), "tooltip color");
		helper.assertTrue(!line.getStyle().isItalic(), "the tooltip is italic");
		helper.assertValueEqual(crystal.getHoverName().getString(), "Life Crystal", "name");
		helper.succeed();
	}

	private static void reset(MinecraftServer server, int cap, int value) {
		server.getGameRules().set(ModGameRules.MAX_HEARTS, cap, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	/** A survival player in the player list that records the chat and action bar texts it is sent. */
	record ListeningPlayer(ServerPlayer player, List<String> chat, List<String> actionBar, List<SoundEvent> sounds) {

		static ListeningPlayer join(GameTestHelper helper, String name) {
			List<String> chat = new ArrayList<>();
			List<String> actionBar = new ArrayList<>();
			List<SoundEvent> sounds = new ArrayList<>();
			ServerLevel level = helper.getLevel();
			CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
			ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
				@Override
				public void sendSystemMessage(Component message, boolean overlay) {
					(overlay ? actionBar : chat).add(message.getString());
				}

				@Override
				public void playSound(SoundEvent sound, float volume, float pitch) {
					sounds.add(sound);
				}
			};
			Connection connection = new Connection(PacketFlow.SERVERBOUND);
			new EmbeddedChannel(connection);
			level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
			player.setGameMode(GameType.SURVIVAL);
			return new ListeningPlayer(player, chat, actionBar, sounds);
		}

		InteractionResult useCrystal(GameTestHelper helper) {
			return player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		}

		/** The ticks of a held use, before it finishes. */
		void holdUse(GameTestHelper helper) {
			ItemStack held = player.getMainHandItem();
			for (int remaining = ModItems.LIFE_CRYSTAL_USE_TICKS; remaining > 0; remaining--) {
				held.onUseTick(helper.getLevel(), player, remaining);
			}
		}

		/** What happens when the right click has been held for the whole use duration. */
		void finishUsing(GameTestHelper helper) {
			ItemStack result = player.getMainHandItem().finishUsingItem(helper.getLevel(), player);
			player.setItemInHand(InteractionHand.MAIN_HAND, result);
			player.stopUsingItem();
		}
	}
}
