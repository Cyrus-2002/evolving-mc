package com.evolvingmc.mutation;

public enum BehaviorType {
    MELEE("Melee"),
    RANGED("Ranged"),
    PILLAR("Pillar"),
    SHIELD("Shield");

    private final String key;

    BehaviorType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
