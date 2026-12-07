package com.evolvingmc.stage;

import com.evolvingmc.config.ModConfig;

/** 五个阶段；序号同时用于存档和属性强度计算。 */
public enum EvolutionStage {
    PRISTINE(0),
    UNEASE(1),
    HUNTING(2),
    COUNTER(3),
    BALANCE(4);

    private final int id;

    EvolutionStage(int id) {
        this.id = id;
    }

    public int id() {
        return id;
    }

    public static EvolutionStage byId(int id) {
        EvolutionStage[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, id))];
    }

    public int fallbackDay() {
        return switch (this) {
            case PRISTINE -> 0;
            case UNEASE -> ModConfig.STAGE_1_DAY.get();
            case HUNTING -> ModConfig.STAGE_2_DAY.get();
            case COUNTER -> ModConfig.STAGE_3_DAY.get();
            case BALANCE -> ModConfig.STAGE_4_DAY.get();
        };
    }

    public double mutationChance() {
        return switch (this) {
            case PRISTINE -> 0.0;
            case UNEASE -> ModConfig.STAGE_1_CHANCE.get();
            case HUNTING -> ModConfig.STAGE_2_CHANCE.get();
            case COUNTER -> ModConfig.STAGE_3_CHANCE.get();
            case BALANCE -> ModConfig.STAGE_4_CHANCE.get();
        };
    }
}
