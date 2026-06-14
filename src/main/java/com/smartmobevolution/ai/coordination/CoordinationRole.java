package com.smartmobevolution.ai.coordination;

/**
 * The role a mob plays within a coordination group. Roles divide a group's behaviour so the
 * group reads as a coordinated unit (one baits the shield, another strikes, a third flanks)
 * rather than a uniform swarm.
 */
public enum CoordinationRole {
    /** Holds the target's attention from the front at mid range, baiting blocks. */
    DISTRACTOR,
    /** Commits to the attack — closes and lets the vanilla attack goal land hits. */
    STRIKER,
    /** Takes a flank angle to split the target's attention. */
    FLANKER,
    /** Hangs back, ready to rotate in as roles change. */
    RESERVE
}
