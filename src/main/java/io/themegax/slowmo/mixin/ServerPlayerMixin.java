package io.themegax.slowmo.mixin;

import io.themegax.slowmo.config.SlowmoConfig;
import io.themegax.slowmo.ext.PlayerEntityExt;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    // Carries the player's tickrate over to the new player entity after respawning or leaving the End
    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void slowmo$copyTickrate(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo ci) {
        PlayerEntityExt self = (PlayerEntityExt) this;
        PlayerEntityExt old = (PlayerEntityExt) oldPlayer;
        if (restoreAll || SlowmoConfig.get().keepTickrateOnDeath) {
            self.setPlayerTicks(old.getPlayerTicks());
        }
        self.setTickDelta(old.getTickDelta());
        self.setOddTicks(old.getOddTicks());
    }
}
