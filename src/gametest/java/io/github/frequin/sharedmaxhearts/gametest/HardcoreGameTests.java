package io.github.frequin.sharedmaxhearts.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.level.GameType;

import io.github.frequin.sharedmaxhearts.ModItems;

import io.github.frequin.sharedmaxhearts.gametest.DeathLossGameTests.RecordingPlayer;

import io.github.frequin.sharedmaxhearts.MaxHearts;
import io.github.frequin.sharedmaxhearts.ModGameRules;
import io.github.frequin.sharedmaxhearts.TeamMaxHearts;

/**
 * In hardcore the mod is inactive (see docs/adr/0003-inactive-in-hardcore.md).
 *
 * <p>The gametest server is never hardcore: these tests run in the {@code hardcore} environment,
 * which makes the server count as hardcore for their batch only. Each test sets the state it
 * needs, asserts synchronously and disconnects its players.
 */
public class HardcoreGameTests {

	private static final String ENVIRONMENT = "shared_max_hearts_gametest:hardcore";
	private static final ResourceKey<Recipe<?>> LIFE_CRYSTAL_RECIPE =
			ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("shared_max_hearts", "life_crystal"));
	/** Other recipes that give the Life Crystal, as a datapack could add (gametest resources). */
	private static final ResourceKey<Recipe<?>> DATAPACK_SHAPELESS = testRecipe("crystal_shapeless");
	private static final ResourceKey<Recipe<?>> DATAPACK_SMELTING = testRecipe("crystal_smelting");
	private static final ResourceKey<Recipe<?>> DATAPACK_STONECUTTING = testRecipe("crystal_stonecutting");

	private static ResourceKey<Recipe<?>> testRecipe(String path) {
		return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("shared_max_hearts_gametest", path));
	}

	private static void reset(MinecraftServer server, int value) {
		server.setDifficulty(Difficulty.HARD, true);
		server.getGameRules().set(ModGameRules.MAX_HEARTS, MaxHearts.DEFAULT_CAP, server);
		server.getGameRules().set(ModGameRules.DEATH_LOSS_HARD, 4, server);
		TeamMaxHearts.set(server, new MaxHearts(value, false));
	}

	@GameTest(environment = ENVIRONMENT)
	public void getAnswersInactive(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 14);

		helper.assertValueEqual(runCommand(server, "maxhearts get"), "Max Hearts: inactive in hardcore", "get");
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void setIsRefused(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 14);

		helper.assertValueEqual(runCommand(server, "maxhearts set 0"), "Command inactive in hardcore", "set 0");
		helper.assertValueEqual(runCommand(server, "maxhearts set 8"), "Command inactive in hardcore", "set 8");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(14, false), "value unchanged, no Game Over");
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void playersKeepVanillaMaxHealthAndADeathCostsNothing(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 4);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		RecordingPlayer witness = RecordingPlayer.join(helper, "Witness");
		helper.assertValueEqual(alex.getMaxHealth(), 20.0f, "vanilla max health at join, whatever the stored value");

		alex.kill(helper.getLevel());

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(4, false), "value unchanged by the death");
		helper.assertTrue(witness.chat().stream().noneMatch(line -> line.contains("Max Hearts")), "no Max Hearts message: " + witness.chat());
		helper.assertValueEqual(witness.getMaxHealth(), 20.0f, "witness's max health");
		ServerPlayer respawned = server.getPlayerList().respawn(alex, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(respawned.getMaxHealth(), 20.0f, "vanilla max health after respawn");
		server.getPlayerList().remove(respawned);
		server.getPlayerList().remove(witness);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aDeathAtTheLastHalfHeartDoesNotEndTheGame(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 1);
		RecordingPlayer alex = RecordingPlayer.join(helper, "Alex");
		RecordingPlayer bob = RecordingPlayer.join(helper, "Bob");

		alex.kill(helper.getLevel());
		ServerPlayer respawned = server.getPlayerList().respawn(alex, false, Entity.RemovalReason.KILLED);

		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(1, false), "no Game Over");
		helper.assertValueEqual(bob.gameMode.getGameModeForPlayer(), GameType.SURVIVAL, "Bob's game mode");
		helper.assertValueEqual(respawned.gameMode.getGameModeForPlayer(), GameType.SURVIVAL, "the mod does not make the dead a spectator");
		server.getPlayerList().remove(respawned);
		server.getPlayerList().remove(bob);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aStoredGameOverIsNotEnforced(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		TeamMaxHearts.set(server, new MaxHearts(0, true));

		GameOverGameTests.Watcher latecomer = GameOverGameTests.Watcher.join(helper, new GameProfile(UUID.randomUUID(), "Latecomer"));

		helper.assertTrue(latecomer.gameMode.getGameModeForPlayer() != GameType.SPECTATOR, "the latecomer was made a spectator");
		helper.assertTrue(!latecomer.titles().contains("Game Over"), "the latecomer got the end title: " + latecomer.titles());
		reset(server, 20);
		server.getPlayerList().remove(latecomer);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void theCrystalIsRefusedAndKept(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		reset(server, 16);
		LifeCrystalGameTests.ListeningPlayer alex = LifeCrystalGameTests.ListeningPlayer.join(helper, "Alex");
		alex.player().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LIFE_CRYSTAL, 2));

		InteractionResult started = alex.useCrystal(helper);

		helper.assertTrue(started instanceof InteractionResult.Fail, "the use was not refused: " + started);
		helper.assertTrue(!alex.player().isUsingItem(), "the refused use still animates");
		helper.assertValueEqual(alex.player().getMainHandItem().getCount(), 2, "crystals left");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(16, false), "Max Hearts");
		helper.assertTrue(alex.actionBar().contains("The Life Crystal is inactive in hardcore"), "action bar: " + alex.actionBar());

		alex.finishUsing(helper); // even if a use got through
		helper.assertValueEqual(alex.player().getMainHandItem().getCount(), 2, "crystals left after a finished use");
		helper.assertValueEqual(TeamMaxHearts.get(server), new MaxHearts(16, false), "Max Hearts after a finished use");
		server.getPlayerList().remove(alex.player());
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void theRecipeCannotBeCrafted(GameTestHelper helper) {
		ItemStack o = new ItemStack(Items.GOLD_INGOT);
		ItemStack a = new ItemStack(Items.AMETHYST_SHARD);
		ItemStack p = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
		CraftingInput grid = CraftingInput.of(3, 3, List.of(
				o, a, o,
				a, p, a,
				o, a, o));
		RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();

		var found = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
		helper.assertTrue(found.isEmpty() || !found.get().value().assemble(grid).is(ModItems.LIFE_CRYSTAL),
				"the Life Crystal can be crafted in hardcore");
		var hinted = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel(), LIFE_CRYSTAL_RECIPE);
		helper.assertTrue(hinted.isEmpty(), "the last-used recipe hint still crafts the Life Crystal");
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void theRecipeIsNotAddedToTheRecipeBook(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		List<RecipeHolder<?>> recipes = new ArrayList<>();
		for (ResourceKey<Recipe<?>> key : List.of(LIFE_CRYSTAL_RECIPE, DATAPACK_SHAPELESS, DATAPACK_SMELTING, DATAPACK_STONECUTTING)) {
			recipes.add(server.getRecipeManager().byKey(key).orElseThrow());
		}
		RecipeHolder<?> other = server.getRecipeManager().byKey(
				ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("stick"))).orElseThrow();
		recipes.add(other);
		ServerPlayer alex = helper.makeMockServerPlayerInLevel();

		int added = alex.awardRecipes(recipes);

		helper.assertValueEqual(added, 1, "recipes added to the book (only the stick)");
		for (RecipeHolder<?> recipe : recipes.subList(0, 4)) {
			helper.assertTrue(!alex.getRecipeBook().contains(recipe.id()), "a Life Crystal recipe is in the recipe book: " + recipe.id());
		}
		helper.assertTrue(alex.getRecipeBook().contains(other.id()), "the other recipe was not added");
		server.getPlayerList().remove(alex);
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aShapelessRecipeUnderAnotherIdCannotBeCrafted(GameTestHelper helper) {
		CraftingInput grid = shapelessGrid();
		RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();

		helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).isEmpty(),
				"a datapack shapeless recipe crafts the Life Crystal in hardcore");
		helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel(), DATAPACK_SHAPELESS).isEmpty(),
				"the last-used recipe hint still crafts the Life Crystal");
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aSmeltingRecipeCannotBeUsed(GameTestHelper helper) {
		var found = helper.getLevel().getServer().getRecipeManager()
				.getRecipeFor(RecipeType.SMELTING, smeltingInput(), helper.getLevel());

		helper.assertTrue(found.isEmpty(), "a datapack smelting recipe gives the Life Crystal in hardcore");
		helper.succeed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void aStonecuttingRecipeGivesNothing(GameTestHelper helper) {
		ServerPlayer alex = helper.makeMockServerPlayerInLevel();

		ItemStack result = stonecut(alex);

		helper.assertTrue(result.isEmpty(), "the stonecutter gives " + result + " in hardcore");
		helper.getLevel().getServer().getPlayerList().remove(alex);
		helper.succeed();
	}

	/** Outside hardcore, the test datapack recipes do give the Life Crystal (so the hardcore tests above test something). */
	@GameTest
	public void outsideHardcoreTheDatapackRecipesGiveTheCrystal(GameTestHelper helper) {
		RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
		CraftingInput grid = shapelessGrid();
		var crafted = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
		helper.assertTrue(crafted.isPresent() && crafted.get().value().assemble(grid).is(ModItems.LIFE_CRYSTAL), "shapeless: " + crafted);
		SingleRecipeInput ore = smeltingInput();
		var smelted = recipes.getRecipeFor(RecipeType.SMELTING, ore, helper.getLevel());
		helper.assertTrue(smelted.isPresent() && smelted.get().value().assemble(ore).is(ModItems.LIFE_CRYSTAL), "smelting: " + smelted);
		ServerPlayer alex = helper.makeMockServerPlayerInLevel();
		ItemStack cut = stonecut(alex);
		helper.assertTrue(cut.is(ModItems.LIFE_CRYSTAL), "stonecutting: " + cut);
		helper.getLevel().getServer().getPlayerList().remove(alex);
		helper.succeed();
	}

	private static CraftingInput shapelessGrid() {
		return CraftingInput.of(2, 1, List.of(new ItemStack(Items.HEART_OF_THE_SEA), new ItemStack(Items.NETHER_STAR)));
	}

	private static SingleRecipeInput smeltingInput() {
		return new SingleRecipeInput(new ItemStack(Items.ECHO_SHARD));
	}

	/** Puts the stonecutting ingredient in a stonecutter, picks the first option and returns the result slot. */
	private static ItemStack stonecut(ServerPlayer player) {
		StonecutterMenu menu = new StonecutterMenu(1, player.getInventory());
		menu.container.setItem(0, new ItemStack(Items.CRYING_OBSIDIAN));
		menu.clickMenuButton(player, 0);
		return menu.getSlot(StonecutterMenu.RESULT_SLOT).getItem();
	}

	/** Runs a command as the server (op) and returns its first feedback line. */
	private static String runCommand(MinecraftServer server, String command) {
		List<Component> out = new ArrayList<>();
		CommandSource capture = new CommandSource() {
			@Override public void sendSystemMessage(Component message) { out.add(message); }
			@Override public boolean acceptsSuccess() { return true; }
			@Override public boolean acceptsFailure() { return true; }
			@Override public boolean shouldInformAdmins() { return false; }
		};
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSource(capture), command);
		return out.isEmpty() ? "<no output>" : out.getFirst().getString();
	}
}
