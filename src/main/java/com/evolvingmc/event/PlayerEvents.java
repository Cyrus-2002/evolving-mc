package com.evolvingmc.event;

import com.evolvingmc.mutation.BehaviorType;
import com.evolvingmc.mutation.PlayerBehavior;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerEvents {
    private static final Map<UUID, BlockPos> LAST_PILLAR_POS = new HashMap<>();

    private PlayerEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        BlockPos pos = player.blockPosition();
        BlockPos last = LAST_PILLAR_POS.get(player.getUUID());
        if (last != null && pos.getY() - last.getY() >= 3 && horizontalDistance(last, pos) <= 3.0D) {
            PlayerBehavior.get(player).record(player, BehaviorType.PILLAR, 5.0F);
        }
        LAST_PILLAR_POS.put(player.getUUID(), pos);
        if (player.tickCount % 100 == 0) {
            PlayerBehavior.get(player).save(player);
        }
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // 玩家建设记录由 EnvironmentManager 统一维护；此处只统计高频搭高。
            BlockPos pos = event.getPos();
            if (pos.getY() > player.blockPosition().getY() && pos.getY() - player.blockPosition().getY() <= 3) {
                PlayerBehavior.get(player).record(player, BehaviorType.PILLAR, 0.8F);
            }
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer newPlayer
                && event.getOriginal() instanceof ServerPlayer oldPlayer) {
            PlayerBehavior.get(oldPlayer).copyOnDeath(oldPlayer, newPlayer);
            if (event.isWasDeath()) {
                copyDeathLocation(oldPlayer, newPlayer);
            }
        }
    }

    private static void copyDeathLocation(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        var oldData = oldPlayer.getPersistentData();
        var newData = newPlayer.getPersistentData();
        for (String key : new String[]{"EvolvingDeathTime", "EvolvingDeathDimension",
                "EvolvingDeathX", "EvolvingDeathY", "EvolvingDeathZ"}) {
            if (oldData.contains(key)) {
                newData.put(key, oldData.get(key).copy());
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isEndConquered()) {
            return;
        }
        var data = player.getPersistentData();
        if (data.contains("EvolvingDeathX")) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.evolvingmc.death_location",
                    data.getString("EvolvingDeathDimension"),
                    data.getInt("EvolvingDeathX"), data.getInt("EvolvingDeathY"), data.getInt("EvolvingDeathZ"))
                    .withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        PlayerBehavior behavior = PlayerBehavior.get(player);
        for (com.evolvingmc.mutation.MutationType type : com.evolvingmc.mutation.MutationType.values()) {
            if (type != com.evolvingmc.mutation.MutationType.NONE && behavior.canClaimRescue(type)) {
                behavior.grantRescueReward(type);
                player.getInventory().add(new net.minecraft.world.item.ItemStack(
                        com.evolvingmc.item.ModItems.MUTATION_TISSUE.get(), 4));
                if (type == com.evolvingmc.mutation.MutationType.SHIELD) {
                    player.getInventory().add(new net.minecraft.world.item.ItemStack(
                            com.evolvingmc.item.ModItems.QUAKE_HAMMER.get()));
                } else if (type == com.evolvingmc.mutation.MutationType.STALKER) {
                    player.getInventory().add(new net.minecraft.world.item.ItemStack(
                            com.evolvingmc.item.ModItems.SUPPRESSION_ARROW.get(), 12));
                }
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "message.evolvingmc.rescue_reward").withStyle(net.minecraft.ChatFormatting.GOLD));
                break;
            }
        }
        behavior.save(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBehavior.get(player).save(player);
            PlayerBehavior.remove(player.getUUID());
            LAST_PILLAR_POS.remove(player.getUUID());
        }
    }

    private static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
}
