package io.themegax.slowmo.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.themegax.slowmo.client.SlowmoEffects;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    // Sounds bend with the world tickrate
    @ModifyReturnValue(method = "calculatePitch", at = @At("RETURN"))
    private float slowmo$tickratePitch(float pitch, SoundInstance instance) {
        return SlowmoEffects.adjustPitch(instance, pitch);
    }
}
