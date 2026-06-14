package com.smartmobevolution.data.attachments;

import com.smartmobevolution.SmartMobEvolution;
import com.smartmobevolution.ai.MobState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.util.Identifier;

/**
 * Registers the mod's Fabric data attachments. Attachments are the canonical 1.21.1 way to hang
 * per-entity state off a Minecraft object without mixin-added fields (architecture rule 5.3.2).
 *
 * <p>The mob-state attachment is intentionally <em>transient</em> (not persisted): it is a live
 * summary of behaviour that is meaningless once an entity is unloaded.
 */
public final class SMEAttachments {

    /** Per-mob state-machine state, defaulting to {@link MobState#IDLE}. Not persisted. */
    public static final AttachmentType<MobState> MOB_STATE = AttachmentRegistry.createDefaulted(
            Identifier.of(SmartMobEvolution.MOD_ID, "mob_state"),
            () -> MobState.IDLE);

    private SMEAttachments() {
    }

    /** Forces class-load so the static attachment types register. Called once at mod init. */
    public static void register() {
        // Referencing the field is enough to trigger registration; this method documents intent.
    }
}
