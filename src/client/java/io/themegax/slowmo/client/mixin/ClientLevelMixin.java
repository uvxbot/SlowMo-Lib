package io.themegax.slowmo.client.mixin;

import io.themegax.slowmo.client.ClientTickController;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    // The local player (and what it rides) is ticked on the player clock, not in the world's entity loop
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void slowmo$skipLocalPlayer(Entity entity, CallbackInfo ci) {
        if (ClientTickController.shouldSkipInWorldTick(entity)) {
            ci.cancel();
        }
    }
}
