package io.themegax.slowmo.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.themegax.slowmo.client.ClientTickController;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/DeltaTracker;getGameTimeDeltaPartialTick(Z)F"))
    private float slowmo$worldPartialTick(DeltaTracker deltaTracker, boolean ignoreFrozenGame, Operation<Float> original) {
        if (ClientTickController.isDecoupled()) {
            return ClientTickController.worldPartialTick(ignoreFrozenGame);
        }
        return original.call(deltaTracker, ignoreFrozenGame);
    }
}
