package io.github.frequin.sharedmaxhearts;

import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.ItemLore;

/** The mod's items. The Life Crystal's recipe is in the datapack ({@code recipe/life_crystal.json}). */
public final class ModItems {

	/** Use duration of the Life Crystal, like food. */
	public static final int LIFE_CRYSTAL_USE_TICKS = 32;

	public static final ResourceKey<Item> LIFE_CRYSTAL_KEY =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SharedMaxHearts.MOD_ID, "life_crystal"));

	public static final Item LIFE_CRYSTAL = Registry.register(BuiltInRegistries.ITEM, LIFE_CRYSTAL_KEY,
			new LifeCrystalItem(new Item.Properties()
					.setId(LIFE_CRYSTAL_KEY)
					.stacksTo(16)
					.rarity(Rarity.RARE)
					.component(DataComponents.CONSUMABLE, Consumable.builder()
							.consumeSeconds(LIFE_CRYSTAL_USE_TICKS / 20.0f)
							.animation(ItemUseAnimation.EAT)
							.sound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EMPTY)) // silent
							.hasConsumeParticles(false)
							.build())
					.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable(LifeCrystalItem.TOOLTIP_KEY)
							.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))))));

	private ModItems() {
	}

	/** Forces class loading (so the items are registered during mod init) and lists them in the creative menu. */
	static void register() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
				.register(output -> output.insertAfter(Items.ENCHANTED_GOLDEN_APPLE, LIFE_CRYSTAL));
	}
}
