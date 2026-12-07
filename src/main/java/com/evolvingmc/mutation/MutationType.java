package com.evolvingmc.mutation;

public enum MutationType {
    NONE,
    SHIELD,
    STALKER,
    CLIMBER,
    LEADER;

    public static MutationType byName(String name) {
        try {
            return valueOf(name);
        } catch (IllegalArgumentException ex) {
            return NONE;
        }
    }
}
