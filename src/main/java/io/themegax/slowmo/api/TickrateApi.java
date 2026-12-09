package io.themegax.slowmo.api;

import io.themegax.slowmo.SlowmoMain;
import io.themegax.slowmo.ext.PlayerEntityExt;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import static io.themegax.slowmo.SlowmoMain.updateClientTickrate;
import static io.themegax.slowmo.SlowmoMain.updateServerTickrate;

@SuppressWarnings("unused")
public class TickrateApi {
    /** Sets how many times per second this player ticks, independently of the world. Call on the server. */
    public static void setPlayerTickrate(float tps, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            updateClientTickrate(tps, serverPlayer);
        } else {
            ((PlayerEntityExt) player).setPlayerTicks(SlowmoMain.clampTickrate(tps));
        }
    }

    public static float getPlayerTickrate(Player player) {
        return ((PlayerEntityExt) player).getPlayerTicks();
    }

    /** Sets the world (server) tickrate. Same as vanilla's /tick rate, but allows 0.1 to 1000 TPS. */
    public static void setServerTickrate(float tps, MinecraftServer server) {
        updateServerTickrate(tps, server);
    }

    public static float getServerTickrate(MinecraftServer server) {
        return server.tickRateManager().tickrate();
    }

    public static float getDefaultTickrate() {
        return SlowmoMain.DEFAULT_TICKRATE;
    }
}
