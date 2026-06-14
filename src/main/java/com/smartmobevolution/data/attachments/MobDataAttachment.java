package com.smartmobevolution.data.attachments;

import com.smartmobevolution.ai.MobState;
import net.minecraft.entity.mob.MobEntity;

/**
 * Typed accessor for the per-mob {@link MobState} attachment. Keeping the get/set helpers here
 * isolates the rest of the codebase from the attachment API and guarantees the IDLE default.
 */
public final class MobDataAttachment {

    private MobDataAttachment() {
    }

    public static MobState getState(MobEntity mob) {
        return mob.getAttachedOrCreate(SMEAttachments.MOB_STATE);
    }

    public static void setState(MobEntity mob, MobState state) {
        MobState current = mob.getAttached(SMEAttachments.MOB_STATE);
        if (current != state) {
            mob.setAttached(SMEAttachments.MOB_STATE, state);
        }
    }
}
