package net.blay09.mods.waystones.compat.dungeon;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.config.WaystonesConfig;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;

public final class DungeonConfigIntegration {
    private static volatile @Nullable DungeonConfigBridge bridge;
    private static final AtomicBoolean loggedBridgeError = new AtomicBoolean(false);

    private DungeonConfigIntegration() {
    }

    public static void registerBridge(@Nullable DungeonConfigBridge newBridge) {
        bridge = newBridge;
        loggedBridgeError.set(false);
    }

    public static boolean isAvailable() {
        return WaystonesConfig.getActive().dungeonIntegration.enableDungeonConfigBridge && bridge != null;
    }

    public static void syncFromBalm() {
        if (!isAvailable()) {
            return;
        }
        try {
            bridge.syncFromBalm();
        } catch (Throwable t) {
            if (loggedBridgeError.compareAndSet(false, true)) {
                Waystones.logger.warn("Failed syncing config to DungeonConfig: {}", t.toString());
            }
        }
    }
}
