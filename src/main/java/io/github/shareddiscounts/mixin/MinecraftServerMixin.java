package io.github.shareddiscounts.mixin;

import io.github.shareddiscounts.Config;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
	@Shadow
	public abstract Path getServerDirectory();

	@Inject(method = "runServer", at = @At("HEAD"))
	private void sharedDiscounts$loadConfig(CallbackInfo ci) {
		Config.load(this.getServerDirectory());
	}

	@Inject(method = "reloadResources", at = @At("HEAD"))
	private void sharedDiscounts$reloadConfig(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
		Config.load(this.getServerDirectory());
	}
}
