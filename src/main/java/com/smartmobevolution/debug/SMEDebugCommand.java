package com.smartmobevolution.debug;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.smartmobevolution.SMEServices;
import com.smartmobevolution.data.model.PlayerEvolutionData;
import com.smartmobevolution.evolution.EvolutionService;
import com.smartmobevolution.util.EvolutionStage;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Registers the {@code /sme} operator command tree for inspecting and resetting evolution
 * state. All subcommands require permission level 2. Output is sent to the command source and
 * never logged at TRACE in release.
 */
public final class SMEDebugCommand {

    private SMEDebugCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("sme")
                .requires(source -> source.hasPermissionLevel(2))
                .then(literal("status").executes(SMEDebugCommand::status))
                .then(literal("perf").executes(SMEDebugCommand::perf))
                .then(literal("dump").executes(SMEDebugCommand::dump))
                .then(literal("overlay").executes(SMEDebugCommand::toggleOverlay))
                .then(literal("global")
                        .then(literal("reset").executes(SMEDebugCommand::resetGlobal)))
                .then(literal("player")
                        .then(argument("target", EntityArgumentType.player())
                                .executes(SMEDebugCommand::playerInfo)
                                .then(literal("reset").executes(SMEDebugCommand::resetPlayer)))));
    }

    private static int status(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        float globalEi = services.evolutionService().global().globalEvolutionIndex();
        source.sendFeedback(() -> Text.literal(String.format(
                "[SME] Global EI: %.1f (%s) | Tracked players: %d | Queue depth: %d",
                globalEi,
                EvolutionStage.fromIndex(globalEi).displayName(),
                services.evolutionService().allPlayers().size(),
                services.observerService().approxDepth())), false);
        return 1;
    }

    private static int perf(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal(String.format(
                "[SME] Tick avg: %.3f ms | Throttle: %s | Dropped: %d | GC: %d/%dms | Heap: %d MB",
                services.tickBudgetManager().averageMs(),
                services.tickBudgetManager().isEmergencyThrottle(),
                services.observerService().droppedCount(),
                services.gcPressureMonitor().recentGcCount(),
                services.gcPressureMonitor().recentGcTimeMs(),
                services.gcPressureMonitor().heapUsedMb())), false);
        source.sendFeedback(() -> Text.literal("[SME] Sections: " + services.profiler().report()), false);
        return 1;
    }

    private static int dump(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getGameDir().resolve("sme-dumps");
        java.nio.file.Path file = com.smartmobevolution.debug.EvolutionDumper.dump(
                services.evolutionService(), dir);
        if (file == null) {
            source.sendError(Text.literal("[SME] Dump failed; see server log."));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("[SME] Dumped evolution state to " + file), true);
        return 1;
    }

    private static int toggleOverlay(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        ServerCommandSource source = ctx.getSource();
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        ServerPlayerEntity player = source.getPlayerOrThrow();
        boolean enabled = services.debugOverlayService().toggle(player.getUuid());
        source.sendFeedback(() -> Text.literal("[SME] Debug overlay " + (enabled ? "enabled" : "disabled")
                + " (requires the client component to display)."), false);
        return 1;
    }

    private static int playerInfo(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        EvolutionService evo = services.evolutionService();
        PlayerEvolutionData data = evo.getPlayer(target.getUuid());
        if (data == null) {
            source.sendFeedback(() -> Text.literal("[SME] No evolution data for " + target.getName().getString()), false);
            return 1;
        }
        source.sendFeedback(() -> Text.literal(String.format(
                "[SME] %s — Personal EI: %.1f | Stage: %s | Shield rate: %.2f | Ranged share: %.2f | Patterns: %d | Group: %d%s",
                target.getName().getString(),
                data.evolutionIndex(),
                evo.stageFor(target.getUuid()).displayName(),
                data.combatProfile().shieldUsageRate(),
                data.combatProfile().rangedShare(),
                data.patternLocks().size(),
                services.coopObserver().groupSize(target.getUuid()),
                services.coopObserver().isIsolated(target.getUuid()) ? " (isolated)" : "")), false);
        return 1;
    }

    private static int resetPlayer(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        ServerCommandSource source = ctx.getSource();
        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        services.evolutionService().resetPlayer(target.getUuid());
        source.sendFeedback(() -> Text.literal("[SME] Reset evolution data for " + target.getName().getString()), true);
        return 1;
    }

    private static int resetGlobal(CommandContext<ServerCommandSource> ctx) {
        ServerCommandSource source = ctx.getSource();
        SMEServices services = SMEServices.get();
        if (services == null) {
            source.sendError(Text.literal("SME engine is not running."));
            return 0;
        }
        services.evolutionService().resetGlobal();
        source.sendFeedback(() -> Text.literal("[SME] Global evolution state reset."), true);
        return 1;
    }
}
