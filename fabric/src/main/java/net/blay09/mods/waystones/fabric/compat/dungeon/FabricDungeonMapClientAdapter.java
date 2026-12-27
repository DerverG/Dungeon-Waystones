package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonmap.api.client.DungeonMapClientApi;
import com.frikinjay.dungeonmap.api.client.MapAction;
import com.frikinjay.dungeonmap.api.client.MapView;
import com.frikinjay.dungeonmap.api.marker.MapMarker;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.client.ClientVisibleWaystonesCache;
import net.blay09.mods.waystones.compat.dungeon.DungeonClaimsIntegration;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientBridge;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientIntegration;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.config.WaystonesConfigData;
import net.blay09.mods.waystones.network.message.ServerboundMapTeleportWaystoneMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

public class FabricDungeonMapClientAdapter implements DungeonMapClientBridge {

    private static final String MARKER_SOURCE_ID = "waystones:waystones";

    public FabricDungeonMapClientAdapter() {
        DungeonMapClientApi.addMarkers(MARKER_SOURCE_ID, this::collectMarkers);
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
    }

    @Override
    public void onVisibleWaystonesUpdated() {
        // DungeonMap polls MarkerProvider dynamically on the client thread.
    }

    private void collectMarkers(ResourceKey<Level> dimension, Consumer<MapMarker> out) {
        final var config = WaystonesConfig.getActive().dungeonIntegration;
        if (!config.enableDungeonMap) {
            return;
        }
        final boolean inWorld = config.showWaystonesInWorldOnMap;
        for (final var entry : ClientVisibleWaystonesCache.inDimension(dimension)) {
            final MapMarker.Icon icon;
            final int color;
            final int priority;
            switch (entry.visibility()) {
                case GLOBAL -> {
                    icon = MapMarker.Icon.STAR;
                    color = 0xFFFFD700;
                    priority = 30;
                }
                case PARTY -> {
                    icon = MapMarker.Icon.HOUSE;
                    color = DungeonPartyIntegration.getClientPartyColor().orElse(0xFF55FFFF);
                    priority = 20;
                }
                case PARTY_AND_ALLIES -> {
                    icon = MapMarker.Icon.FLAG;
                    color = entry.sameParty()
                            ? DungeonPartyIntegration.getClientPartyColor().orElse(0xFF55FFFF)
                            : 0xFF55FF55;
                    priority = 15;
                }
                default -> {
                    icon = MapMarker.Icon.DIAMOND;
                    color = 0xFFAA55FF;
                    priority = 10;
                }
            }

            final MutableComponent detail = Component.translatable(
                    "gui.waystones.waystone_settings.visibility." + entry.visibility().name().toLowerCase(Locale.ROOT));
            if (entry.ownerName() != null && !entry.ownerName().isBlank()) {
                detail.append(Component.literal(" • " + entry.ownerName()));
            }
            DungeonClaimsIntegration.getClientClaimAt(dimension, entry.pos())
                    .ifPresent(claim -> detail.append(Component.literal(" • "))
                            .append(Component.translatable(
                                    "tooltip.waystones.claim_owner",
                                    Component.literal(claim.ownerName()).withColor(claim.color()))));

            out.accept(new MapMarker(
                    "waystone:" + entry.waystoneUid(),
                    entry.pos().getX() + 0.5,
                    entry.pos().getY() + 1.0,
                    entry.pos().getZ() + 0.5,
                    icon,
                    color,
                    entry.name(),
                    detail,
                    inWorld,
                    priority));
        }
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
