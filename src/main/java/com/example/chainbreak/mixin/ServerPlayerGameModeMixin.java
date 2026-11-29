package com.example.chainbreak.mixin;

import com.example.chainbreak.mining.ChainBreakHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	@Shadow
	protected ServerLevel level;

	@Shadow
	@Final
	protected ServerPlayer player;

	@Shadow
	private GameType gameModeForPlayer;

	@Unique
	private BlockState chainbreak$capturedState;

	@Unique
	private ItemStack chainbreak$capturedTool = ItemStack.EMPTY;

	@Unique
	private boolean chainbreak$capturedCorrectTool;

	@Inject(method = "destroyBlock", at = @At("HEAD"))
	private void chainbreak$beforeDestroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		this.chainbreak$capturedState = null;
		this.chainbreak$capturedTool = ItemStack.EMPTY;
		this.chainbreak$capturedCorrectTool = false;

		if (ChainBreakHandler.isChainBreaking()) {
			return;
		}

		BlockState state = this.level.getBlockState(pos);
		this.chainbreak$capturedState = state;
		this.chainbreak$capturedTool = this.player.getMainHandItem().copy();
		this.chainbreak$capturedCorrectTool = this.player.hasCorrectToolForDrops(state);
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void chainbreak$afterDestroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		BlockState state = this.chainbreak$capturedState;
		ItemStack toolCopy = this.chainbreak$capturedTool;
		boolean hasCorrectTool = this.chainbreak$capturedCorrectTool;

		this.chainbreak$capturedState = null;
		this.chainbreak$capturedTool = ItemStack.EMPTY;
		this.chainbreak$capturedCorrectTool = false;

		if (cir.getReturnValueZ() && state != null && !ChainBreakHandler.isChainBreaking()) {
			ChainBreakHandler.tryChainBreak(
					this.level,
					this.player,
					this.gameModeForPlayer,
					pos.immutable(),
					state,
					toolCopy,
					hasCorrectTool
			);
		}
	}
}
