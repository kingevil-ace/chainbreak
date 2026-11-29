package com.example.chainbreak.mining;

import com.example.chainbreak.config.ChainBreakConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ChainBreakHandler {
	private static final ThreadLocal<Boolean> CHAIN_BREAKING = ThreadLocal.withInitial(() -> Boolean.FALSE);

	private ChainBreakHandler() {
	}

	public static boolean isChainBreaking() {
		return CHAIN_BREAKING.get();
	}

	public static void tryChainBreak(
			ServerLevel level,
			ServerPlayer player,
			GameType gameMode,
			BlockPos originPos,
			BlockState originState,
			ItemStack toolCopy,
			boolean hasCorrectTool
	) {
		if (isChainBreaking()) {
			return;
		}

		ChainBreakConfig config = ChainBreakConfig.getInstance();
		if (!shouldActivate(config, player)) {
			return;
		}

		if (!hasCorrectTool || originState.isAir()) {
			return;
		}

		if (originState.getDestroySpeed(level, originPos) < 0.0F) {
			return;
		}

		int maxExtraBlocks = ChainBreakConfig.clampMaxBlocks(config.maxBlocks) - 1;
		if (maxExtraBlocks <= 0) {
			return;
		}

		Block originBlock = originState.getBlock();
		BlockPos startPos = originPos.immutable();
		List<BlockPos> targets = findConnectedBlocks(level, startPos, originBlock, maxExtraBlocks);
		if (targets.isEmpty()) {
			return;
		}

		CHAIN_BREAKING.set(Boolean.TRUE);
		try {
			boolean preventDrops = player.preventsBlockDrops();
			boolean coalesce = config.coalesceDrops;
			List<ItemStack> mergedDrops = (coalesce && !preventDrops) ? new ArrayList<>() : null;

			for (int i = targets.size() - 1; i >= 0; i--) {
				BlockPos targetPos = targets.get(i);
				if (!level.isInWorldBounds(targetPos) || !level.isLoaded(targetPos)) {
					continue;
				}

				BlockState currentState = level.getBlockState(targetPos);
				if (!currentState.is(originBlock)) {
					continue;
				}

				if (currentState.getDestroySpeed(level, targetPos) < 0.0F) {
					continue;
				}

				Block targetBlock = currentState.getBlock();
				if (targetBlock instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) {
					continue;
				}

				if (player.blockActionRestricted(level, targetPos, gameMode)) {
					continue;
				}

				if (!toolCopy.canDestroyBlock(currentState, level, targetPos, player)) {
					continue;
				}

				BlockEntity blockEntity = level.getBlockEntity(targetPos);
				BlockState adjustedState = targetBlock.playerWillDestroy(level, targetPos, currentState, player);
				boolean removed = level.removeBlock(targetPos, false);
				if (!removed) {
					continue;
				}

				targetBlock.destroy(level, targetPos, adjustedState);

				if (preventDrops) {
					continue;
				}

				boolean canHarvest = !adjustedState.requiresCorrectToolForDrops()
						|| toolCopy.isCorrectToolForDrops(adjustedState);
				if (!canHarvest) {
					continue;
				}

				if (coalesce) {
					player.awardStat(Stats.BLOCK_MINED.get(targetBlock));
					List<ItemStack> drops = Block.getDrops(adjustedState, level, targetPos, blockEntity, player, toolCopy);
					for (ItemStack drop : drops) {
						mergeStack(mergedDrops, drop);
					}
					adjustedState.spawnAfterBreak(level, startPos, toolCopy, true);
				} else {
					targetBlock.playerDestroy(level, player, targetPos, adjustedState, blockEntity, toolCopy);
				}
			}

			if (mergedDrops != null) {
				for (ItemStack stack : mergedDrops) {
					if (!stack.isEmpty()) {
						Block.popResource(level, startPos, stack);
					}
				}
			}
		} finally {
			CHAIN_BREAKING.set(Boolean.FALSE);
		}
	}

	private static boolean shouldActivate(ChainBreakConfig config, ServerPlayer player) {
		if (!config.enabled) {
			return false;
		}
		ChainBreakConfig.ActivationMode mode = config.activationMode;
		if (mode == null) {
			mode = ChainBreakConfig.ActivationMode.ALWAYS_EXCEPT_SNEAK;
		}
		return switch (mode) {
			case ALWAYS_EXCEPT_SNEAK -> !player.isShiftKeyDown();
			case ONLY_WHEN_SNEAKING -> player.isShiftKeyDown();
			case ALWAYS -> true;
		};
	}

	private static List<BlockPos> findConnectedBlocks(
			ServerLevel level,
			BlockPos startPos,
			Block originBlock,
			int maxExtraBlocks
	) {
		List<BlockPos> found = new ArrayList<>(Math.min(maxExtraBlocks, 128));
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> visited = new HashSet<>(maxExtraBlocks * 2 + 16);

		visited.add(startPos);
		queue.add(startPos);

		while (!queue.isEmpty() && found.size() < maxExtraBlocks) {
			BlockPos current = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) {
							continue;
						}

						BlockPos neighbor = current.offset(dx, dy, dz);
						if (!visited.add(neighbor)) {
							continue;
						}

						if (!level.isInWorldBounds(neighbor) || !level.isLoaded(neighbor)) {
							continue;
						}

						BlockState neighborState = level.getBlockState(neighbor);
						if (!neighborState.is(originBlock)) {
							continue;
						}

						if (neighborState.getDestroySpeed(level, neighbor) < 0.0F) {
							continue;
						}

						found.add(neighbor);
						if (found.size() >= maxExtraBlocks) {
							return found;
						}
						queue.add(neighbor);
					}
				}
			}
		}

		return found;
	}

	private static void mergeStack(List<ItemStack> merged, ItemStack incoming) {
		if (incoming.isEmpty()) {
			return;
		}

		ItemStack remaining = incoming.copy();
		for (ItemStack existing : merged) {
			if (ItemStack.isSameItemSameComponents(existing, remaining)) {
				int maxStack = Math.max(1, existing.getMaxStackSize());
				int space = maxStack - existing.getCount();
				if (space > 0) {
					int move = Math.min(space, remaining.getCount());
					existing.grow(move);
					remaining.shrink(move);
					if (remaining.isEmpty()) {
						return;
					}
				}
			}
		}

		while (!remaining.isEmpty()) {
			int maxStack = Math.max(1, remaining.getMaxStackSize());
			int split = Math.min(maxStack, remaining.getCount());
			merged.add(remaining.copyWithCount(split));
			remaining.shrink(split);
		}
	}
}
