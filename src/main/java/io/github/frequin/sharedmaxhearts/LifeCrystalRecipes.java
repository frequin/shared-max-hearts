package io.github.frequin.sharedmaxhearts;

import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;

/**
 * In hardcore no recipe gives the Life Crystal: none is craftable (crafting table, crafter,
 * furnaces, stonecutter…) and none is added to the recipe book. The recipe is datapack-replaceable,
 * so the block is keyed on what a recipe gives, whatever its type or id.
 * Fabric resource conditions cannot see the world's hardcore flag, hence the runtime filter
 * (mixins on the server recipe lookups and the recipe book). See docs/adr/0003-inactive-in-hardcore.md.
 */
public final class LifeCrystalRecipes {

	private LifeCrystalRecipes() {
	}

	/** Whether this recipe must not be used or learned in this world now. */
	public static boolean isBlocked(Recipe<?> recipe, Level level) {
		return Hardcore.isOn(level) && givesLifeCrystal(recipe, level);
	}

	/** Whether the recipe's result, as shown in the recipe book, is the Life Crystal. */
	private static boolean givesLifeCrystal(Recipe<?> recipe, Level level) {
		ContextMap context = SlotDisplayContext.fromLevel(level);
		return recipe.display().stream()
				.flatMap(display -> display.result().resolveForStacks(context).stream())
				.anyMatch(result -> result.is(ModItems.LIFE_CRYSTAL));
	}
}
