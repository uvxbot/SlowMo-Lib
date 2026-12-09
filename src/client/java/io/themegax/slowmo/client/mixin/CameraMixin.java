package io.themegax.slowmo.client.mixin;

import io.themegax.slowmo.client.ClientTickController;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private @Nullable Level level;
    @Shadow private @Nullable Entity entity;

    // When spectating anything other than ourselves, follow the world clock
    @Inject(method = "getCameraEntityPartialTicks", at = @At("HEAD"), cancellable = true)
    private void slowmo$worldEntityPartialTicks(DeltaTracker deltaTracker, CallbackInfoReturnable<Float> cir) {
        if (ClientTickController.isDecoupled() && this.level != null && this.entity != null && !ClientTickController.isLocalPlayerStack(this.entity)) {
            cir.setReturnValue(this.level.tickRateManager().isEntityFrozen(this.entity) ? 1.0F : ClientTickController.worldPartialTick(true));
        }
    }
}
