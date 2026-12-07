package com.evolvingmc;

import com.evolvingmc.block.ModBlocks;
import com.evolvingmc.command.ModCommands;
import com.evolvingmc.environment.EnvironmentManager;
import com.evolvingmc.event.CombatEvents;
import com.evolvingmc.event.PlayerEvents;
import com.evolvingmc.item.ModItems;
import com.evolvingmc.raid.RaidManager;
import com.evolvingmc.stage.StageDirector;
import com.evolvingmc.structure.StructureManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(EvolvingMC.MODID)
public final class EvolvingMC {
    public static final String MODID = "evolvingmc";

    public EvolvingMC(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.ARMOR_MATERIALS.register(modBus);
        ModItems.CREATIVE_TABS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, com.evolvingmc.config.ModConfig.SPEC);

        NeoForge.EVENT_BUS.register(StageDirector.class);
        NeoForge.EVENT_BUS.register(PlayerEvents.class);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.register(EnvironmentManager.class);
        NeoForge.EVENT_BUS.register(RaidManager.class);
        NeoForge.EVENT_BUS.register(StructureManager.class);
        NeoForge.EVENT_BUS.register(com.evolvingmc.event.StructureEvents.class);
        NeoForge.EVENT_BUS.register(ModCommands.class);
    }
}
