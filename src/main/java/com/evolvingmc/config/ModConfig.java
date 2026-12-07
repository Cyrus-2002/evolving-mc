package com.evolvingmc.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 所有数值均为首测起点，可在 config/evolvingmc-common.toml 中调整。 */
public final class ModConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue PROTECT_PLAYER_CHUNKS;
    public static final ModConfigSpec.BooleanValue ALLOW_MOB_GRIEFING;
    public static final ModConfigSpec.IntValue STAGE_1_DAY;
    public static final ModConfigSpec.IntValue STAGE_2_DAY;
    public static final ModConfigSpec.IntValue STAGE_3_DAY;
    public static final ModConfigSpec.IntValue STAGE_4_DAY;
    public static final ModConfigSpec.DoubleValue STAGE_1_CHANCE;
    public static final ModConfigSpec.DoubleValue STAGE_2_CHANCE;
    public static final ModConfigSpec.DoubleValue STAGE_3_CHANCE;
    public static final ModConfigSpec.DoubleValue STAGE_4_CHANCE;
    public static final ModConfigSpec.IntValue ADAPTATION_DECAY_SECONDS;
    public static final ModConfigSpec.IntValue RAID_DELAY_DAYS;
    public static final ModConfigSpec.IntValue RAID_INTERVAL_DAYS;
    public static final ModConfigSpec.IntValue WARD_RADIUS;
    public static final ModConfigSpec.IntValue MAX_COCOONS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("EvolvingMC 通用设置").push("general");
        ENABLED = builder.comment("是否启用世界演化").define("enabled", true);
        PROTECT_PLAYER_CHUNKS = builder.comment("玩家放置或破坏过方块的区块不发生裂殖化").define("protectPlayerChunks", true);
        ALLOW_MOB_GRIEFING = builder.comment("是否允许变异怪破坏玩家建筑；默认关闭").define("allowMobGriefing", false);
        WARD_RADIUS = builder.comment("镇域锚的保护半径（格）").defineInRange("wardRadius", 48, 16, 128);
        builder.pop();

        builder.comment("阶段保底天数；获得对应里程碑物品或击败统领可提前推进").push("stages");
        STAGE_1_DAY = builder.defineInRange("stage1Day", 4, 1, 100);
        STAGE_2_DAY = builder.defineInRange("stage2Day", 8, 2, 100);
        STAGE_3_DAY = builder.defineInRange("stage3Day", 14, 3, 100);
        STAGE_4_DAY = builder.defineInRange("stage4Day", 20, 4, 100);
        builder.pop();

        builder.comment("各阶段新生成怪物的基础变异概率").push("mutations");
        STAGE_1_CHANCE = builder.defineInRange("stage1Chance", 0.16, 0.0, 1.0);
        STAGE_2_CHANCE = builder.defineInRange("stage2Chance", 0.38, 0.0, 1.0);
        STAGE_3_CHANCE = builder.defineInRange("stage3Chance", 0.30, 0.0, 1.0);
        STAGE_4_CHANCE = builder.defineInRange("stage4Chance", 0.22, 0.0, 1.0);
        ADAPTATION_DECAY_SECONDS = builder.comment("多久未使用某类打法后，适应值开始衰减").defineInRange("adaptationDecaySeconds", 75, 10, 3600);
        builder.pop();

        builder.comment("猎潮与环境异变").push("events");
        RAID_DELAY_DAYS = builder.comment("进入猎化期后，经过多少个 Minecraft 日发动第一次猎潮").defineInRange("raidDelayDays", 1, 0, 20);
        RAID_INTERVAL_DAYS = builder.comment("猎潮结束后的自然间隔日数").defineInRange("raidIntervalDays", 2, 1, 20);
        MAX_COCOONS = builder.comment("每个维度同时存在的最大裂殖孢囊数").defineInRange("maxCocoons", 10, 1, 50);
        builder.pop();

        SPEC = builder.build();
    }

    private ModConfig() {
    }
}
