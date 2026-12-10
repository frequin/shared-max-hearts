package io.github.frequin.sharedmaxhearts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.item.crafting.Recipe;

import io.github.frequin.sharedmaxhearts.LifeCrystalRecipes;

/** In hardcore, a recipe that gives the Life Crystal is skipped like a special recipe: never added to the recipe book. */
@Mixin(ServerRecipeBook.class)
abstract class ServerRecipeBookMixin {

	@WrapOperation(method = "addRecipes",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;isSpecial()Z"))
	private boolean sharedMaxHearts$noLifeCrystalInHardcore(Recipe<?> recipe, Operation<Boolean> original,
			@Local(argsOnly = true) ServerPlayer player) {
		return original.call(recipe) || LifeCrystalRecipes.isBlocked(recipe, player.level());
	}
}
