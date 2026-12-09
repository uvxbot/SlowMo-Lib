package io.themegax.slowmo.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.themegax.slowmo.SlowmoMain;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    // Runs (or skips) the player's own movement tick according to the player's tickrate
    @WrapOperation(method = "tickPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;doTick()V"))
    private void slowmo$doTickAtPlayerRate(ServerPlayer player, Operation<Void> original) {
        int ticks = SlowmoMain.takeMovementTicks(player, player.level().getServer());
        for (int i = 0; i < ticks; i++) {
            if (i > 0 && player.isRemoved()) {
                break;
            }
            original.call(player);
        }
    }
}
