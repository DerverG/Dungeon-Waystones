package net.blay09.mods.waystones.core;

import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneTypes;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public class WaystoneVisibilities {
    public static List<WaystoneVisibility> getVisibilityOptions(ServerPlayer player, Waystone waystone) {
        final var result = new ArrayList<WaystoneVisibility>();
        final var canManageGlobal = WaystonePermissionManager.mayManageGlobalWaystones(player);
        final var defaultVisibility = WaystonesConfig.getActive().general.defaultVisibility.asWaystoneVisibility();
        if (!defaultVisibility.isLegacy() && (defaultVisibility != WaystoneVisibility.GLOBAL || canManageGlobal)) {
            result.add(defaultVisibility);
        }
        final var baseVisibility = WaystoneVisibility.fromWaystoneType(waystone.getWaystoneType());
        if (!baseVisibility.isLegacy() && (baseVisibility != WaystoneVisibility.GLOBAL || canManageGlobal) && !result.contains(baseVisibility)) {
            result.add(baseVisibility);
        }
        if (WaystoneTypes.WAYSTONE.equals(waystone.getWaystoneType())) {
            if (!result.contains(WaystoneVisibility.ACTIVATION)) {
                result.add(WaystoneVisibility.ACTIVATION);
            }
            if (!result.contains(WaystoneVisibility.PARTY)) {
                result.add(WaystoneVisibility.PARTY);
            }
            if (!result.contains(WaystoneVisibility.PARTY_AND_ALLIES)) {
                result.add(WaystoneVisibility.PARTY_AND_ALLIES);
            }
            if (canManageGlobal && !result.contains(WaystoneVisibility.GLOBAL)) {
                result.add(WaystoneVisibility.GLOBAL);
            }
        }
        return result.stream()
                .filter(it -> !it.isLegacy() && it.isSupportedForWaystoneType(waystone.getWaystoneType()))
                .toList();
    }
}
