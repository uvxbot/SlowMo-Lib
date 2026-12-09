package io.themegax.slowmo.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.themegax.slowmo.client.ClientTickController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    // The local player keeps the player clock's partial tick; every other entity uses the world clock's
    @WrapOperation(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private EntityRenderState slowmo$entityPartialTick(LevelExtractor extractor, Entity entity, float partialTick, Operation<EntityRenderState> original) {
        if (ClientTickController.isDecoupled() && !ClientTickController.isLocalPlayerStack(entity)) {
            var level = Minecraft.getInstance().level;
            boolean frozen = level != null && level.tickRateManager().isEntityFrozen(entity);
            partialTick = ClientTickController.worldPartialTick(!frozen);
        }
        return original.call(extractor, entity, partialTick);
    }
}
