package com.example.chainbreak.client.mixin;

import com.example.chainbreak.client.autotool.AutoToolHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private void ensureHasSentCarriedItem() {
	}

	@Inject(method = "startDestroyBlock", at = @At("HEAD"))
	private void chainbreak$beforeStartDestroyBlock(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
		if (AutoToolHandler.selectBestTool(this.minecraft, (MultiPlayerGameMode) (Object) this, pos)) {
			this.ensureHasSentCarriedItem();
		}
	}
}
