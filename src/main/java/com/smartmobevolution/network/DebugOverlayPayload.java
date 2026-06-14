package com.smartmobevolution.network;

import com.smartmobevolution.SmartMobEvolution;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server → client debug overlay snapshot. Sent (only) to players who have toggled the overlay
 * on, at 1 Hz. Deliberately tiny: five primitive fields, well under the 256-byte target. The
 * mod functions identically for vanilla clients that never receive this payload.
 *
 * @param globalEi        world Evolution Index
 * @param playerEi        the receiving player's personal Evolution Index
 * @param stageOrdinal    {@link com.smartmobevolution.util.EvolutionStage} ordinal
 * @param tickCostMs      current average SME tick cost
 * @param adaptationMask  bitmask of active goal types (bit i = {@link com.smartmobevolution.util.GoalType} ordinal i)
 */
public record DebugOverlayPayload(float globalEi, float playerEi, int stageOrdinal,
                                  float tickCostMs, int adaptationMask) implements CustomPayload {

    public static final Id<DebugOverlayPayload> ID =
            new Id<>(Identifier.of(SmartMobEvolution.MOD_ID, "debug_overlay"));

    public static final PacketCodec<RegistryByteBuf, DebugOverlayPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.FLOAT, DebugOverlayPayload::globalEi,
            PacketCodecs.FLOAT, DebugOverlayPayload::playerEi,
            PacketCodecs.VAR_INT, DebugOverlayPayload::stageOrdinal,
            PacketCodecs.FLOAT, DebugOverlayPayload::tickCostMs,
            PacketCodecs.VAR_INT, DebugOverlayPayload::adaptationMask,
            DebugOverlayPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
