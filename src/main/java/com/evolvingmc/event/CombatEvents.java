package com.evolvingmc.event;

import com.evolvingmc.item.HunterBladeItem;
import com.evolvingmc.item.ModItems;
import com.evolvingmc.item.QuakeHammerItem;
import com.evolvingmc.item.SuppressionArrowItem;
import net.minecraft.world.entity.Entity;
import com.evolvingmc.mutation.BehaviorType;
import com.evolvingmc.mutation.MutationManager;
import com.evolvingmc.mutation.MutationType;
import com.evolvingmc.mutation.PlayerBehavior;
import com.evolvingmc.stage.StageDirector;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class CombatEvents {
    private CombatEvents() {
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getLevel() instanceof ServerLevel level) {
            MutationManager.initialize(mob, level, event.getSpawnType());
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(net.neoforged.neoforge.event.entity.EntityMobGriefingEvent event) {
        if (!com.evolvingmc.config.ModConfig.ALLOW_MOB_GRIEFING.get()
                && event.getEntity() instanceof Mob mob && MutationManager.isMutated(mob)) {
            event.setCanGrief(false);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && mob.level() instanceof ServerLevel level) {
            MutationManager.tick(mob, level);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity) {
            PlayerBehavior.get(player).record(player, BehaviorType.MELEE, 1.4F);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) {
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            if (victim.isBlocking()) {
                PlayerBehavior.get(victim).record(victim, BehaviorType.SHIELD, 1.0F);
            }
            int pieces = adaptivePieces(victim);
            if (pieces > 0 && MutationManager.isMutated(attacker instanceof Mob mob ? mob : null)) {
                float reduction = pieces >= 4 ? 0.20F : 0.06F * pieces;
                event.setAmount(event.getAmount() * (1.0F - reduction));
                if (pieces >= 4 && victim.getRandom().nextFloat() < 0.12F) {
                    victim.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0, true, false));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        DamageRules.modify(event.getEntity(), event.getSource().getEntity(), event.getNewDamage(), event);
    }

    @SubscribeEvent
    public static void onArrowHit(net.neoforged.neoforge.event.entity.ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer player
                && event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity) {
            PlayerBehavior.get(player).record(player, BehaviorType.RANGED, 2.0F);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MutationType killerType = event.getSource().getEntity() instanceof Mob killer
                    ? MutationManager.get(killer) : MutationType.NONE;
            PlayerBehavior behavior = PlayerBehavior.get(player);
            behavior.recordDeath(killerType);
            player.getPersistentData().putLong("EvolvingDeathTime", player.serverLevel().getGameTime());
            player.getPersistentData().putString("EvolvingDeathDimension", player.serverLevel().dimension().location().toString());
            player.getPersistentData().putInt("EvolvingDeathX", player.blockPosition().getX());
            player.getPersistentData().putInt("EvolvingDeathY", player.blockPosition().getY());
            player.getPersistentData().putInt("EvolvingDeathZ", player.blockPosition().getZ());
            behavior.save(player);
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        MutationType type = MutationManager.get(mob);
        if (type == MutationType.NONE) {
            return;
        }
        Player killer = event.getSource().getEntity() instanceof Player player ? player : null;
        if (killer instanceof ServerPlayer player) {
            PlayerBehavior behavior = PlayerBehavior.get(player);
            behavior.recordKill(type);
        }
        if (type != MutationType.LEADER && killer instanceof ServerPlayer) {
            if (event.getSource().getEntity() instanceof ServerPlayer) {
                mob.spawnAtLocation(new ItemStack(ModItems.MUTATION_TISSUE.get(),
                        mob.getRandom().nextInt(3) == 0 ? 2 : 1));
            }
        }
        if (type == MutationType.LEADER) {
            mob.spawnAtLocation(new ItemStack(ModItems.RAID_CORE.get(), 2));
            mob.spawnAtLocation(new ItemStack(ModItems.MUTATION_TISSUE.get(), 6));
            StageDirector.onLeaderDefeated(level.getServer());
            for (ServerPlayer player : level.players()) {
                player.sendSystemMessage(Component.translatable("message.evolvingmc.leader_defeated")
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    public static int adaptivePieces(LivingEntity entity) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).is(ModItems.ADAPTIVE_HELMET.get())
                    || entity.getItemBySlot(slot).is(ModItems.ADAPTIVE_CHESTPLATE.get())
                    || entity.getItemBySlot(slot).is(ModItems.ADAPTIVE_LEGGINGS.get())
                    || entity.getItemBySlot(slot).is(ModItems.ADAPTIVE_BOOTS.get())) {
                count++;
            }
        }
        return count;
    }

    public static boolean isGuardBroken(Mob mob) {
        return mob.level().getGameTime() < mob.getPersistentData().getLong("GuardBrokenUntil");
    }

    /** 单独取出伤害规则，方便用 GameTest 验证。 */
    public static final class DamageRules {
        private DamageRules() {
        }

        public static void modify(LivingEntity target, Entity sourceEntity, float original, LivingDamageEvent.Pre event) {
            float amount = original;
            if (sourceEntity instanceof ServerPlayer player) {
                ItemStack weapon = player.getMainHandItem();
                if (MutationManager.isMutated(target instanceof Mob mob ? mob : null)
                        && weapon.getItem() instanceof HunterBladeItem) {
                    amount *= 1.35F;
                }
            }
            if (target instanceof Mob mob) {
                MutationType type = MutationManager.get(mob);
                if (type == MutationType.SHIELD && sourceEntity instanceof Player player) {
                    Vec3 facing = mob.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize();
                    Vec3 toPlayer = player.position().subtract(mob.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                    boolean frontal = facing.dot(toPlayer) > 0.25D;
                    boolean heavy = player.getMainHandItem().getItem() instanceof QuakeHammerItem;
                    if (frontal && !heavy && !isGuardBroken(mob)) {
                        amount *= 0.55F;
                    } else if (heavy && frontal) {
                        mob.getPersistentData().putLong("GuardBrokenUntil", mob.level().getGameTime() + 80L);
                        player.displayClientMessage(Component.translatable("message.evolvingmc.guard_broken")
                                .withStyle(ChatFormatting.YELLOW), true);
                    }
                }
                if (type == MutationType.STALKER && event.getSource().getDirectEntity() instanceof AbstractArrow) {
                    amount *= 0.72F;
                }
            }
            if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow
                    && arrow.getPersistentData().getBoolean(SuppressionArrowItem.ARROW_TAG)
                    && target instanceof LivingEntity) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1, true, true));
                if (target instanceof Mob mob) {
                    mob.setTarget(null);
                }
            }
            event.setNewDamage(Math.max(0.0F, amount));
        }
    }
}
