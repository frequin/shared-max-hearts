package io.github.frequin.sharedmaxhearts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import io.github.frequin.sharedmaxhearts.LifeCrystalRecipes;

/**
 * In hardcore, a last-used recipe hint that gives the Life Crystal does not match either (the
 * hint is checked before {@link RecipeMapMixin}'s lookup).
 */
@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin {

	@WrapOperation(
			method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/item/crafting/Recipe;matches(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Z"))
	private boolean sharedMaxHearts$noLifeCrystalHintInHardcore(Recipe<?> recipe, RecipeInput input, Level level,
			Operation<Boolean> original) {
		return original.call(recipe, input, level) && !LifeCrystalRecipes.isBlocked(recipe, level);
	}
}
