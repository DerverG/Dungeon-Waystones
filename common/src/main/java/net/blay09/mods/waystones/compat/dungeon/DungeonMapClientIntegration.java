package net.blay09.mods.waystones.compat.dungeon;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;

public final class DungeonMapClientIntegration {
    private static volatile @Nullable DungeonMapClientBridge mapBridge;
    private static volatile @Nullable DungeonMapClientBridge minimapBridge;
    private static final AtomicBoolean loggedBridgeError = new AtomicBoolean(false);

    private DungeonMapClientIntegration() {
    }

    public static void registerMapBridge(@Nullable DungeonMapClientBridge bridge) {
        mapBridge = bridge;
        loggedBridgeError.set(false);
    }

    public static void registerMinimapBridge(@Nullable DungeonMapClientBridge bridge) {
        minimapBridge = bridge;
        loggedBridgeError.set(false);
    }

    public static boolean canOpenMap() {
        return mapBridge != null && WaystonesConfig.getActive().dungeonIntegration.enableDungeonMap;
    }

    public static boolean openMap(ResourceKey<Level> dimension, double x, double z) {
        final var map = mapBridge;
        if (map == null || !WaystonesConfig.getActive().dungeonIntegration.enableDungeonMap) {
            return false;
        }
        try {
            return map.openMap(dimension, x, z);
        } catch (Throwable t) {
            logOnce("Failed opening DungeonMap at location", t);
            return false;
        }
    }

    public static void onVisibleWaystonesUpdated() {
        final var map = mapBridge;
        if (map != null) {
            try {
                map.onVisibleWaystonesUpdated();
            } catch (Throwable t) {
                logOnce("Failed notifying DungeonMap bridge", t);
            }
        }
        final var minimap = minimapBridge;
        if (minimap != null) {
            try {
                minimap.onVisibleWaystonesUpdated();
            } catch (Throwable t) {
                logOnce("Failed notifying DungeonMinimap bridge", t);
            }
        }
    }

    private static void logOnce(String message, Throwable t) {
        if (loggedBridgeError.compareAndSet(false, true)) {
            Waystones.logger.warn("{}: {}", message, t.toString());
        }
    }
}
