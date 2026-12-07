package com.evolvingmc.block;

import com.evolvingmc.EvolvingMC;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EvolvingMC.MODID);

    public static final DeferredBlock<Block> CREEPING_FLESH = BLOCKS.registerSimpleBlock(
            "creeping_flesh", BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5F, 6.0F).sound(SoundType.SCULK));

    public static final DeferredBlock<CocoonBlock> COCOON = BLOCKS.register("cocoon",
            () -> new CocoonBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .strength(2.0F, 6.0F).sound(SoundType.SCULK).randomTicks().noOcclusion()));

    public static final DeferredBlock<WardBlock> WARD_ANCHOR = BLOCKS.register("ward_anchor",
            () -> new WardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(3.0F, 1200.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    private ModBlocks() {
    }
}
