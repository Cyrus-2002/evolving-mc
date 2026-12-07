package com.evolvingmc.stage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** 主世界全局演化状态。所有维度共享同一个阶段，猎潮状态由 RaidManager 单独保存。 */
public final class WorldEvolutionData extends SavedData {
    private static final String DATA_NAME = "evolvingmc_world";

    private int stage;
    private int pendingStage = -1;
    private boolean leaderDefeated;
    private boolean firstBladeCrafted;
    private long lastDay = -1;

    public static WorldEvolutionData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(new Factory<>(
                WorldEvolutionData::new, WorldEvolutionData::load), DATA_NAME);
    }

    public static WorldEvolutionData load(CompoundTag tag, HolderLookup.Provider registries) {
        WorldEvolutionData data = new WorldEvolutionData();
        data.stage = tag.getInt("Stage");
        data.pendingStage = tag.getInt("PendingStage");
        data.leaderDefeated = tag.getBoolean("LeaderDefeated");
        data.firstBladeCrafted = tag.getBoolean("FirstBladeCrafted");
        data.lastDay = tag.getLong("LastDay");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Stage", stage);
        tag.putInt("PendingStage", pendingStage);
        tag.putBoolean("LeaderDefeated", leaderDefeated);
        tag.putBoolean("FirstBladeCrafted", firstBladeCrafted);
        tag.putLong("LastDay", lastDay);
        return tag;
    }

    public EvolutionStage stage() {
        return EvolutionStage.byId(stage);
    }

    public void setStage(EvolutionStage stage) {
        this.stage = stage.id();
        this.pendingStage = -1;
        setDirty();
    }

    public int pendingStage() {
        return pendingStage;
    }

    public void queueStage(EvolutionStage next) {
        if (next.id() > stage && pendingStage < next.id()) {
            pendingStage = next.id();
            setDirty();
        }
    }

    public void clearPending() {
        pendingStage = -1;
        setDirty();
    }

    public boolean leaderDefeated() {
        return leaderDefeated;
    }

    public void setLeaderDefeated() {
        leaderDefeated = true;
        setDirty();
    }

    public boolean firstBladeCrafted() {
        return firstBladeCrafted;
    }

    public void setFirstBladeCrafted() {
        firstBladeCrafted = true;
        setDirty();
    }

    public long lastDay() {
        return lastDay;
    }

    public void setLastDay(long day) {
        lastDay = day;
        setDirty();
    }
}
