package io.themegax.slowmo.mixin;

import io.themegax.slowmo.SlowmoMain;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerTickRateManager.class)
public abstract class ServerTickRateManagerMixin extends TickRateManager {
    @Shadow @Final private MinecraftServer server;

    // Any tickrate change (SlowMo commands, the API or vanilla /tick rate) is saved into the world's gamerule
    @Inject(method = "setTickRate", at = @At("TAIL"))
    private void slowmo$saveTickrate(float rate, CallbackInfo ci) {
        GameRules gameRules = this.server.getGameRules();
        if (gameRules.get(SlowmoMain.WORLD_TICK_SPEED).floatValue() != this.tickrate()) {
            gameRules.set(SlowmoMain.WORLD_TICK_SPEED, (double) this.tickrate(), this.server);
        }
    }
}
