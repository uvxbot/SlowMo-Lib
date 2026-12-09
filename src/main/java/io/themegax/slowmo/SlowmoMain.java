package io.themegax.slowmo;

import io.themegax.slowmo.config.SlowmoConfig;
import io.themegax.slowmo.ext.PlayerEntityExt;
import io.themegax.slowmo.network.PlayerTickratePayload;
import io.themegax.slowmo.registry.CommandRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SlowmoMain implements ModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("SlowMo Lib");

	private static final String MOD_ID = "slowmo";

	public static final float DEFAULT_TICKRATE = 20;
	public static final float MIN_TICKRATE = 0.1f;
	public static final float MAX_TICKRATE = 1000;

	/**
	 * Saved world tick speed. Changing it with /gamerule changes the server tickrate, and any change to the
	 * server tickrate (our commands, the API or vanilla's /tick rate) is written back here so it survives restarts.
	 */
	public static final GameRule<Double> WORLD_TICK_SPEED = GameRuleBuilder.forDouble(DEFAULT_TICKRATE)
			.category(GameRuleCategory.MISC)
			.range(0.1, (double) MAX_TICKRATE)
			.buildAndRegister(id("world_tick_speed"));

	@Override
	public void onInitialize() {
		SlowmoConfig.load();

		PayloadTypeRegistry.clientboundPlay().register(PlayerTickratePayload.TYPE, PlayerTickratePayload.CODEC);

		if (SlowmoConfig.get().tickrateCommands) {
			CommandRegistry.init();
		}

		// Tell each player's client how fast it should tick (on join, respawn and dimension change)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ServerPlayer player) {
				syncPlayerTickrate(player);
			}
		});

		// Restore the saved world tick speed when the server starts
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			float saved = server.getGameRules().get(WORLD_TICK_SPEED).floatValue();
			updateServerTickrate(saved, server);
		});

		GameRuleEvents.changeCallback(WORLD_TICK_SPEED).register((value, server) -> updateServerTickrate(value.floatValue(), server));

		LOGGER.info("SlowMo Lib Initialized");
	}

	public static String getModID() {
		return MOD_ID;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static Logger getLogger() {
		return LOGGER;
	}

	public static float clampTickrate(float f) {
		if (Float.isNaN(f)) {
			return DEFAULT_TICKRATE;
		}
		return Mth.clamp(f, MIN_TICKRATE, MAX_TICKRATE);
	}

	public static void updateServerTickrate(float f, MinecraftServer server) {
		f = clampTickrate(f);
		ServerTickRateManager tickRateManager = server.tickRateManager();
		if (tickRateManager.tickrate() != f) {
			// Vanilla's tick rate manager runs the server loop at this speed and syncs it to every client
			tickRateManager.setTickRate(f);
			LOGGER.info("Updated server tickrate to {} TPS", f);
		}
	}

	public static void updateClientTickrate(float f, ServerPlayer player) {
		f = clampTickrate(f);
		((PlayerEntityExt) player).setPlayerTicks(f);
		syncPlayerTickrate(player);
	}

	public static void syncPlayerTickrate(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, PlayerTickratePayload.TYPE)) {
			ServerPlayNetworking.send(player, new PlayerTickratePayload(((PlayerEntityExt) player).getPlayerTicks()));
		}
	}

	/**
	 * The player whose tickrate drives an entity that is ticked on its own (not as a passenger):
	 * the entity itself if it is a player, otherwise the player steering it or riding it.
	 */
	public static @Nullable ServerPlayer playerDrivingTicks(Entity root) {
		if (root instanceof ServerPlayer player) {
			return player;
		}
		if (!root.isVehicle()) {
			return null;
		}
		if (root.getControllingPassenger() instanceof ServerPlayer player) {
			return player;
		}
		for (Entity passenger : root.getIndirectPassengers()) {
			if (passenger instanceof ServerPlayer player) {
				return player;
			}
		}
		return null;
	}

	/** How many times to tick a player-driven entity during this server tick (player TPS / server TPS, carried over). */
	public static int takeWorldTicks(ServerPlayer player, MinecraftServer server) {
		PlayerEntityExt ext = (PlayerEntityExt) player;
		float ticks = ext.getOddTicks() + ext.getPlayerTicks() / server.tickRateManager().tickrate();
		int whole = (int) ticks;
		ext.setOddTicks(ticks - whole);
		return whole;
	}

	/** Same as {@link #takeWorldTicks}, for the movement tick the network handler runs. */
	public static int takeMovementTicks(ServerPlayer player, MinecraftServer server) {
		PlayerEntityExt ext = (PlayerEntityExt) player;
		float ticks = ext.getTickDelta() + ext.getPlayerTicks() / server.tickRateManager().tickrate();
		int whole = (int) ticks;
		ext.setTickDelta(ticks - whole);
		return whole;
	}
}
