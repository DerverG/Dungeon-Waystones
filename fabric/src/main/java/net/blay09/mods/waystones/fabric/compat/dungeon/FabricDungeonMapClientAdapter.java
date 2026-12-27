package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonmap.api.client.DungeonMapClientApi;
import com.frikinjay.dungeonmap.api.client.MapAction;
import com.frikinjay.dungeonmap.api.client.MapView;
import com.frikinjay.dungeonmap.api.waypoint.Waypoint;
import com.frikinjay.dungeonmap.api.waypoint.WaypointService;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.client.ClientVisibleWaystonesCache;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientBridge;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientIntegration;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.config.WaystonesConfigData;
import net.blay09.mods.waystones.network.message.ServerboundMapTeleportWaystoneMessage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class FabricDungeonMapClientAdapter implements DungeonMapClientBridge {

    private static final String WAYPOINT_GROUP = "Waystones";
    private static final String WAYPOINT_SYMBOL = "W";

    private boolean syncing = false;
    private boolean pendingSync = false;

    public FabricDungeonMapClientAdapter() {
        final WaypointService service = DungeonMapClientApi.waypoints();
        if (service != null) {
            service.addListener(() -> {
                if (pendingSync && !syncing) {
                    syncWaypoints();
                }
            });
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pendingSync && !syncing && client.level != null) {
                final var wpService = DungeonMapClientApi.waypoints();
                if (wpService != null && wpService.isReady()) {
                    syncWaypoints();
                }
            }
        });

        DungeonMapClientApi.addAction(new MapAction() {
            @Override
            @Nullable
            public Component label(MapView view, int blockX, int blockZ) {
                final var config = WaystonesConfig.getActive().dungeonIntegration;
                if (!config.enableDungeonMap || config.mapTeleportMode == WaystonesConfigData.MapTeleportMode.DISABLED) {
                    return null;
                }
                return findWaystoneAt(view, blockX, blockZ)
                        .map(entry -> Component.translatable("gui.waystones.map.teleport_to_waystone")
                                .append(": ")
                                .append(entry.name()))
                        .orElse(null);
            }

            @Override
            public void run(MapView view, int blockX, int blockZ) {
                final var config = WaystonesConfig.getActive().dungeonIntegration;
                if (!config.enableDungeonMap || config.mapTeleportMode == WaystonesConfigData.MapTeleportMode.DISABLED) {
                    return;
                }
                findWaystoneAt(view, blockX, blockZ).ifPresent(entry -> {
                    Balm.getNetworking().sendToServer(new ServerboundMapTeleportWaystoneMessage(entry.waystoneUid()));
                    Minecraft.getInstance().setScreen(null);
                });
            }

            @Override
            public int order() {
                return 150;
            }
        });

        DungeonMapClientIntegration.registerMapBridge(this);
        syncWaypoints();
    }

    @Override
    public void onVisibleWaystonesUpdated() {
        final var mc = Minecraft.getInstance();
        mc.execute(() -> {
            // Do not erase persisted waypoints when disconnecting from a world/server.
            if (mc.level == null) {
                pendingSync = false;
                return;
            }
            syncWaypoints();
        });
    }

    @Override
    public boolean openMap(ResourceKey<Level> dimension, double x, double z) {
        DungeonMapClientApi.openMap(dimension, x, z);
        return true;
    }

    private void syncWaypoints() {
        if (syncing) {
            return;
        }
        final var mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        final var service = DungeonMapClientApi.waypoints();
        if (service == null || !service.isReady()) {
            pendingSync = true;
            return;
        }

        syncing = true;
        pendingSync = false;
        try {
            if (!WaystonesConfig.getActive().dungeonIntegration.enableDungeonMap) {
                for (final var wp : List.copyOf(service.all())) {
                    if (WAYPOINT_GROUP.equals(wp.group())) {
                        service.remove(wp.id());
                    }
                }
                return;
            }

            final Map<UUID, ClientVisibleWaystonesCache.VisibleWaystoneEntry> byId = new HashMap<>();
            for (final var entry : ClientVisibleWaystonesCache.all()) {
                byId.put(entry.waystoneUid(), entry);
            }

            // Remove stale managed waypoints only (never touch player-created waypoints in other groups).
            for (final var wp : List.copyOf(service.all())) {
                if (WAYPOINT_GROUP.equals(wp.group()) && !byId.containsKey(wp.id())) {
                    service.remove(wp.id());
                }
            }

            final long now = System.currentTimeMillis();
            for (final var entry : byId.values()) {
                final String rawName = entry.name().getString();
                final String name = rawName.isBlank() ? "Waystone" : rawName;
                final Waypoint existing = service.get(entry.waystoneUid());
                if (existing == null) {
                    final int defaultColor = defaultColorFor(entry);
                    final Waypoint waypoint = new Waypoint(
                            entry.waystoneUid(),
                            name,
                            WAYPOINT_SYMBOL,
                            defaultColor,
                            entry.pos(),
                            entry.dimension(),
                            Waypoint.Kind.NORMAL,
                            true,
                            WAYPOINT_GROUP,
                            now);
                    service.add(waypoint);
                } else if (!existing.name().equals(name)
                        || !existing.pos().equals(entry.pos())
                        || !existing.dimension().equals(entry.dimension())) {
                    // Preserve user-edited color, symbol, visibility, kind, and created timestamp.
                    service.update(existing.withName(name).withPos(entry.pos()).withDimension(entry.dimension()));
                }
            }
        } finally {
            syncing = false;
        }
    }

    private static int defaultColorFor(ClientVisibleWaystonesCache.VisibleWaystoneEntry entry) {
        return switch (entry.visibility()) {
            case GLOBAL -> 0xFFD700;
            case PARTY -> DungeonPartyIntegration.getClientPartyColor().orElse(0x55FFFF) & 0xFFFFFF;
            case PARTY_AND_ALLIES -> (entry.sameParty()
                    ? DungeonPartyIntegration.getClientPartyColor().orElse(0x55FFFF)
                    : 0x55FF55) & 0xFFFFFF;
            default -> 0xAA55FF;
        };
    }

    private static Optional<ClientVisibleWaystonesCache.VisibleWaystoneEntry> findWaystoneAt(MapView view, int blockX, int blockZ) {
        final double targetX = blockX + 0.5;
        final double targetZ = blockZ + 0.5;
        final double maxDist = Math.max(4.0, 12.0 / Math.max(0.05, view.scale()));
        final double maxDistSq = maxDist * maxDist;

        ClientVisibleWaystonesCache.VisibleWaystoneEntry closest = null;
        double closestDistSq = maxDistSq;
        for (final var entry : ClientVisibleWaystonesCache.inDimension(view.dimension())) {
            final double dx = (entry.pos().getX() + 0.5) - targetX;
            final double dz = (entry.pos().getZ() + 0.5) - targetZ;
            final double distSq = dx * dx + dz * dz;
            if (distSq <= closestDistSq) {
                closestDistSq = distSq;
                closest = entry;
            }
        }
        return Optional.ofNullable(closest);
    }
}
