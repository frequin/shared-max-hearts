package io.github.frequin.sharedmaxhearts;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Life Crystal: hold right click (the {@code consumable} component gives the duration and
 * animation) to give +1 heart to the whole Team. The rule is {@link LifeCrystal}.
 *
 * <p>The cap is checked when the use starts (refused without animation, on the client too, from the
 * synced value and cap) and again when it ends, on the server (another player may have reached the
 * cap meanwhile). Every refusal goes through {@link #refusal}.
 */
public class LifeCrystalItem extends Item {

	public static final String TOOLTIP_KEY = SharedMaxHearts.MOD_ID + ".life_crystal.tooltip";
	public static final String USED_KEY = SharedMaxHearts.MOD_ID + ".life_crystal.used";
	public static final String AT_CAP_KEY = SharedMaxHearts.MOD_ID + ".life_crystal.at_cap";
	public static final String HARDCORE_KEY = SharedMaxHearts.MOD_ID + ".life_crystal.hardcore";

	public LifeCrystalItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		Refusal refusal = refusal(level);
		if (refusal != null) {
			if (player instanceof ServerPlayer serverPlayer) {
				refusal.tell(serverPlayer);
			}
			return InteractionResult.FAIL;
		}
		return super.use(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			// Client: predict like the start, the server has the last word.
			return refusal(level) != null ? stack : super.finishUsingItem(stack, level, entity);
		}
		Refusal refusal = refusal(level);
		if (refusal != null) {
			refusal.tell(player);
			player.containerMenu.sendAllDataToRemote(); // the client may have predicted the crystal used up
			return stack;
		}
		MinecraftServer server = player.level().getServer();
		MaxHearts before = TeamMaxHearts.get(server);
		MaxHearts after = LifeCrystal.use(before, TeamMaxHearts.cap(server)).orElseThrow();
		TeamMaxHearts.set(server, after);
		HeartsText.broadcastChange(player, USED_KEY, before.halfHearts(), after.halfHearts());
		return super.finishUsingItem(stack, level, entity);
	}

	/**
	 * Why the Life Crystal cannot be used now, or null if it can. Works on both sides: the server reads
	 * the world value and the gamerule, the client their synced copies (unknown yet: let the server decide).
	 * In hardcore the Life Crystal is inactive; in Game Over it is refused without a message.
	 */
	static @Nullable Refusal refusal(Level level) {
		if (Hardcore.isOn(level)) {
			return new Refusal(Optional.of(Component.translatable(HARDCORE_KEY)));
		}
		MaxHearts current;
		Integer cap;
		if (level.isClientSide()) {
			current = level.globalAttachments().getAttached(MaxHeartsAttachment.TYPE);
			cap = level.globalAttachments().getAttached(MaxHeartsCapAttachment.TYPE);
		} else {
			current = TeamMaxHearts.get(level.getServer());
			cap = TeamMaxHearts.cap(level.getServer());
		}
		if (current == null || cap == null || LifeCrystal.use(current, cap).isPresent()) {
			return null;
		}
		return new Refusal(current.gameOver() ? Optional.empty() : Optional.of(Component.translatable(AT_CAP_KEY)));
	}

	/** A refused use, and what the player is told on the action bar (nothing in Game Over). */
	record Refusal(Optional<Component> message) {

		void tell(ServerPlayer player) {
			message.ifPresent(player::sendOverlayMessage);
		}
	}

}
