package com.evolvingmc.item;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 使用原版箭实体，并打上服务端持久化的抑制标记，避免注册新实体和渲染器。 */
public class SuppressionArrowItem extends ArrowItem {
    public static final String ARROW_TAG = "EvolvingSuppression";

    public SuppressionArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter, ItemStack weapon) {
        Arrow arrow = new Arrow(level, shooter, stack.copyWithCount(1), weapon);
        arrow.getPersistentData().putBoolean(ARROW_TAG, true);
        return arrow;
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        Arrow arrow = new Arrow(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1), ItemStack.EMPTY);
        arrow.getPersistentData().putBoolean(ARROW_TAG, true);
        return arrow;
    }
}
