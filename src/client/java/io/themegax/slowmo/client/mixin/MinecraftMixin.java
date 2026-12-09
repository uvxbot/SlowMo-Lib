package io.themegax.slowmo.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.themegax.slowmo.client.ClientTickController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.world.TickRateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    // ---- Frame loop (runTick) ----

    @Inject(method = "runTick", at = @At("HEAD"))
    private void slowmo$beginFrame(boolean advanceGameTime, CallbackInfo ci) {
        ClientTickController.beginFrame((Minecraft) (Object) this);
    }

    // Vanilla's timer follows the local player's tickrate instead of the world's
    @Inject(method = "getTickTargetMillis", at = @At("HEAD"), cancellable = true)
    private void slowmo$playerTickTarget(float defaultTickTargetMillis, CallbackInfoReturnable<Float> cir) {
        Float millis = ClientTickController.playerTickTargetMillis((Minecraft) (Object) this);
        if (millis != null) {
            cir.setReturnValue(millis);
        }
    }

    // Vanilla runs at most 10 ticks per frame; SlowMo makes it configurable so high tickrates can keep up
    @ModifyConstant(method = "runTick", constant = @Constant(intValue = 10))
    private int slowmo$maxTicksPerFrame(int vanillaMax) {
        return ClientTickController.maxTicksPerFrame(vanillaMax);
    }

    // Animated textures belong to the world clock
    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;tick()V"))
    private boolean slowmo$texturesOnWorldClock(TextureManager textureManager) {
        return !ClientTickController.isDecoupled();
    }

    // Right after the player-rate ticks and before rendering ("Render" error section)
    @Inject(method = "runTick", at = @At(value = "CONSTANT", args = "stringValue=Render"))
    private void slowmo$runWorldTicks(boolean advanceGameTime, CallbackInfo ci) {
        ClientTickController.runWorldTicks((Minecraft) (Object) this, advanceGameTime);
    }

    @Inject(method = "runTick", at = @At("TAIL"))
    private void slowmo$endFrame(boolean advanceGameTime, CallbackInfo ci) {
        ClientTickController.endFrame((Minecraft) (Object) this);
    }

    // ---- Minecraft.tick(): the world parts move to the world clock while the player has its own rate ----

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/TickRateManager;tick()V"))
    private boolean slowmo$tickRateManagerOnWorldClock(TickRateManager tickRateManager) {
        return !ClientTickController.isDecoupled();
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;tickEntities()V"))
    private void slowmo$tickPlayerOnly(ClientLevel level, Operation<Void> original) {
        if (ClientTickController.isDecoupled()) {
            ClientTickController.tickLocalPlayerStack((Minecraft) (Object) this, level);
        } else {
            original.call(level);
        }
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;tickBlockEntities()V"))
    private boolean slowmo$blockEntitiesOnWorldClock(ClientLevel level) {
        return !ClientTickController.isDecoupled();
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;tick(Ljava/util/function/BooleanSupplier;)V"))
    private boolean slowmo$levelOnWorldClock(ClientLevel level, BooleanSupplier haveTime) {
        return !ClientTickController.isDecoupled();
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;animateTick(III)V"))
    private boolean slowmo$animateTickOnWorldClock(ClientLevel level, int x, int y, int z) {
        return !ClientTickController.isDecoupled();
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;tick()V"))
    private boolean slowmo$particlesOnWorldClock(ParticleEngine particleEngine) {
        return !ClientTickController.isDecoupled();
    }
}
