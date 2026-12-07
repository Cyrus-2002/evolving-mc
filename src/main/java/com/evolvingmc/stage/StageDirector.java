package com.evolvingmc.stage;

import com.evolvingmc.config.ModConfig;
import com.evolvingmc.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

public final class StageDirector {
    private static int tickCounter;

    private StageDirector() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        WorldEvolutionData data = WorldEvolutionData.get(overworld);
        data.setLastDay(overworld.getDayTime() / 24000L);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ModConfig.ENABLED.get()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (++tickCounter < 100) {
            return;
        }
        tickCounter = 0;

        ServerLevel level = server.overworld();
        WorldEvolutionData data = WorldEvolutionData.get(level);
        long day = level.getDayTime() / 24000L;
        if (day != data.lastDay()) {
            data.setLastDay(day);
        }

        EvolutionStage current = data.stage();
        if (current.id() < EvolutionStage.BALANCE.id()) {
            EvolutionStage next = EvolutionStage.byId(current.id() + 1);
            if (day >= next.fallbackDay()) {
                data.queueStage(next);
            }
        }

        // 黄昏附近让预告生效；/evolving stage 可立即切换，不等黄昏。
        long timeOfDay = level.getDayTime() % 24000L;
        if (data.pendingStage() > current.id() && timeOfDay >= 12000L && timeOfDay <= 13500L) {
            announceStage(server, EvolutionStage.byId(data.pendingStage()));
            data.setStage(EvolutionStage.byId(data.pendingStage()));
        }
    }

    @SubscribeEvent
    public static void onItemPickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            checkMilestone(player, event.getOriginalStack());
        }
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack stack = event.getCrafting();
            checkMilestone(player, stack);
            if (stack.is(ModItems.HUNTER_BLADE.get()) || stack.is(ModItems.QUAKE_HAMMER.get())) {
                WorldEvolutionData data = WorldEvolutionData.get(player.serverLevel());
                data.setFirstBladeCrafted();
                if (data.stage() == EvolutionStage.COUNTER) {
                    advanceImmediately(player.server, EvolutionStage.BALANCE);
                }
            }
        }
    }

    private static void checkMilestone(ServerPlayer player, ItemStack stack) {
        WorldEvolutionData data = WorldEvolutionData.get(player.serverLevel());
        EvolutionStage stage = data.stage();
        if (stage.id() < EvolutionStage.UNEASE.id() && stack.is(Items.IRON_INGOT)) {
            data.queueStage(EvolutionStage.UNEASE);
            player.displayClientMessage(Component.translatable("message.evolvingmc.stage_preview_1")
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        if (stage.id() < EvolutionStage.HUNTING.id() && stack.is(Items.DIAMOND)) {
            data.queueStage(EvolutionStage.HUNTING);
            player.displayClientMessage(Component.translatable("message.evolvingmc.stage_preview_2")
                    .withStyle(ChatFormatting.RED), false);
        }
    }

    public static void onLeaderDefeated(MinecraftServer server) {
        ServerLevel level = server.overworld();
        WorldEvolutionData data = WorldEvolutionData.get(level);
        data.setLeaderDefeated();
        if (data.stage().id() < EvolutionStage.COUNTER.id()) {
            advanceImmediately(server, EvolutionStage.COUNTER);
        }
        if (data.firstBladeCrafted() && data.stage() == EvolutionStage.COUNTER) {
            advanceImmediately(server, EvolutionStage.BALANCE);
        }
    }

    public static void advanceImmediately(MinecraftServer server, EvolutionStage target) {
        WorldEvolutionData data = WorldEvolutionData.get(server.overworld());
        if (target.id() <= data.stage().id()) {
            return;
        }
        data.setStage(target);
        announceStage(server, target);
    }

    public static void setStage(MinecraftServer server, EvolutionStage target) {
        WorldEvolutionData data = WorldEvolutionData.get(server.overworld());
        data.setStage(target);
        data.clearPending();
        announceStage(server, target);
    }

    public static void announceStage(MinecraftServer server, EvolutionStage stage) {
        Component message = Component.translatable("message.evolvingmc.stage_announce",
                Component.translatable("message.evolvingmc.stage" + stage.id()),
                Component.translatable("message.evolvingmc.stage_desc" + stage.id()))
                .withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(message);
            player.displayClientMessage(Component.translatable(
                    "message.evolvingmc.stage_action", stage.id()).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    public static Component status(ServerLevel level) {
        WorldEvolutionData data = WorldEvolutionData.get(level);
        return Component.translatable("message.evolvingmc.command_status",
                data.stage().id(), data.pendingStage(), level.getDayTime() / 24000L);
    }

    public static List<String> stageNames() {
        return java.util.Arrays.stream(EvolutionStage.values()).map(stage -> Integer.toString(stage.id())).toList();
    }
}
