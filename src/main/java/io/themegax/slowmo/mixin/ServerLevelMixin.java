package io.themegax.slowmo.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.themegax.slowmo.SlowmoMain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    // Players (and whatever they ride) tick at their own rate: several times per world tick, or only some world ticks
    @WrapMethod(method = "tickNonPassenger")
    private void slowmo$tickAtPlayerRate(Entity entity, Operation<Void> original) {
        ServerPlayer player = SlowmoMain.playerDrivingTicks(entity);
        if (player == null) {
            original.call(entity);
            return;
        }

        ServerLevel level = (ServerLevel) (Object) this;
        int ticks = SlowmoMain.takeWorldTicks(player, level.getServer());
        for (int i = 0; i < ticks; i++) {
            if (i > 0 && (entity.isRemoved() || entity.level() != level)) {
                break;
            }
            original.call(entity);
        }
    }
}
