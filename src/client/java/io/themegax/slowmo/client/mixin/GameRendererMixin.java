package io.themegax.slowmo.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import io.themegax.slowmo.client.ClientTickController;
import io.themegax.slowmo.client.SlowmoEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private RenderTarget mainRenderTarget;
    @Shadow @Final private CrossFrameResourcePool resourcePool;

    // The level (particles, block entities, weather, sky, clouds) is extracted with the world clock's partial tick
    @WrapOperation(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/DeltaTracker;getGameTimeDeltaPartialTick(Z)F"))
    private float slowmo$worldPartialTick(DeltaTracker deltaTracker, boolean ignoreFrozenGame, Operation<Float> original) {
        if (ClientTickController.isDecoupled()) {
            return ClientTickController.worldPartialTick(ignoreFrozenGame);
        }
        return original.call(deltaTracker, ignoreFrozenGame);
    }

    // Desaturates the world while it runs slower than normal
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
    private void slowmo$renderSaturation(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        Identifier effect = SlowmoEffects.saturationEffect();
        if (effect == null) {
            return;
        }
        PostChain postChain = this.minecraft.getShaderManager().getPostChain(effect, LevelTargetBundle.MAIN_TARGETS);
        if (postChain != null) {
            postChain.process(this.mainRenderTarget, this.resourcePool);
        }
    }
}
