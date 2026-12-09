package io.themegax.slowmo.gametest;

import io.themegax.slowmo.SlowmoMain;
import io.themegax.slowmo.client.ClientTickController;
import io.themegax.slowmo.client.SlowmoClient;
import io.themegax.slowmo.client.SlowmoEffects;
import io.themegax.slowmo.ext.PlayerEntityExt;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SlowmoClientGameTest implements FabricClientGameTest {
    private static final Logger LOG = LoggerFactory.getLogger("SlowMo GameTest");
    private final List<String> failures = new ArrayList<>();

    record Rates(double clientPlayer, double clientPig, double serverPlayer, double serverPig, double seconds) {
        @Override
        public String toString() {
            return String.format(Locale.ROOT, "client player %.1f/s, client pig %.1f/s, server player %.1f/s, server pig %.1f/s (%.1fs)",
                    clientPlayer, clientPig, serverPlayer, serverPig, seconds);
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            TestServerContext server = world.getServer();
            world.getConnection().waitForChunksRender();
            server.runCommand("execute as @p at @s run summon minecraft:pig ~3 ~ ~");
            context.waitTicks(40);

            Rates normal = measure(context, server, 40);
            LOG.info("[normal] {}", normal);
            expect("normal", normal, 20, 20, 20, 20);
            context.takeScreenshot("slowmo-0-normal");

            server.runCommand("slowmo 5 server");
            context.waitTicks(60); // past the 2 s color/pitch fade
            Rates worldSlow = measure(context, server, 60);
            LOG.info("[world 5, player 20] {}", worldSlow);
            expectServer("world 5, player 20", worldSlow, 20, 5);
            near("world 5, player 20 client pig", worldSlow.clientPig, 5);
            check("gamerule follows /slowmo", server.computeOnServer(s -> s.getGameRules().get(SlowmoMain.WORLD_TICK_SPEED)) == 5.0);
            check("client is decoupled", context.computeOnClient(mc -> ClientTickController.isDecoupled()));
            float saturation = context.computeOnClient(mc -> SlowmoEffects.saturation);
            float pitch = context.computeOnClient(mc -> SlowmoEffects.soundPitch);
            LOG.info("[world 5] saturation {}, sound pitch {}", saturation, pitch);
            check("screen desaturated", saturation < 0.6f);
            check("sound pitch lowered", pitch < 0.6f);
            context.takeScreenshot("slowmo-1-world-5tps");

            server.runCommand("slowmo 10 player @a");
            context.waitTicks(20);
            Rates playerSlow = measure(context, server, 40);
            LOG.info("[world 5, player 10] {}", playerSlow);
            expectServer("world 5, player 10", playerSlow, 10, 5);
            near("world 5, player 10 client pig", playerSlow.clientPig, 5);

            // World faster than the player: the client runs the pig on the world clock and itself on the player clock
            server.runCommand("slowmo 40 server");
            context.waitTicks(20);
            Rates worldFast = measure(context, server, 40);
            LOG.info("[world 40, player 10] {}", worldFast);
            near("world 40, player 10 client player", worldFast.clientPlayer, 10);
            near("world 40, player 10 client pig", worldFast.clientPig, 40);
            check("client is decoupled (world 40, player 10)", context.computeOnClient(mc -> ClientTickController.isDecoupled()));

            server.runCommand("slowmo 40 all");
            context.waitTicks(40);
            Rates fast = measure(context, server, 120);
            LOG.info("[all 40] {}", fast);
            expect("all 40", fast, 40, 40, 40, 40);
            check("client is coupled when rates match", !context.computeOnClient(mc -> ClientTickController.isDecoupled()));

            server.runCommand("slowmo reset");
            context.waitTicks(20);
            Rates reset = measure(context, server, 40);
            LOG.info("[reset] {}", reset);
            expect("reset", reset, 20, 20, 20, 20);

            server.runCommand("tick rate 4");
            context.waitTicks(20);
            check("vanilla /tick rate saved to gamerule", server.computeOnServer(s -> s.getGameRules().get(SlowmoMain.WORLD_TICK_SPEED)) == 4.0);
            Rates vanillaTick = measure(context, server, 40);
            LOG.info("[vanilla /tick rate 4] {}", vanillaTick);
            expectServer("vanilla /tick rate 4", vanillaTick, 20, 4);
            near("vanilla /tick rate 4 client pig", vanillaTick.clientPig, 4);

            server.runCommand("gamerule slowmo:world_tick_speed 0.5");
            context.waitTicks(20);
            float serverRate = server.computeOnServer(s -> s.tickRateManager().tickrate());
            float clientRate = context.computeOnClient(mc -> mc.level.tickRateManager().tickrate());
            LOG.info("[gamerule 0.5] server tickrate {}, client tickrate {}", serverRate, clientRate);
            check("gamerule sets 0.5 TPS on server", serverRate == 0.5f);
            check("0.5 TPS reaches the client", clientRate == 0.5f);
            context.takeScreenshot("slowmo-2-world-0.5tps");

            server.runCommand("slowmo reset");
            server.runCommand("slowmo 12 player @a");
            context.waitTicks(20);
        }

        // Player tickrate is saved with the player and sent again on join
        try (TestSingleplayerContext world = save.open()) {
            world.getConnection().waitForChunksRender();
            context.waitTicks(20);
            float saved = world.getServer().computeOnServer(s -> ((PlayerEntityExt) firstPlayer(s)).getPlayerTicks());
            float client = context.computeOnClient(mc -> SlowmoClient.clientTicksPerSecond);
            LOG.info("[reopened] server player tickrate {}, client tickrate {}", saved, client);
            check("player tickrate saved", saved == 12f);
            check("player tickrate synced on join", client == 12f);
            world.getServer().runCommand("slowmo reset");
        }

        if (!failures.isEmpty()) {
            throw new AssertionError("SlowMo checks failed: " + String.join("; ", failures));
        }
        LOG.info("All SlowMo checks passed");
    }

    private Rates measure(ClientGameTestContext context, TestServerContext server, int clientTicks) {
        int[] c0 = context.computeOnClient(SlowmoClientGameTest::clientCounts);
        int[] s0 = server.computeOnServer(SlowmoClientGameTest::serverCounts);
        long start = System.nanoTime();
        context.waitTicks(clientTicks);
        int[] c1 = context.computeOnClient(SlowmoClientGameTest::clientCounts);
        int[] s1 = server.computeOnServer(SlowmoClientGameTest::serverCounts);
        double seconds = (System.nanoTime() - start) / 1e9;
        return new Rates((c1[0] - c0[0]) / seconds, (c1[1] - c0[1]) / seconds, (s1[0] - s0[0]) / seconds, (s1[1] - s0[1]) / seconds, seconds);
    }

    private static int[] clientCounts(Minecraft mc) {
        Entity pig = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getType() == EntityTypes.PIG) {
                pig = entity;
                break;
            }
        }
        return new int[]{mc.player.tickCount, pig != null ? pig.tickCount : -1};
    }

    private static int[] serverCounts(MinecraftServer server) {
        Entity pig = null;
        for (Entity entity : server.overworld().getAllEntities()) {
            if (entity.getType() == EntityTypes.PIG) {
                pig = entity;
                break;
            }
        }
        return new int[]{firstPlayer(server).tickCount, pig != null ? pig.tickCount : -1};
    }

    private static ServerPlayer firstPlayer(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void expect(String label, Rates rates, double clientPlayer, double clientPig, double serverPlayer, double serverPig) {
        near(label + " client player", rates.clientPlayer, clientPlayer);
        near(label + " client pig", rates.clientPig, clientPig);
        near(label + " server player", rates.serverPlayer, serverPlayer);
        near(label + " server pig", rates.serverPig, serverPig);
    }

    private void expectServer(String label, Rates rates, double serverPlayer, double serverPig) {
        near(label + " server player", rates.serverPlayer, serverPlayer);
        near(label + " server pig", rates.serverPig, serverPig);
    }

    private void near(String label, double actual, double expected) {
        if (Math.abs(actual - expected) > Math.max(1.5, expected * 0.2)) {
            failures.add(String.format(Locale.ROOT, "%s: expected ~%.1f/s, got %.1f/s", label, expected, actual));
        }
    }

    private void check(String label, boolean ok) {
        if (!ok) {
            failures.add(label);
        }
    }
}
