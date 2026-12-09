package io.themegax.slowmo.client;

import io.themegax.slowmo.SlowmoMain;
import io.themegax.slowmo.network.PlayerTickratePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import static io.themegax.slowmo.SlowmoMain.DEFAULT_TICKRATE;

public class SlowmoClient implements ClientModInitializer {
    /** Ticks per second of the local player (sent by the server). */
    public static float clientTicksPerSecond = DEFAULT_TICKRATE;
    /** True once the server has told us our tickrate, i.e. the server runs SlowMo too. */
    public static boolean serverHasSlowmo = false;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PlayerTickratePayload.TYPE,
                (payload, context) -> context.client().execute(() -> updateClientTickrate(payload.tickrate())));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(SlowmoClient::reset));
    }

    public static void updateClientTickrate(float f) {
        f = SlowmoMain.clampTickrate(f);
        serverHasSlowmo = true;
        if (clientTicksPerSecond != f) {
            clientTicksPerSecond = f;
            SlowmoMain.getLogger().info("Updated client tickrate to {} TPS", f);
        }
    }

    private static void reset() {
        clientTicksPerSecond = DEFAULT_TICKRATE;
        serverHasSlowmo = false;
    }
}
