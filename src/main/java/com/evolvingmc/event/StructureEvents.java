package com.evolvingmc.event;

import com.evolvingmc.structure.StructureManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

public final class StructureEvents {
    private StructureEvents() {
    }

    @SubscribeEvent
    public static void onChestOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getContainer() instanceof net.minecraft.world.inventory.ChestMenu menu
                && menu.getContainer() instanceof ChestBlockEntity chest) {
            StructureManager.markChestOpened(player, chest.getBlockPos());
        }
    }
}
