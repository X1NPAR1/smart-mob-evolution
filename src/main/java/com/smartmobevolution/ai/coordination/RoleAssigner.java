package com.smartmobevolution.ai.coordination;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;

import java.util.Comparator;
import java.util.List;

/**
 * Assigns complementary roles within a coordination group based on each member's distance to
 * the target. The closest mob commits as {@link CoordinationRole#STRIKER}, the next holds
 * attention as {@link CoordinationRole#DISTRACTOR}, the third takes a {@link CoordinationRole#FLANKER}
 * angle, and any remainder waits in {@link CoordinationRole#RESERVE}.
 *
 * <p>Pure assignment logic with no side effects beyond writing roles onto the group; runs on
 * the server thread during group evaluation.
 */
public final class RoleAssigner {

    private RoleAssigner() {
    }

    public static void assign(CoordinationGroup group, LivingEntity target) {
        List<MobEntity> members = group.liveMembers();
        if (members.isEmpty() || target == null) {
            return;
        }
        members.sort(Comparator.comparingDouble(m -> m.squaredDistanceTo(target)));

        for (int i = 0; i < members.size(); i++) {
            CoordinationRole role = switch (i) {
                case 0 -> CoordinationRole.STRIKER;
                case 1 -> CoordinationRole.DISTRACTOR;
                case 2 -> CoordinationRole.FLANKER;
                default -> CoordinationRole.RESERVE;
            };
            group.assignRole(members.get(i), role);
        }
    }
}
