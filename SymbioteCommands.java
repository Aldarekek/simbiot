package com.symbiote;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SymbioteCommands {
    private SymbioteCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("symbiote")
                .then(CommandManager.literal("mutate")
                        .executes(ctx -> {
                            SymbioteManager.mutate(ctx.getSource().getPlayerOrThrow(), null);
                            return 1;
                        })
                        .then(CommandManager.argument("mutation", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (MutationType m : MutationType.values()) {
                                        builder.suggest(m.id);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    SymbioteManager.mutate(p, MutationType.byId(StringArgumentType.getString(ctx, "mutation")));
                                    return 1;
                                })))
                .then(CommandManager.literal("status").executes(ctx -> {
                    SymbioteManager.sendStatus(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("body").executes(ctx -> {
                    SymbioteManager.sendBody(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("leave").executes(ctx -> {
                    SymbioteManager.leave(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("palette")
                        .executes(ctx -> {
                            SymbioteManager.sendPalette(ctx.getSource().getPlayerOrThrow());
                            return 1;
                        })
                        .then(CommandManager.argument("hex", StringArgumentType.string())
                                .executes(ctx -> {
                                    SymbioteManager.setTint(ctx.getSource().getPlayerOrThrow(),
                                            StringArgumentType.getString(ctx, "hex"));
                                    return 1;
                                }))
                        .then(CommandManager.literal("reset").executes(ctx -> {
                            SymbioteManager.setTint(ctx.getSource().getPlayerOrThrow(), null);
                            return 1;
                        })))
                .then(CommandManager.literal("remove")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.argument("mutation", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (MutationType m : MutationType.values()) {
                                        builder.suggest(m.id);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    SymbioteManager.removeMutation(p,
                                            MutationType.byId(StringArgumentType.getString(ctx, "mutation")));
                                    return 1;
                                }))));
    }
}
