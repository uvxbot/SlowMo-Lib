package io.themegax.slowmo.mixin;

import io.themegax.slowmo.SlowmoMain;
import io.themegax.slowmo.ext.PlayerEntityExt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static io.themegax.slowmo.SlowmoMain.DEFAULT_TICKRATE;

@Mixin(Player.class)
public abstract class PlayerMixin implements PlayerEntityExt {
    @Unique private float slowmo$playerTicksPerSecond = DEFAULT_TICKRATE;
    @Unique private float slowmo$tickDelta = 0f;
    @Unique private float slowmo$oddTicks = 0f;

    @Override
    public float getPlayerTicks() {
        return this.slowmo$playerTicksPerSecond;
    }

    @Override
    public void setPlayerTicks(float playerTicks) {
        this.slowmo$playerTicksPerSecond = playerTicks;
    }

    @Override
    public float getTickDelta() {
        return this.slowmo$tickDelta;
    }

    @Override
    public void setTickDelta(float tickDelta) {
        this.slowmo$tickDelta = tickDelta;
    }

    @Override
    public float getOddTicks() {
        return this.slowmo$oddTicks;
    }

    @Override
    public void setOddTicks(float oddTicks) {
        this.slowmo$oddTicks = oddTicks;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void slowmo$writeTickrate(ValueOutput output, CallbackInfo ci) {
        output.putFloat("playerTicksPerSecond", this.slowmo$playerTicksPerSecond);
        output.putFloat("tickDelta", this.slowmo$tickDelta);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void slowmo$readTickrate(ValueInput input, CallbackInfo ci) {
        this.slowmo$playerTicksPerSecond = SlowmoMain.clampTickrate(input.getFloatOr("playerTicksPerSecond", DEFAULT_TICKRATE));
        this.slowmo$tickDelta = input.getFloatOr("tickDelta", 0f);
    }
}
