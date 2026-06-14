package com.smartmobevolution.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Central registration point for the mod's custom network payloads. Called from the common
 * initializer so both the integrated server and dedicated server register the S2C type; the
 * client additionally registers a receiver in its own initializer.
 */
public final class SMEPackets {

    private SMEPackets() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(DebugOverlayPayload.ID, DebugOverlayPayload.CODEC);
    }
}
