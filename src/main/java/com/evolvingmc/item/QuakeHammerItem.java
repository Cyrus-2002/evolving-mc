package com.evolvingmc.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** 慢速重武器：命中时范围击退；对正在蓄力的统领可造成打断。 */
public class QuakeHammerItem extends SwordItem {
    public QuakeHammerItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    public static ItemAttributeModifiers createAttributes() {
        return SwordItem.createAttributes(net.minecraft.world.item.Tiers.NETHERITE, 7, -3.0F);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level level = attacker.level();
        if (!level.isClientSide && attacker instanceof Player player) {
            AABB area = target.getBoundingBox().inflate(3.2D);
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area,
                    entity -> entity != attacker && entity != target && entity.isAlive());
            for (LivingEntity entity : entities) {
                double dx = entity.getX() - attacker.getX();
                double dz = entity.getZ() - attacker.getZ();
                double length = Math.max(0.001D, Math.sqrt(dx * dx + dz * dz));
                entity.knockback(0.65D, -dx / length, -dz / length);
            }
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.POOF, target.getX(), target.getY(0.5D), target.getZ(),
                        18, 1.2D, 0.3D, 1.2D, 0.04D);
            }
            level.playSound(null, target.blockPosition(), SoundEvents.MACE_SMASH_GROUND,
                    SoundSource.PLAYERS, 0.8F, 0.75F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
