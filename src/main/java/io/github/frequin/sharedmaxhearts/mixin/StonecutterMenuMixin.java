package io.github.frequin.sharedmaxhearts.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;

import io.github.frequin.sharedmaxhearts.LifeCrystalRecipes;

/** In hardcore, picking a stonecutter option that gives the Life Crystal gives nothing (the options skip the recipe lookup). */
@Mixin(StonecutterMenu.class)
abstract class StonecutterMenuMixin {

	@Shadow
	@Final
	private Level level;

	@ModifyVariable(method = "setupResultSlot", at = @At("STORE"))
	private Optional<RecipeHolder<StonecutterRecipe>> sharedMaxHearts$noLifeCrystalInHardcore(Optional<RecipeHolder<StonecutterRecipe>> used) {
		return used.filter(recipe -> !LifeCrystalRecipes.isBlocked(recipe.value(), level));
	}
}
