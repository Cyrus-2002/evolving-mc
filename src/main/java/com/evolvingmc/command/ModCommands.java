package com.evolvingmc.command;

import com.evolvingmc.mutation.PlayerBehavior;
import com.evolvingmc.raid.RaidManager;
import com.evolvingmc.stage.EvolutionStage;
import com.evolvingmc.stage.StageDirector;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ModCommands {
    private ModCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("evolving")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(context -> {
                    context.getSource().sendSuccess(() -> StageDirector.status(context.getSource().getLevel()), false);
                    return 1;
                }))
                .then(Commands.literal("stage")
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 4))
                                .executes(context -> {
                                    int stage = IntegerArgumentType.getInteger(context, "stage");
                                    StageDirector.setStage(context.getSource().getServer(), EvolutionStage.byId(stage));
                                    return 1;
                                })))
                .then(Commands.literal("raid")
                        .then(Commands.literal("start").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            RaidManager.start(player);
                            return 1;
                        }))
                        .then(Commands.literal("stop").executes(context -> {
                            RaidManager.stop(context.getSource().getServer());
                            return 1;
                        })))
                .then(Commands.literal("adapt")
                        .then(Commands.literal("clear").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            PlayerBehavior.clear(player);
                            context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("适应记录已清空"), false);
                            return 1;
                        }))));
    }
}
