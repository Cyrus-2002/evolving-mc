package com.evolvingmc.mutation;

import com.evolvingmc.config.ModConfig;
import com.evolvingmc.stage.EvolutionStage;
import com.evolvingmc.stage.WorldEvolutionData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class MutationManager {
    public static final String TAG = "EvolvingMutation";
    public static final String OWNER = "EvolvingOwner";
    public static final String REINFORCEMENTS = "EvolvingReinforcements";
    private static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath("evolvingmc", "mutation_health");
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("evolvingmc", "mutation_speed");
    private static final ResourceLocation DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("evolvingmc", "mutation_damage");

    private MutationManager() {
    }

    public static MutationType get(Mob mob) {
        return MutationType.byName(mob.getPersistentData().getString(TAG));
    }

    public static boolean isMutated(Mob mob) {
        return mob != null && get(mob) != MutationType.NONE;
    }

    public static void initialize(Mob mob, ServerLevel level, MobSpawnType spawnType) {
        if (!ModConfig.ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        if (spawnType == MobSpawnType.SPAWNER || spawnType == MobSpawnType.SPAWN_EGG
                || spawnType == MobSpawnType.DISPENSER || spawnType == MobSpawnType.BUCKET) {
            return;
        }
        if (!(mob instanceof Zombie || mob instanceof Skeleton)) {
            return;
        }
        if (mob.getPersistentData().contains(TAG)) {
            return;
        }

        EvolutionStage stage = WorldEvolutionData.get(level).stage();
        if (stage == EvolutionStage.PRISTINE) {
            return;
        }
        Player nearest = level.getNearestPlayer(mob, 24.0D);
        ServerPlayer serverPlayer = nearest instanceof ServerPlayer player ? player : null;
        MutationType preferred = serverPlayer != null ? preferred(serverPlayer) : MutationType.NONE;
        double chance = stage.mutationChance();
        if (preferred != MutationType.NONE) {
            chance += Math.min(0.20D, PlayerBehavior.get(serverPlayer).value(serverPlayer, behaviorFor(preferred)) / 450.0D);
        }
        if (mob.getRandom().nextDouble() > chance) {
            mob.getPersistentData().putString(TAG, MutationType.NONE.name());
            return;
        }
        MutationType type = preferred != MutationType.NONE && mob.getRandom().nextDouble() < 0.70D
                ? preferred : randomType(mob);
        apply(mob, type, stage);
        if (nearest instanceof ServerPlayer player) {
            mob.getPersistentData().putUUID(OWNER, player.getUUID());
            if (type != MutationType.NONE) {
                player.displayClientMessage(Component.translatable("message.evolvingmc.adaptation_" + type.name().toLowerCase())
                        .withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        }
    }

    private static BehaviorType behaviorFor(MutationType type) {
        return switch (type) {
            case SHIELD -> BehaviorType.MELEE;
            case STALKER -> BehaviorType.RANGED;
            case CLIMBER -> BehaviorType.PILLAR;
            default -> BehaviorType.MELEE;
        };
    }

    private static MutationType preferred(ServerPlayer player) {
        PlayerBehavior behavior = PlayerBehavior.get(player);
        float melee = behavior.value(player, BehaviorType.MELEE);
        float ranged = behavior.value(player, BehaviorType.RANGED);
        float pillar = behavior.value(player, BehaviorType.PILLAR);
        float shield = behavior.value(player, BehaviorType.SHIELD);
        if (pillar >= 24.0F && pillar > Math.max(melee, ranged) * 0.65F) {
            return MutationType.CLIMBER;
        }
        if (ranged >= 24.0F && ranged > melee) {
            return MutationType.STALKER;
        }
        if (melee + shield >= 24.0F) {
            return MutationType.SHIELD;
        }
        return MutationType.NONE;
    }

    private static MutationType randomType(Mob mob) {
        MutationType[] types = {MutationType.SHIELD, MutationType.STALKER, MutationType.CLIMBER};
        return types[mob.getRandom().nextInt(types.length)];
    }

    public static void apply(Mob mob, MutationType type, EvolutionStage stage) {
        apply(mob, type, stage, false);
    }

    public static void apply(Mob mob, MutationType type, EvolutionStage stage, boolean force) {
        CompoundTag data = mob.getPersistentData();
        String existing = data.getString(TAG);
        if (!force && data.contains(TAG) && !existing.isEmpty()
                && !existing.equals(MutationType.NONE.name()) && !existing.equals(type.name())) {
            return;
        }
        data.putString(TAG, type.name());
        if (stage.id() >= EvolutionStage.COUNTER.id() && type != MutationType.LEADER
                && mob.getRandom().nextFloat() < 0.28F) {
            MutationType second = randomType(mob);
            if (second != type) {
                data.putString("SecondaryMutation", second.name());
            }
        }
        int tier = stage.id();
        double health = type == MutationType.LEADER ? 2.4D : 0.20D + tier * 0.035D;
        double damage = type == MutationType.LEADER ? 0.65D : 0.08D + tier * 0.025D;
        addModifier(mob, Attributes.MAX_HEALTH, HEALTH_ID, health, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addModifier(mob, Attributes.ATTACK_DAMAGE, DAMAGE_ID, damage, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (type == MutationType.STALKER || type == MutationType.LEADER) {
            addModifier(mob, Attributes.MOVEMENT_SPEED, SPEED_ID,
                    type == MutationType.LEADER ? 0.22D : 0.16D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (type == MutationType.LEADER) {
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0));
            mob.setCustomName(Component.translatable("mutation.evolvingmc.leader"));
            mob.setCustomNameVisible(true);
        } else {
            mob.setCustomName(Component.translatable("mutation.evolvingmc." + type.name().toLowerCase()));
            mob.setCustomNameVisible(false);
        }
        mob.setHealth(mob.getMaxHealth());
    }

    private static void addModifier(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                    ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    public static void tick(Mob mob, ServerLevel level) {
        MutationType type = get(mob);
        if (type == MutationType.NONE || !mob.isAlive()) {
            return;
        }
        MutationType secondary = MutationType.byName(mob.getPersistentData().getString("SecondaryMutation"));
        boolean suppressed = mob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if ((type == MutationType.CLIMBER || secondary == MutationType.CLIMBER)
                && mob.horizontalCollision && mob.tickCount % 4 == 0 && !suppressed) {
            Vec3 movement = mob.getDeltaMovement();
            mob.setDeltaMovement(movement.x, 0.34D, movement.z);
            mob.fallDistance = 0.0F;
        }
        if ((type == MutationType.STALKER || secondary == MutationType.STALKER)
                && mob.getTarget() != null && mob.tickCount % 60 == 0 && !suppressed) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, true, false));
        }
        if (type == MutationType.SHIELD && mob.tickCount % 100 == 0 && mob.getTarget() instanceof Player
                && !com.evolvingmc.event.CombatEvents.isGuardBroken(mob)) {
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, true, true));
        }
        if (type == MutationType.LEADER && mob.getTarget() != null && level.getGameTime() % 100L == 0L) {
            float healthRatio = mob.getHealth() / mob.getMaxHealth();
            int summons = mob.getPersistentData().getInt("LeaderSummons");
            if (summons < 2 && ((summons == 0 && healthRatio <= 0.75F) || (summons == 1 && healthRatio <= 0.40F))) {
                for (int i = 0; i < 2; i++) {
                    Zombie reinforcement = EntityType.ZOMBIE.create(level);
                    if (reinforcement == null) {
                        continue;
                    }
                    reinforcement.moveTo(mob.getX() + (i == 0 ? 2 : -2), mob.getY(), mob.getZ(), mob.getYRot(), 0.0F);
                    reinforcement.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                            MobSpawnType.REINFORCEMENT, null);
                    apply(reinforcement, MutationType.STALKER, WorldEvolutionData.get(level).stage());
                    reinforcement.setTarget(mob.getTarget());
                    level.addFreshEntity(reinforcement);
                }
                mob.getPersistentData().putInt("LeaderSummons", summons + 1);
            }
        }
        if (mob.tickCount % 40 == 0 && level.getNearestPlayer(mob, 32.0D) == null) {
            return;
        }
        if (mob.tickCount % 20 == 0 && type != MutationType.LEADER) {
            level.sendParticles(type == MutationType.CLIMBER ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.WITCH,
                    mob.getX(), mob.getY(0.8D), mob.getZ(), 2, 0.25D, 0.4D, 0.25D, 0.0D);
        }
    }

    public static UUID owner(Mob mob) {
        return mob.getPersistentData().hasUUID(OWNER) ? mob.getPersistentData().getUUID(OWNER) : null;
    }
}
