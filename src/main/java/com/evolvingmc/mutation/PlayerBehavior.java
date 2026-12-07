package com.evolvingmc.mutation;

import com.evolvingmc.config.ModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumMap;
import java.util.Map;

/** 服务端玩家行为权重。长期不用的打法会衰减，避免永久封死某种玩法。 */
public final class PlayerBehavior {
    private static final String ROOT = "EvolvingBehavior";
    private static final Map<java.util.UUID, PlayerBehavior> CACHE = new java.util.HashMap<>();

    private final EnumMap<BehaviorType, Float> values = new EnumMap<>(BehaviorType.class);
    private final EnumMap<BehaviorType, Integer> lastUsed = new EnumMap<>(BehaviorType.class);
    private int deathsToSameMutation;
    private String lastKillerType = "NONE";
    private int failedRaids;
    private int rescueRewards;
    private String claimedRescueTypes = "";
    private boolean raidCorePityClaimed;

    private PlayerBehavior() {
        for (BehaviorType type : BehaviorType.values()) {
            values.put(type, 0.0F);
            lastUsed.put(type, 0);
        }
    }

    public static PlayerBehavior get(ServerPlayer player) {
        return CACHE.computeIfAbsent(player.getUUID(), uuid -> load(player));
    }

    private static PlayerBehavior load(ServerPlayer player) {
        PlayerBehavior behavior = new PlayerBehavior();
        CompoundTag root = player.getPersistentData().getCompound(ROOT);
        for (BehaviorType type : BehaviorType.values()) {
            behavior.values.put(type, root.getFloat(type.key()));
            behavior.lastUsed.put(type, root.getInt(type.key() + "Time"));
        }
        behavior.deathsToSameMutation = root.getInt("Deaths");
        behavior.lastKillerType = root.getString("LastKiller");
        behavior.failedRaids = root.getInt("FailedRaids");
        behavior.rescueRewards = root.getInt("RescueRewards");
        behavior.claimedRescueTypes = root.getString("ClaimedRescueTypes");
        behavior.raidCorePityClaimed = root.getBoolean("RaidCorePityClaimed");
        return behavior;
    }

    public void record(ServerPlayer player, BehaviorType type, float amount) {
        decay(player, type);
        values.put(type, Math.min(100.0F, values.get(type) + amount));
        lastUsed.put(type, (int) player.serverLevel().getGameTime());
        save(player);
    }

    public float value(ServerPlayer player, BehaviorType type) {
        decay(player, type);
        return values.get(type);
    }

    private void decay(ServerPlayer player, BehaviorType type) {
        long gameTime = player.serverLevel().getGameTime();
        int idle = (int) Math.max(0L, gameTime - lastUsed.get(type));
        int grace = ModConfig.ADAPTATION_DECAY_SECONDS.get() * 20;
        if (idle > grace) {
            float decay = (idle - grace) / 20.0F * 0.12F;
            values.put(type, Math.max(0.0F, values.get(type) - decay));
            lastUsed.put(type, (int) gameTime);
        }
    }

    public void save(ServerPlayer player) {
        CompoundTag root = new CompoundTag();
        for (BehaviorType type : BehaviorType.values()) {
            root.putFloat(type.key(), values.get(type));
            root.putInt(type.key() + "Time", lastUsed.get(type));
        }
        root.putInt("Deaths", deathsToSameMutation);
        root.putString("LastKiller", lastKillerType);
        root.putInt("FailedRaids", failedRaids);
        root.putInt("RescueRewards", rescueRewards);
        root.putString("ClaimedRescueTypes", claimedRescueTypes);
        root.putBoolean("RaidCorePityClaimed", raidCorePityClaimed);
        player.getPersistentData().put(ROOT, root);
    }

    public void copyOnDeath(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        save(oldPlayer);
        newPlayer.getPersistentData().put(ROOT, oldPlayer.getPersistentData().getCompound(ROOT).copy());
        CACHE.remove(newPlayer.getUUID());
    }

    public int deathsToSameMutation() {
        return deathsToSameMutation;
    }

    public void setDeathsToSameMutation(int count) {
        deathsToSameMutation = Math.max(0, count);
    }

    public void recordDeath(MutationType type) {
        String name = type.name();
        deathsToSameMutation = name.equals(lastKillerType) ? deathsToSameMutation + 1 : 1;
        lastKillerType = name;
    }

    public void recordKill(MutationType type) {
        if (nameMatches(type)) {
            deathsToSameMutation = 0;
            lastKillerType = "NONE";
        }
    }

    private boolean nameMatches(MutationType type) {
        return lastKillerType.equals(type.name());
    }

    public int failedRaids() {
        return failedRaids;
    }

    public void addFailedRaid() {
        failedRaids++;
    }

    public void clearFailedRaids() {
        failedRaids = 0;
    }

    public int rescueRewards() {
        return rescueRewards;
    }

    public boolean canClaimRescue(MutationType type) {
        return deathsToSameMutation >= 2 && !claimedRescueTypes.contains(type.name());
    }

    public void grantRescueReward(MutationType type) {
        rescueRewards++;
        claimedRescueTypes += type.name() + ",";
        deathsToSameMutation = 0;
        lastKillerType = "NONE";
    }

    public boolean canClaimRaidCorePity() {
        return failedRaids >= 2 && !raidCorePityClaimed;
    }

    public void claimRaidCorePity() {
        raidCorePityClaimed = true;
        failedRaids = 0;
    }

    public static void remove(java.util.UUID uuid) {
        CACHE.remove(uuid);
    }

    public static void clear(ServerPlayer player) {
        CACHE.remove(player.getUUID());
        player.getPersistentData().remove(ROOT);
    }
}
