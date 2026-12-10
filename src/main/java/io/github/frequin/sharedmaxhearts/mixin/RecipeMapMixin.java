package io.github.frequin.sharedmaxhearts.mixin;

import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.level.Level;

import io.github.frequin.sharedmaxhearts.LifeCrystalRecipes;

/** In hardcore, a recipe that gives the Life Crystal never matches: every server recipe lookup goes through here. */
@Mixin(RecipeMap.class)
abstract class RecipeMapMixin {

	@ModifyReturnValue(method = "getRecipesFor", at = @At("RETURN"))
	private <T extends Recipe<?>> Stream<RecipeHolder<T>> sharedMaxHearts$noLifeCrystalInHardcore(Stream<RecipeHolder<T>> matching,
			@Local(argsOnly = true) Level level) {
		return matching.filter(recipe -> !LifeCrystalRecipes.isBlocked(recipe.value(), level));
	}
}
