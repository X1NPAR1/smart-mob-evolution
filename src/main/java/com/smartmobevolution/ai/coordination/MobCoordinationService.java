package com.smartmobevolution.ai.coordination;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Forms and maintains {@link CoordinationGroup}s of mobs that share a target player and are in
 * proximity, and assigns each member a complementary {@link CoordinationRole}.
 *
 * <p>Threading: this service deals with live Minecraft entities and therefore runs entirely on
 * the server thread. {@link #tick} is called on a staggered cadence (every few ticks), never
 * every tick, to keep its cost well inside the performance budget.
 */
public final class MobCoordinationService {

    /** Mobs within this distance (squared) of a group member may join that group. */
    private static final double JOIN_RADIUS_SQ = 256.0; // 16 blocks
    /** A group with no activity for this many ticks is disbanded (5 seconds). */
    private static final long EXPIRY_TICKS = 100L;

    private final int maxGroupSize;
    private final int maxGroups;
    private final List<CoordinationGroup> groups = new ArrayList<>();

    public MobCoordinationService(int maxGroupSize, int maxGroups) {
        this.maxGroupSize = maxGroupSize;
        this.maxGroups = maxGroups;
    }

    /**
     * Ensures the mob belongs to an appropriate group for its current player target and returns
     * its assigned role. Returns {@link CoordinationRole#RESERVE} when no group is available
     * (e.g. the mob has no player target or the group cap is reached).
     */
    public CoordinationRole join(MobEntity mob, long nowTick) {
        LivingEntity target = mob.getTarget();
        if (!(target instanceof PlayerEntity)) {
            return CoordinationRole.RESERVE;
        }
        UUID targetId = target.getUuid();

        for (CoordinationGroup group : groups) {
            if (group.contains(mob)) {
                group.touch(nowTick);
                return group.roleOf(mob);
            }
        }

        CoordinationGroup chosen = findJoinableGroup(mob, targetId);
        if (chosen == null && groups.size() < maxGroups) {
            chosen = new CoordinationGroup(targetId, nowTick);
            groups.add(chosen);
        }
        if (chosen != null) {
            chosen.add(mob);
            chosen.touch(nowTick);
            return chosen.roleOf(mob);
        }
        return CoordinationRole.RESERVE;
    }

    public CoordinationRole roleOf(MobEntity mob) {
        for (CoordinationGroup group : groups) {
            if (group.contains(mob)) {
                return group.roleOf(mob);
            }
        }
        return CoordinationRole.RESERVE;
    }

    /** Prunes dead/expired groups and re-derives roles for the survivors. */
    public void tick(long nowTick) {
        groups.removeIf(group -> {
            List<MobEntity> live = group.liveMembers();
            if (live.isEmpty() || nowTick - group.lastActiveTick() > EXPIRY_TICKS) {
                return true;
            }
            LivingEntity target = live.get(0).getTarget();
            if (target == null || !target.getUuid().equals(group.targetPlayerId())) {
                return true;
            }
            RoleAssigner.assign(group, target);
            return false;
        });
    }

    public int activeGroupCount() {
        return groups.size();
    }

    public int maxGroupSize() {
        return maxGroupSize;
    }

    private CoordinationGroup findJoinableGroup(MobEntity mob, UUID targetId) {
        for (CoordinationGroup group : groups) {
            if (!group.targetPlayerId().equals(targetId) || group.size() >= maxGroupSize) {
                continue;
            }
            for (MobEntity member : group.liveMembers()) {
                if (member.squaredDistanceTo(mob) <= JOIN_RADIUS_SQ) {
                    return group;
                }
            }
        }
        return null;
    }
}
