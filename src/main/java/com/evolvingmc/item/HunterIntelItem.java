package com.evolvingmc.item;

import com.evolvingmc.structure.StructureManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 消耗品：指向已生成且尚未领取奖励的最近遗迹。 */
public class HunterIntelItem extends Item {
    public HunterIntelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            BlockPos pos = StructureManager.nearestUnclaimed(serverPlayer);
            if (pos == null) {
                player.displayClientMessage(Component.translatable("message.evolvingmc.intel_none")
                        .withStyle(ChatFormatting.GRAY), true);
            } else {
                String direction = directionTo(player.blockPosition(), pos);
                int distance = (int) Math.sqrt(pos.distSqr(player.blockPosition()));
                player.sendSystemMessage(Component.translatable("message.evolvingmc.intel_found",
                        direction, distance, pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.AQUA));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static String directionTo(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double angle = Math.atan2(dz, dx);
        String[] directions = {"东", "东南", "南", "西南", "西", "西北", "北", "东北"};
        int index = (int) Math.round(angle / (Math.PI / 4.0D)) & 7;
        return directions[index];
    }
}
