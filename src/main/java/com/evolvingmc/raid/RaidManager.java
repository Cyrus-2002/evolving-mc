package com.evolvingmc.raid;

import com.evolvingmc.config.ModConfig;
import com.evolvingmc.item.ModItems;
import com.evolvingmc.mutation.MutationManager;
import com.evolvingmc.mutation.MutationType;
import com.evolvingmc.stage.EvolutionStage;
import com.evolvingmc.stage.WorldEvolutionData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** 三波有限猎潮。怪物按死亡事件移除，区块卸载不会被误判为死亡。 */
public final class RaidManager {
    private static final String RAID_MOB = "EvolvingRaidMob";
    private static final List<UUID> ACTIVE_MOBS = new ArrayList<>();
    private static UUID leader;
    private static ServerLevel level;
    private static BlockPos center;
    private static int wave;
    private static int cooldown = -1;
    private static int tickCounter;
    private static boolean active;
    private static boolean manual;

    private RaidManager() {
    }

    /** @return 是否成功开启；失败时不消耗玩家的猎化核心。 */
    public static boolean start(ServerPlayer player) {
        if (active) {
            player.displayClientMessage(Component.translatable("message.evolvingmc.raid_active"), true);
            return false;
        }
        if (!com.evolvingmc.config.ModConfig.ENABLED.get()) {
            return false;
        }
        if (player.serverLevel().dimension() != Level.OVERWORLD) {
            player.displayClientMessage(Component.translatable("message.evolvingmc.raid_wrong_dimension"), true);
            return false;
        }
        level = player.serverLevel();
        center = player.blockPosition();
        wave = 0;
        active = true;
        manual = true;
        ACTIVE_MOBS.clear();
        leader = null;
        tickCounter = 0;
        player.sendSystemMessage(Component.translatable("message.evolvingmc.raid_warning").withStyle(ChatFormatting.DARK_RED));
        return true;
    }

    public static void stop(MinecraftServer server) {
        cleanupMobs();
        reset();
        cooldown = Math.max(1, ModConfig.RAID_INTERVAL_DAYS.get()) * 1200;
    }

    private static void reset() {
        ACTIVE_MOBS.clear();
        active = false;
        leader = null;
        level = null;
        center = null;
        wave = 0;
    }

    private static void cleanupMobs() {
        if (level == null) {
            return;
        }
        for (UUID uuid : ACTIVE_MOBS) {
            if (level.getEntity(uuid) instanceof Mob mob) {
                mob.discard();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        reset();
        cooldown = -1;
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.getPersistentData().getBoolean(RAID_MOB) && !active) {
            // 服务器重启或异常中止后加载的旧猎潮怪直接清除。
            mob.discard();
        }
    }

    @SubscribeEvent
    public static void onMobDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob mob && mob.getPersistentData().getBoolean(RAID_MOB)) {
            ACTIVE_MOBS.remove(mob.getUUID());
            if (mob.getUUID().equals(leader)) {
                leader = null;
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickCounter % 20 != 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (active) {
            tickRaid(server);
            return;
        }
        EvolutionStage stage = WorldEvolutionData.get(server.overworld()).stage();
        if (stage == EvolutionStage.PRISTINE || stage == EvolutionStage.UNEASE) {
            cooldown = -1;
            return;
        }
        if (cooldown < 0) {
            cooldown = Math.max(0, ModConfig.RAID_DELAY_DAYS.get()) * 1200;
        } else if (--cooldown <= 0) {
            List<ServerPlayer> candidates = server.getPlayerList().getPlayers().stream()
                    .filter(player -> player.serverLevel().dimension() == Level.OVERWORLD)
                    .toList();
            if (!candidates.isEmpty()) {
                start(candidates.get(server.overworld().getRandom().nextInt(candidates.size())));
                manual = false;
            }
            cooldown = Math.max(1, ModConfig.RAID_INTERVAL_DAYS.get()) * 1200;
        }
    }

    private static ServerPlayer findParticipant(MinecraftServer server) {
        if (level == null || center == null) {
            return null;
        }
        ServerPlayer nearest = null;
        double best = 64.0D * 64.0D;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.serverLevel() != level || !player.isAlive() || player.hasDisconnected()) {
                continue;
            }
            double distance = player.blockPosition().distSqr(center);
            if (distance <= best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private static void tickRaid(MinecraftServer server) {
        ServerPlayer participant = findParticipant(server);
        if (participant == null) {
            finish(false);
            return;
        }
        // 只清理已经加载且确认死亡的实体；未加载 UUID 保留，防止误判清场。
        Iterator<UUID> iterator = ACTIVE_MOBS.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            var entity = level.getEntity(uuid);
            if (entity instanceof Mob mob && !mob.isAlive()) {
                iterator.remove();
            }
        }
        if (ACTIVE_MOBS.isEmpty()) {
            if (wave >= 3) {
                finish(true);
                return;
            }
            wave++;
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().distSqr(center) <= 64 * 64) {
                    player.sendSystemMessage(Component.translatable("message.evolvingmc.raid_wave", wave)
                            .withStyle(ChatFormatting.RED));
                }
            }
            if (!spawnWave(wave, participant)) {
                finish(false);
                return;
            }
        }
        if (leader != null && level.getEntity(leader) instanceof Mob mob) {
            Component info = Component.translatable("message.evolvingmc.boss_bar")
                    .append(" ").append(String.valueOf(Math.max(0, (int) mob.getHealth())));
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().distSqr(center) <= 64 * 64) {
                    player.displayClientMessage(info, true);
                }
            }
        }
    }

    private static boolean spawnWave(int wave, ServerPlayer target) {
        int count = 3 + wave * 2;
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            Zombie mob = EntityType.ZOMBIE.create(level);
            if (mob == null) {
                continue;
            }
            double angle = (Math.PI * 2 * i / count) + level.random.nextDouble();
            int distance = 12 + level.random.nextInt(5);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    target.blockPosition().offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance)));
            mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            MutationType type = wave == 1 ? MutationType.SHIELD : wave == 2 ? MutationType.STALKER : MutationType.CLIMBER;
            MutationManager.apply(mob, type, WorldEvolutionData.get(level).stage(), true);
            mob.setPersistenceRequired();
            mob.setTarget(target);
            mob.getPersistentData().putBoolean(RAID_MOB, true);
            if (level.addFreshEntity(mob)) {
                ACTIVE_MOBS.add(mob.getUUID());
                spawned++;
            }
        }
        if (wave == 3) {
            Zombie boss = EntityType.ZOMBIE.create(level);
            if (boss == null) {
                return false;
            }
            BlockPos pos = target.blockPosition().offset(0, 0, 14);
            boss.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 0.0F, 0.0F);
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            boss.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, MobEffectInstance.INFINITE_DURATION, 0));
            MutationManager.apply(boss, MutationType.LEADER, WorldEvolutionData.get(level).stage(), true);
            boss.setPersistenceRequired();
            boss.setTarget(target);
            boss.getPersistentData().putBoolean(RAID_MOB, true);
            if (level.addFreshEntity(boss)) {
                ACTIVE_MOBS.add(boss.getUUID());
                leader = boss.getUUID();
                spawned++;
            }
        }
        return spawned > 0;
    }

    private static void finish(boolean success) {
        if (level != null && center != null) {
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().distSqr(center) > 64 * 64) {
                    continue;
                }
                player.sendSystemMessage(Component.translatable(success
                        ? "message.evolvingmc.raid_success" : "message.evolvingmc.raid_failed")
                        .withStyle(success ? ChatFormatting.GOLD : ChatFormatting.GRAY));
                if (success) {
                    player.spawnAtLocation(new ItemStack(ModItems.MUTATION_TISSUE.get(), 3));
                    player.spawnAtLocation(new ItemStack(ModItems.RAID_CORE.get(), 1));
                    com.evolvingmc.mutation.PlayerBehavior.get(player).clearFailedRaids();
                } else {
                    var behavior = com.evolvingmc.mutation.PlayerBehavior.get(player);
                    behavior.addFailedRaid();
                    if (behavior.canClaimRaidCorePity()) {
                        behavior.claimRaidCorePity();
                        player.spawnAtLocation(new ItemStack(ModItems.RAID_CORE.get(), 1));
                        player.sendSystemMessage(Component.translatable("message.evolvingmc.raid_pity")
                                .withStyle(ChatFormatting.GOLD));
                    }
                    behavior.save(player);
                }
            }
        }
        if (!success) {
            cleanupMobs();
        }
        reset();
        cooldown = Math.max(1, ModConfig.RAID_INTERVAL_DAYS.get()) * 1200;
    }
}
