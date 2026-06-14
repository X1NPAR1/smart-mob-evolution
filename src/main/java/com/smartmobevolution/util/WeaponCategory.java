package com.smartmobevolution.util;

/**
 * Classification of player weapon usage, used to build a combat fingerprint.
 *
 * <p>The ordinal of each constant is used as an index into compact {@code float[]}
 * damage-share arrays (see {@link com.smartmobevolution.data.model.CombatProfile}),
 * so the declaration order is part of the persistence contract and must not change
 * without a schema migration.
 */
public enum WeaponCategory {
    SWORD,
    AXE,
    BOW,
    CROSSBOW,
    TRIDENT,
    FIST,
    OTHER;

    public static final int COUNT = values().length;

    /** Cached array to avoid the defensive copy {@link #values()} performs on every call. */
    private static final WeaponCategory[] VALUES = values();

    public static WeaponCategory byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return OTHER;
        }
        return VALUES[ordinal];
    }

    public boolean isRanged() {
        return this == BOW || this == CROSSBOW;
    }
}
