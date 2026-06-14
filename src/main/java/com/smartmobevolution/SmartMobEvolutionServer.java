package com.smartmobevolution;

import net.fabricmc.api.DedicatedServerModInitializer;

/**
 * Dedicated-server entrypoint. The mod is fully server-authoritative, so almost all behaviour
 * is registered in {@link SmartMobEvolution}; this entrypoint exists for dedicated-server-only
 * hooks and to document that the mod runs correctly without any client component.
 */
public final class SmartMobEvolutionServer implements DedicatedServerModInitializer {

    @Override
    public void onInitializeServer() {
        SmartMobEvolution.LOGGER.info("Smart Mob Evolution running in dedicated-server mode.");
    }
}
