package io.themegax.slowmo.mixin;

import io.themegax.slowmo.SlowmoMain;
import net.minecraft.world.TickRateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(TickRateManager.class)
public abstract class TickRateManagerMixin {
    // Vanilla never goes below 1 TPS; SlowMo allows down to 0.1 TPS (on both the server and the client copy)
    @ModifyConstant(method = "setTickRate", constant = @Constant(floatValue = 1.0F))
    private float slowmo$lowerMinimumTickrate(float vanillaMinimum) {
        return SlowmoMain.MIN_TICKRATE;
    }
}
