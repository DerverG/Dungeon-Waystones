package net.blay09.mods.waystones.compat.dungeon;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.WaystoneIndexManager;
import net.blay09.mods.waystones.core.WaystoneSyncManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DungeonPartyIntegration {
    private static volatile @Nullable DungeonPartyBridge bridge;
    private static final AtomicBoolean loggedBridgeError = new AtomicBoolean(false);

    private DungeonPartyIntegration() {
    }

    public static void registerBridge(@Nullable DungeonPartyBridge newBridge) {
        bridge = newBridge;
        loggedBridgeError.set(false);
    }

    public static boolean isAvailable() {
        if (!WaystonesConfig.getActive().dungeonIntegration.enableDungeonParty) {
            return false;
        }
        final var current = bridge;
        if (current == null) {
            return false;
        }
        try {
            return current.isServerRunning();
        } catch (Throwable t) {
            logOnce("Failed checking DungeonParty server state", t);
            return false;
        }
    }

    public static Optional<UUID> getPartyId(UUID playerUid) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            return bridge.getPartyId(playerUid);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonParty getPartyId", t);
            return Optional.empty();
        }
    }

    public static Optional<String> getPartyName(UUID playerUid) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            return bridge.getPartyName(playerUid);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonParty getPartyName", t);
            return Optional.empty();
        }
    }

    public static boolean isSameParty(UUID firstPlayerUid, UUID secondPlayerUid) {
        if (!isAvailable()) {
            return false;
        }
        try {
            return bridge.isSameParty(firstPlayerUid, secondPlayerUid);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonParty isSameParty", t);
            return false;
        }
    }

    public static boolean areAllies(UUID firstPlayerUid, UUID secondPlayerUid) {
        if (!isAvailable()) {
            return false;
        }
        try {
            return bridge.areAllies(firstPlayerUid, secondPlayerUid);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonParty areAllies", t);
            return false;
        }
    }

    public static void notifyParty(UUID partyId, Component message) {
        if (!isAvailable()) {
            return;
        }
        try {
            bridge.notifyParty(partyId, message);
        } catch (Throwable t) {
            logOnce("Failed sending DungeonParty notification", t);
        }
    }

    public static boolean isClientAvailable() {
        if (!WaystonesConfig.getActive().dungeonIntegration.enableDungeonParty) {
            return false;
        }
        final var current = bridge;
        if (current == null) {
            return false;
        }
        try {
            return current.isClientAvailable();
        } catch (Throwable t) {
            logOnce("Failed checking DungeonParty client state", t);
            return false;
        }
    }

    public static OptionalInt getClientPartyColor() {
        if (!isClientAvailable()) {
            return OptionalInt.empty();
        }
        try {
            return bridge.getClientPartyColor();
        } catch (Throwable t) {
            logOnce("Failed querying DungeonParty client color", t);
            return OptionalInt.empty();
        }
    }

    public static void onPartyTopologyChanged(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        final Runnable task = () -> {
            WaystoneIndexManager.rebuildIndex(server);
            WaystoneSyncManager.sendVisibleWaystonesToAll(server);
        };
        if (server.isSameThread()) {
            task.run();
        } else {
            server.execute(task);
        }
    }

    private static void logOnce(String message, Throwable t) {
        if (loggedBridgeError.compareAndSet(false, true)) {
            Waystones.logger.warn("{}: {}", message, t.toString());
        }
    }
}
