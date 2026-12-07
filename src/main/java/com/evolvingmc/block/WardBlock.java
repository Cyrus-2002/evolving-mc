package com.evolvingmc.block;

import com.evolvingmc.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 镇域锚的实际保护判定由 EnvironmentManager 统一执行。 */
public class WardBlock extends Block {
    public WardBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.evolvingmc.ward_active",
                    ModConfig.WARD_RADIUS.get()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
