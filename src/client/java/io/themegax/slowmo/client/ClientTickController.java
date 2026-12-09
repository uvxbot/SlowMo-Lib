package io.themegax.slowmo.client;

import io.themegax.slowmo.config.SlowmoConfig;
import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

import static io.themegax.slowmo.SlowmoMain.DEFAULT_TICKRATE;

/**
 * Splits the client into two clocks.
 * <ul>
 *     <li>Vanilla's own timer ({@code Minecraft.deltaTracker}) runs at the local player's tickrate. Everything in
 *     {@code Minecraft.tick()} runs on it: input, GUI, sounds, the network connection and the player itself (plus
 *     whatever it rides).</li>
 *     <li>{@link #WORLD_TIMER} runs at the world's tickrate. Every other entity, block entities, the level, ambient
 *     effects, particles and animated textures run on it, and the world is rendered with its partial tick.</li>
 * </ul>
 * When both rates are the same (or the server does not run SlowMo) the client behaves exactly like vanilla.
 */
public final class ClientTickController {
    private static final DeltaTracker.Timer WORLD_TIMER = new DeltaTracker.Timer(DEFAULT_TICKRATE, 0L, ClientTickController::worldTickTargetMillis);

    private static boolean decoupled;
    private static boolean tickingPlayerStack;

    private ClientTickController() {
    }

    /** True while the player and the world tick at different rates this frame. */
    public static boolean isDecoupled() {
        return decoupled;
    }

    public static void beginFrame(Minecraft client) {
        decoupled = computeDecoupled(client);
        SlowmoEffects.onFrame(client);
    }

    private static boolean computeDecoupled(Minecraft client) {
        if (!SlowmoClient.serverHasSlowmo || client.level == null || client.player == null) {
            return false;
        }
        return effectiveWorldTickrate(client.level) != SlowmoClient.clientTicksPerSecond;
    }

    private static float effectiveWorldTickrate(ClientLevel level) {
        TickRateManager tickRateManager = level.tickRateManager();
        // A frozen world ticks at the default rate on the client, like vanilla
        return tickRateManager.runsNormally() ? tickRateManager.tickrate() : DEFAULT_TICKRATE;
    }

    private static float worldTickTargetMillis(float defaultMillis) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            TickRateManager tickRateManager = level.tickRateManager();
            if (tickRateManager.runsNormally()) {
                return tickRateManager.millisecondsPerTick();
            }
        }
        return defaultMillis;
    }

    /** Milliseconds per tick for vanilla's timer, or null to keep vanilla's value. */
    public static @Nullable Float playerTickTargetMillis(Minecraft client) {
        if (!SlowmoClient.serverHasSlowmo || client.level == null) {
            return null;
        }
        return 1000.0F / SlowmoClient.clientTicksPerSecond;
    }

    public static int maxTicksPerFrame(int vanillaMax) {
        return SlowmoClient.serverHasSlowmo ? SlowmoConfig.get().maxClientTicks : vanillaMax;
    }

    /** Runs the world's ticks for this frame. Called right after vanilla's (player rate) ticks. */
    public static void runWorldTicks(Minecraft client, boolean advanceGameTime) {
        if (!advanceGameTime) {
            return;
        }
        int ticks = WORLD_TIMER.advanceGameTime(Util.getMillis());
        ClientLevel level = client.level;
        if (!decoupled || level == null || ticks <= 0) {
            return;
        }

        ProfilerFiller profiler = Profiler.get();
        profiler.push("slowmoWorldTick");
        if (level.tickRateManager().runsNormally()) {
            profiler.push("textures");
            client.getTextureManager().tick();
            profiler.pop();
        }

        int toRun = Math.min(maxTicksPerFrame(10), ticks);
        for (int i = 0; i < toRun && client.level == level; i++) {
            try (Gizmos.TemporaryCollection ignored = client.collectPerTickGizmos()) {
                tickWorld(client, level, profiler);
            }
        }
        profiler.pop();
    }

    // The world half of Minecraft.tick()
    private static void tickWorld(Minecraft client, ClientLevel level, ProfilerFiller profiler) {
        if (client.isPaused()) {
            return;
        }
        level.tickRateManager().tick();

        profiler.push("entities");
        level.tickEntities();
        profiler.popPush("blockEntities");
        level.tickBlockEntities();
        profiler.popPush("level");
        try {
            level.tick(() -> true);
        } catch (Throwable t) {
            CrashReport report = CrashReport.forThrowable(t, "Exception in world tick");
            level.fillReportDetails(report);
            throw new ReportedException(report);
        }

        boolean runsNormally = level.tickRateManager().runsNormally();
        LocalPlayer player = client.player;
        if (runsNormally && player != null) {
            profiler.popPush("animateTick");
            level.animateTick(player.getBlockX(), player.getBlockY(), player.getBlockZ());
        }
        if (runsNormally) {
            profiler.popPush("particles");
            client.particleEngine.tick();
        }
        profiler.pop();
    }

    /** Ticks the local player (and what it rides) during vanilla's player-rate tick. */
    public static void tickLocalPlayerStack(Minecraft client, ClientLevel level) {
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        Entity root = player.getRootVehicle();
        if (root.isRemoved() || !level.isTickingEntity(root)) {
            return;
        }
        tickingPlayerStack = true;
        try {
            level.guardEntityTick(level::tickNonPassenger, root);
        } finally {
            tickingPlayerStack = false;
        }
    }

    public static boolean isLocalPlayerStack(Entity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (entity == player || entity.hasIndirectPassenger(player));
    }

    /** The world tick must not tick the local player: it has its own clock. */
    public static boolean shouldSkipInWorldTick(Entity entity) {
        return decoupled && !tickingPlayerStack && isLocalPlayerStack(entity);
    }

    public static float worldPartialTick(boolean ignoreFrozenGame) {
        return WORLD_TIMER.getGameTimeDeltaPartialTick(ignoreFrozenGame);
    }

    public static void endFrame(Minecraft client) {
        WORLD_TIMER.updatePauseState(client.isPaused());
        WORLD_TIMER.updateFrozenState(client.level != null && !client.level.tickRateManager().runsNormally());
    }
}
