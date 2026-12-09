package io.themegax.slowmo.registry;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.themegax.slowmo.config.SlowmoConfig;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import static io.themegax.slowmo.SlowmoMain.*;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class CommandRegistry {
    private static final String TPS_ARG = "ticks per second";

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        PermissionCheck check = new PermissionCheck.Require(
                new Permission.HasCommandLevel(PermissionLevel.byId(SlowmoConfig.get().permissionLevel)));
        Predicate<CommandSourceStack> permission = Commands.hasPermission(check);

        LiteralCommandNode<CommandSourceStack> main = dispatcher.register(literal("slowmo")
                .requires(permission)
                .then(literal("reset")
                        .executes(ctx -> { // Everyone and the server back to 20 TPS
                            for (ServerPlayer player : PlayerLookup.all(ctx.getSource().getServer())) {
                                updateClientTickrate(DEFAULT_TICKRATE, player);
                            }
                            updateServerTickrate(DEFAULT_TICKRATE, ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.slowmo.reset"), true);
                            return 1;
                        }))
                .then(argument(TPS_ARG, FloatArgumentType.floatArg(MIN_TICKRATE, MAX_TICKRATE))
                        .then(literal("all")
                                .executes(ctx -> { // Affects everyone and the server
                                    float tps = FloatArgumentType.getFloat(ctx, TPS_ARG);
                                    for (ServerPlayer player : PlayerLookup.all(ctx.getSource().getServer())) {
                                        updateClientTickrate(tps, player);
                                    }
                                    updateServerTickrate(tps, ctx.getSource().getServer());
                                    sendChanged(ctx.getSource(), "command.slowmo.all", tps);
                                    return 1;
                                }))
                        .then(literal("server")
                                .executes(ctx -> { // Affects only the world
                                    float tps = FloatArgumentType.getFloat(ctx, TPS_ARG);
                                    updateServerTickrate(tps, ctx.getSource().getServer());
                                    sendChanged(ctx.getSource(), "command.slowmo.server", tps);
                                    return 1;
                                }))
                        .then(literal("player")
                                .then(argument("name", EntityArgument.players())
                                        .executes(ctx -> { // Affects specific player(s)
                                            float tps = FloatArgumentType.getFloat(ctx, TPS_ARG);
                                            Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "name");
                                            for (ServerPlayer player : players) {
                                                updateClientTickrate(tps, player);
                                            }
                                            sendChanged(ctx.getSource(), "command.slowmo.client", tps);
                                            return players.size();
                                        })))
                ));

        for (String alias : List.of("ticks", "tps", "tickrate")) {
            dispatcher.register(literal(alias).requires(permission).redirect(main));
        }
    }

    private static void sendChanged(CommandSourceStack source, String targetKey, float tps) {
        String tpsText = tps == (int) tps ? Integer.toString((int) tps) : String.format(Locale.ROOT, "%.2f", tps);
        source.sendSuccess(() -> Component.translatable("command.slowmo.changed_ticks", Component.translatable(targetKey), tpsText), true);
    }
}
