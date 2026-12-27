package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonminimap.api.DungeonMinimapApi;
import com.frikinjay.dungeonminimap.api.MinimapMarker;
import net.blay09.mods.waystones.client.ClientVisibleWaystonesCache;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientBridge;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientIntegration;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class FabricDungeonMinimapClientAdapter implements DungeonMapClientBridge {

    private static final String MARKER_SOURCE_ID = "waystones:waystones";

    public FabricDungeonMinimapClientAdapter() {
        DungeonMinimapApi.addMarkers(MARKER_SOURCE_ID, this::collectMarkers);
        DungeonMapClientIntegration.registerMinimapBridge(this);
    }

    @Override
    public void onVisibleWaystonesUpdated() {
        // DungeonMinimap polls MarkerProvider dynamically on the client thread.
    }

    private void collectMarkers(ResourceKey<Level> dimension, Consumer<MinimapMarker> out) {
        final var config = WaystonesConfig.getActive().dungeonIntegration;
        if (!config.enableDungeonMinimap) {
            return;
        }
        final boolean inWorld = config.showWaystonesInWorldOnMap;
        for (final var entry : ClientVisibleWaystonesCache.inDimension(dimension)) {
            final MinimapMarker.Icon icon;
            final int color;
            final boolean pinToEdge;
            switch (entry.visibility()) {
                case GLOBAL -> {
                    icon = MinimapMarker.Icon.OBJECTIVE;
                    color = 0xFFFFD700;
                    pinToEdge = true;
                }
                case PARTY -> {
                    icon = MinimapMarker.Icon.SQUARE;
                    color = DungeonPartyIntegration.getClientPartyColor().orElse(0xFF55FFFF);
                    pinToEdge = true;
                }
                case PARTY_AND_ALLIES -> {
                    icon = MinimapMarker.Icon.SQUARE;
                    color = entry.sameParty()
                            ? DungeonPartyIntegration.getClientPartyColor().orElse(0xFF55FFFF)
                            : 0xFF55FF55;
                    pinToEdge = true;
                }
                default -> {
                    icon = MinimapMarker.Icon.DIAMOND;
                    color = 0xFFAA55FF;
                    pinToEdge = false;
                }
            }

            out.accept(new MinimapMarker(
                    "waystone:" + entry.waystoneUid(),
                    entry.pos().getX() + 0.5,
                    entry.pos().getY() + 1.0,
                    entry.pos().getZ() + 0.5,
                    icon,
                    color,
                    entry.name(),
                    pinToEdge,
                    inWorld));
        }
    }
}
