package com.smartmobevolution.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint. The mod is fully server-authoritative and functions with vanilla clients;
 * this component exists only to host the optional debug overlay and is intentionally inert
 * until that overlay is toggled by an operator. No client-side game state is ever maintained.
 */
public final class SmartMobEvolutionClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger("SME/Client");

    @Override
    public void onInitializeClient() {
        DebugOverlayHud.register();
        LOGGER.info("Smart Mob Evolution client component ready (debug overlay available on request).");
    }
}
