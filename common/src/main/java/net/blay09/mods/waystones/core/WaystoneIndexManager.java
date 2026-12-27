package net.blay09.mods.waystones.core;

import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public class WaystoneIndexManager {

    private static final Set<UUID> partySharedWaystones = new LinkedHashSet<>();
    private static final Set<UUID> globalWaystones = new LinkedHashSet<>();

    public static void rebuildIndex(MinecraftServer server) {
        partySharedWaystones.clear();
        globalWaystones.clear();
        for (final var waystone : WaystoneManagerImpl.get(server).getWaystones().toList()) {
            add(server, waystone);
        }
    }

    public static void visibilityChanged(MinecraftServer server, Waystone waystone, WaystoneVisibility previousVisibility) {
        if (previousVisibility == WaystoneVisibility.GLOBAL
                || previousVisibility.isPartyShared()
                || previousVisibility.isLegacy()) {
            remove(waystone);
        }
        add(server, waystone);
    }

    public static void waystoneRemoved(Waystone waystone) {
        remove(waystone);
    }

    /**
     * Kept as a no-op for mixin binary compatibility; vanilla scoreboard teams no longer control party sharing.
     */
    public static void playerTeamChanged(MinecraftServer server, String playerName) {
    }

    public static Collection<Waystone> getTargets(ServerPlayer player) {
        final var result = new ArrayList<Waystone>();
        result.addAll(getGlobalTargets(player));
        result.addAll(getPartyTargets(player));
        return result;
    }

    private static Collection<Waystone> getGlobalTargets(ServerPlayer player) {
        if (globalWaystones.isEmpty()) {
            return List.of();
        }

        final var store = WaystoneManagerImpl.get(player.level().getServer());
        final var result = new ArrayList<Waystone>();
        for (final var waystoneId : globalWaystones) {
            store.getWaystoneById(waystoneId)
                    .filter(waystone -> !waystone.isTransient() && waystone.getVisibility() == WaystoneVisibility.GLOBAL)
                    .ifPresent(result::add);
        }
        return result;
    }

    private static Collection<Waystone> getPartyTargets(ServerPlayer player) {
        if (partySharedWaystones.isEmpty() || !DungeonPartyIntegration.isAvailable()) {
            return List.of();
        }

        final var playerUid = player.getUUID();
        final var store = WaystoneManagerImpl.get(player.level().getServer());
        final var result = new ArrayList<Waystone>();
        for (final var waystoneId : partySharedWaystones) {
            store.getWaystoneById(waystoneId)
                    .filter(waystone -> !waystone.isTransient() && waystone.getVisibility().isPartyShared() && waystone.getOwnerUid() != null)
                    .filter(waystone -> {
                        final var ownerUid = waystone.getOwnerUid();
                        if (ownerUid.equals(playerUid)) {
                            return true;
                        }
                        if (waystone.getVisibility() == WaystoneVisibility.PARTY) {
                            return DungeonPartyIntegration.isSameParty(ownerUid, playerUid);
                        }
                        return DungeonPartyIntegration.areAllies(ownerUid, playerUid);
                    })
                    .ifPresent(result::add);
        }
        return result;
    }

    private static void add(MinecraftServer server, Waystone waystone) {
        // Prevent unnamed waystones from showing up on indexes
        if (waystone.wasGenerated() && !waystone.hasName()) {
            return;
        }
        if (waystone.isTransient()) {
            return;
        }

        final var visibility = waystone.getVisibility();
        if (visibility == WaystoneVisibility.GLOBAL) {
            globalWaystones.add(waystone.getWaystoneUid());
            return;
        }

        if (visibility.isPartyShared() && waystone.getOwnerUid() != null) {
            partySharedWaystones.add(waystone.getWaystoneUid());
        }
        // Legacy TEAM waystones are intentionally never indexed
    }

    private static void remove(Waystone waystone) {
        globalWaystones.remove(waystone.getWaystoneUid());
        partySharedWaystones.remove(waystone.getWaystoneUid());
    }
}
