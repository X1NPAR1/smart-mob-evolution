package com.smartmobevolution.observer;

import com.smartmobevolution.data.model.BaseProfile;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Periodically scans a bounded cube around each player for structural blocks (fences, walls,
 * gates, doors) and classifies the resulting perimeter style. Runs at a low cadence (once per
 * in-game minute) and the scan radius is hard-bounded, so even very large bases cost a fixed,
 * small amount per player (edge case: 50k-block bases are sampled at the nearest player).
 */
public final class BaseStructureObserver {

    private static final long SCAN_INTERVAL = 1200L; // every minute
    private static final int SCAN_RADIUS = 6;
    private static final int PERIMETER_THRESHOLD = 8;

    private final ObserverService observerService;

    public BaseStructureObserver(ObserverService observerService) {
        this.observerService = observerService;
    }

    public void tick(MinecraftServer server, long time) {
        if (time % SCAN_INTERVAL != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            BaseProfile.PerimeterStyle style = scanAround(player);
            observerService.submit(ObservedEvent.base(player.getUuid(), style.ordinal()));
        }
    }

    private BaseProfile.PerimeterStyle scanAround(ServerPlayerEntity player) {
        World world = player.getWorld();
        BlockPos origin = player.getBlockPos();
        int perimeterBlocks = 0;
        int entranceBlocks = 0;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -SCAN_RADIUS; dy <= SCAN_RADIUS; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    Block block = world.getBlockState(origin.add(dx, dy, dz)).getBlock();
                    if (block instanceof FenceBlock || block instanceof WallBlock) {
                        perimeterBlocks++;
                    } else if (block instanceof DoorBlock || block instanceof FenceGateBlock) {
                        entranceBlocks++;
                    }
                }
            }
        }

        if (perimeterBlocks >= PERIMETER_THRESHOLD && entranceBlocks >= 1) {
            return BaseProfile.PerimeterStyle.MIXED;
        }
        if (perimeterBlocks >= PERIMETER_THRESHOLD) {
            return BaseProfile.PerimeterStyle.WALL;
        }
        return BaseProfile.PerimeterStyle.NONE;
    }
}
