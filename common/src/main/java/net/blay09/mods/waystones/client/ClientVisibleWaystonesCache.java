package net.blay09.mods.waystones.client;

import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientIntegration;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class ClientVisibleWaystonesCache {
    public record VisibleWaystoneEntry(
            UUID waystoneUid,
            ResourceLocation waystoneType,
            Component name,
            WaystoneVisibility visibility,
            ResourceKey<Level> dimension,
            BlockPos pos,
            @Nullable UUID ownerUid,
            @Nullable String ownerName,
            boolean activated,
            boolean sameParty,
            boolean allyParty
    ) {
    }

    private static final Map<UUID, VisibleWaystoneEntry> ENTRIES = new ConcurrentHashMap<>();
    private static final AtomicInteger REVISION = new AtomicInteger();

    private ClientVisibleWaystonesCache() {
    }

    public static void replaceAll(Collection<VisibleWaystoneEntry> entries) {
        ENTRIES.clear();
        for (final var entry : entries) {
            ENTRIES.put(entry.waystoneUid(), entry);
        }
        REVISION.incrementAndGet();
        DungeonMapClientIntegration.onVisibleWaystonesUpdated();
    }

    public static void clear() {
        ENTRIES.clear();
        REVISION.incrementAndGet();
        DungeonMapClientIntegration.onVisibleWaystonesUpdated();
    }

    public static Collection<VisibleWaystoneEntry> all() {
        return List.copyOf(ENTRIES.values());
    }

    public static List<VisibleWaystoneEntry> inDimension(ResourceKey<Level> dimension) {
        return ENTRIES.values().stream()
                .filter(entry -> entry.dimension().equals(dimension))
                .toList();
    }

    public static Optional<VisibleWaystoneEntry> get(UUID waystoneUid) {
        return Optional.ofNullable(ENTRIES.get(waystoneUid));
    }

    public static int revision() {
        return REVISION.get();
    }
}
