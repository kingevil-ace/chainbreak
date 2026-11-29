package com.example.chainbreak.client.autotool;

import com.example.chainbreak.config.ChainBreakConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class AutoToolHandler {
	private static final int HOTBAR_SIZE = 9;
	private static final int MAIN_INVENTORY_END = 36;

	private static int previousHotbarSlot = -1;
	private static final List<int[]> SWAP_HISTORY = new ArrayList<>();

	private AutoToolHandler() {
	}

	public static boolean selectBestTool(Minecraft minecraft, MultiPlayerGameMode gameMode, BlockPos pos) {
		ChainBreakConfig config = ChainBreakConfig.getInstance();
		if (!config.autoToolEnabled) {
			return false;
		}

		LocalPlayer player = minecraft.player;
		ClientLevel level = minecraft.level;
		if (player == null || level == null) {
			return false;
		}

		if (player.isCreative() || player.isSpectator()) {
			return false;
		}

		if (player.blockActionRestricted(level, pos, gameMode.getPlayerMode())) {
			return false;
		}

		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			return false;
		}

		float hardness = state.getDestroySpeed(level, pos);
		if (hardness <= 0.0F) {
			return false;
		}

		Inventory inventory = player.getInventory();
		int currentSlot = inventory.getSelectedSlot();
		int searchEnd = config.autoToolSearchInventory ? MAIN_INVENTORY_END : HOTBAR_SIZE;

		int bestSlot = -1;
		double bestScore = -1.0;

		for (int slot = 0; slot < searchEnd; slot++) {
			ItemStack stack = inventory.getItem(slot);
			double score = scoreCandidate(stack, state, slot, currentSlot, config.autoToolPreferShears);
			if (score > bestScore) {
				bestScore = score;
				bestSlot = slot;
			}
		}

		if (bestSlot < 0 || bestSlot == currentSlot) {
			return false;
		}

		if (config.autoToolReturnSlot && previousHotbarSlot < 0) {
			previousHotbarSlot = currentSlot;
		}

		if (bestSlot < HOTBAR_SIZE) {
			inventory.setSelectedSlot(bestSlot);
			return true;
		}

		int targetHotbarSlot = findSwapTargetHotbarSlot(inventory, currentSlot);
		gameMode.handleContainerInput(
				player.inventoryMenu.containerId,
				bestSlot,
				targetHotbarSlot,
				ContainerInput.SWAP,
				player
		);
		inventory.setSelectedSlot(targetHotbarSlot);

		if (config.autoToolReturnSlot) {
			SWAP_HISTORY.add(new int[]{bestSlot, targetHotbarSlot});
		}
		return true;
	}

	public static void onClientTick(Minecraft minecraft) {
		if (previousHotbarSlot < 0 && SWAP_HISTORY.isEmpty()) {
			return;
		}

		LocalPlayer player = minecraft.player;
		MultiPlayerGameMode gameMode = minecraft.gameMode;
		if (player == null || gameMode == null) {
			clearReturnState();
			return;
		}

		if (minecraft.options.keyAttack.isDown() || gameMode.isDestroying()) {
			return;
		}

		if (ChainBreakConfig.getInstance().autoToolReturnSlot) {
			for (int i = SWAP_HISTORY.size() - 1; i >= 0; i--) {
				int[] swap = SWAP_HISTORY.get(i);
				int invSlot = swap[0];
				int hotbarSlot = swap[1];
				if (invSlot >= HOTBAR_SIZE && invSlot < MAIN_INVENTORY_END
						&& hotbarSlot >= 0 && hotbarSlot < HOTBAR_SIZE) {
					gameMode.handleContainerInput(
							player.inventoryMenu.containerId,
							invSlot,
							hotbarSlot,
							ContainerInput.SWAP,
							player
					);
				}
			}
			if (previousHotbarSlot >= 0 && previousHotbarSlot < HOTBAR_SIZE) {
				player.getInventory().setSelectedSlot(previousHotbarSlot);
			}
		}

		clearReturnState();
	}

	private static void clearReturnState() {
		previousHotbarSlot = -1;
		SWAP_HISTORY.clear();
	}

	private static int findSwapTargetHotbarSlot(Inventory inventory, int currentSlot) {
		for (int i = 0; i < HOTBAR_SIZE; i++) {
			if (inventory.getItem(i).isEmpty()) {
				return i;
			}
		}
		return currentSlot;
	}

	private static double scoreCandidate(
			ItemStack stack,
			BlockState state,
			int slot,
			int currentSlot,
			boolean preferShears
	) {
		if (stack.isEmpty()) {
			return -1.0;
		}

		boolean requiresCorrectTool = state.requiresCorrectToolForDrops();
		boolean isCorrectTool = stack.isCorrectToolForDrops(state);
		if (requiresCorrectTool && !isCorrectTool) {
			return -1.0;
		}

		boolean isSword = stack.is(ItemTags.SWORDS);
		boolean swordIntended = state.is(Blocks.COBWEB) || state.is(BlockTags.SWORD_INSTANTLY_MINES);
		if (isSword && !swordIntended) {
			return -1.0;
		}

		float baseSpeed = stack.getDestroySpeed(state);
		if (!requiresCorrectTool && baseSpeed <= 1.0F) {
			return -1.0;
		}

		int efficiencyLevel = 0;
		boolean hasSilkTouch = false;
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getEnchantments().entrySet()) {
			Holder<Enchantment> holder = entry.getKey();
			int level = entry.getIntValue();
			if (level <= 0) {
				continue;
			}
			if (holder.is(Enchantments.EFFICIENCY)) {
				efficiencyLevel = level;
			} else if (holder.is(Enchantments.SILK_TOUCH)) {
				hasSilkTouch = true;
			}
		}

		double effectiveSpeed = baseSpeed;
		if (baseSpeed > 1.0F && efficiencyLevel > 0) {
			effectiveSpeed += (efficiencyLevel * efficiencyLevel + 1);
		}

		double score = effectiveSpeed;

		if (requiresCorrectTool && isCorrectTool) {
			score += 10000.0;
		}

		if (preferShears && isShearHarvestBlock(state)) {
			boolean isShears = stack.getItem() instanceof ShearsItem;
			boolean silkTouchLeafTool = hasSilkTouch && state.is(BlockTags.LEAVES) && baseSpeed > 1.0F;
			if (isShears || silkTouchLeafTool) {
				score += 1000.0;
			}
		}

		if (slot < HOTBAR_SIZE) {
			score += 0.5;
		}

		if (slot == currentSlot) {
			score += 0.25;
		}

		if (stack.isDamageableItem() && stack.nextDamageWillBreak()) {
			score -= 0.1;
		}

		return score;
	}

	private static boolean isShearHarvestBlock(BlockState state) {
		return state.is(BlockTags.LEAVES)
				|| state.is(Blocks.COBWEB)
				|| state.is(BlockTags.SHEARS_EXTREME_BREAKING_SPEED)
				|| state.is(BlockTags.SHEARS_MAJOR_BREAKING_SPEED)
				|| state.is(BlockTags.SHEARS_MINOR_BREAKING_SPEED);
	}
}
