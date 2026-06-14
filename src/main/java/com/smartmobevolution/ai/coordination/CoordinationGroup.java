package com.smartmobevolution.ai.coordination;

import net.minecraft.entity.mob.MobEntity;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A set of mobs (capped) sharing a single target player and assigned complementary roles.
 *
 * <p>Members are held through {@link WeakReference}s so a group never keeps a despawned or
 * removed mob alive (preventing the classic AI-coordination memory leak). All access happens on
 * the server thread, so no synchronisation is required.
 */
public final class CoordinationGroup {

    private final UUID targetPlayerId;
    private final List<WeakReference<MobEntity>> members = new ArrayList<>();
    private final Map<MobEntity, CoordinationRole> roles = new IdentityHashMap<>();
    private long lastActiveTick;

    public CoordinationGroup(UUID targetPlayerId, long nowTick) {
        this.targetPlayerId = targetPlayerId;
        this.lastActiveTick = nowTick;
    }

    public UUID targetPlayerId() {
        return targetPlayerId;
    }

    public long lastActiveTick() {
        return lastActiveTick;
    }

    public void touch(long nowTick) {
        this.lastActiveTick = nowTick;
    }

    public int size() {
        return members.size();
    }

    public boolean contains(MobEntity mob) {
        return roles.containsKey(mob);
    }

    public void add(MobEntity mob) {
        if (!contains(mob)) {
            members.add(new WeakReference<>(mob));
            roles.put(mob, CoordinationRole.RESERVE);
        }
    }

    public CoordinationRole roleOf(MobEntity mob) {
        return roles.getOrDefault(mob, CoordinationRole.RESERVE);
    }

    /** Returns the currently live members, dropping any that have been garbage collected. */
    public List<MobEntity> liveMembers() {
        List<MobEntity> live = new ArrayList<>(members.size());
        members.removeIf(ref -> {
            MobEntity mob = ref.get();
            if (mob == null || !mob.isAlive()) {
                if (mob != null) {
                    roles.remove(mob);
                }
                return true;
            }
            live.add(mob);
            return false;
        });
        return live;
    }

    void assignRole(MobEntity mob, CoordinationRole role) {
        roles.put(mob, role);
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }
}
