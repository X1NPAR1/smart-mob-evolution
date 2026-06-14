package com.smartmobevolution.client;

import com.smartmobevolution.network.DebugOverlayPayload;
import com.smartmobevolution.util.EvolutionStage;
import com.smartmobevolution.util.GoalType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Client-side debug overlay. Stores the most recent {@link DebugOverlayPayload} pushed by the
 * server and renders a small corner readout while packets keep arriving. Entirely optional —
 * absent on vanilla clients, and inert until the server starts sending (operator-toggled).
 */
public final class DebugOverlayHud {

    /** Stop rendering if no packet has arrived within this window (server overlay turned off). */
    private static final long STALE_MILLIS = 2_500L;
    private static final int MARGIN = 4;
    private static final int LINE_HEIGHT = 10;
    private static final int COLOR = 0xFFFFFF;

    private static volatile DebugOverlayPayload latest;
    private static volatile long lastReceivedMillis;

    private DebugOverlayHud() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(DebugOverlayPayload.ID, (payload, context) -> {
            latest = payload;
            lastReceivedMillis = System.currentTimeMillis();
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context));
    }

    private static void render(DrawContext context) {
        DebugOverlayPayload payload = latest;
        if (payload == null || System.currentTimeMillis() - lastReceivedMillis > STALE_MILLIS) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.textRenderer == null) {
            return;
        }

        EvolutionStage stage = stageFromOrdinal(payload.stageOrdinal());
        int y = MARGIN;
        y = line(context, client, "[SME Debug]", y);
        y = line(context, client, String.format("Global EI: %.1f | Stage: %s", payload.globalEi(), stage.displayName()), y);
        y = line(context, client, String.format("Personal EI: %.1f", payload.playerEi()), y);
        y = line(context, client, "Adaptations: " + formatAdaptations(payload.adaptationMask()), y);
        line(context, client, String.format("Tick cost: %.2f ms avg", payload.tickCostMs()), y);
    }

    private static int line(DrawContext context, MinecraftClient client, String text, int y) {
        context.drawText(client.textRenderer, text, MARGIN, y, COLOR, true);
        return y + LINE_HEIGHT;
    }

    private static String formatAdaptations(int mask) {
        StringBuilder sb = new StringBuilder();
        for (GoalType goal : GoalType.values()) {
            if ((mask & (1 << goal.ordinal())) != 0) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(goal.name());
            }
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    private static EvolutionStage stageFromOrdinal(int ordinal) {
        EvolutionStage[] values = EvolutionStage.values();
        if (ordinal < 0 || ordinal >= values.length) {
            return EvolutionStage.VANILLA;
        }
        return values[ordinal];
    }
}
