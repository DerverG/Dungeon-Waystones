package net.blay09.mods.waystones.core;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneOrigin;
import net.blay09.mods.waystones.api.error.WaystoneEditError;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.permission.ModPermissions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.Set;

public class WaystonePermissionManager {

    private static final Set<WaystoneVisibility> DEFAULT_VISIBILITIES = Set.of(
            WaystoneVisibility.SHARD_ONLY,
            WaystoneVisibility.ACTIVATION,
            WaystoneVisibility.PARTY,
            WaystoneVisibility.PARTY_AND_ALLIES,
            WaystoneVisibility.ORANGE_SHARESTONE,
            WaystoneVisibility.MAGENTA_SHARESTONE,
            WaystoneVisibility.LIGHT_BLUE_SHARESTONE,
            WaystoneVisibility.YELLOW_SHARESTONE,
            WaystoneVisibility.LIME_SHARESTONE,
            WaystoneVisibility.PINK_SHARESTONE,
            WaystoneVisibility.GRAY_SHARESTONE,
            WaystoneVisibility.LIGHT_GRAY_SHARESTONE,
            WaystoneVisibility.CYAN_SHARESTONE,
            WaystoneVisibility.PURPLE_SHARESTONE,
            WaystoneVisibility.BLUE_SHARESTONE,
            WaystoneVisibility.BROWN_SHARESTONE,
            WaystoneVisibility.GREEN_SHARESTONE,
            WaystoneVisibility.RED_SHARESTONE,
            WaystoneVisibility.BLACK_SHARESTONE);

    public static Optional<WaystoneEditError> mayEditWaystone(ServerPlayer player, Waystone waystone) {
        if (waystone.getVisibility() == WaystoneVisibility.GLOBAL) {
            return mayManageGlobalWaystones(player) ? Optional.empty() : Optional.of(new WaystoneEditError.RequiresOp());
        }

        if (isOp(player) || skipsPermissions(player)) {
            return Optional.empty();
        }

        final var config = WaystonesConfig.getActive();
        if (waystone.hasOwner() && config.general.restrictedWaystones.contains(WaystoneOrigin.PLAYER) && !waystone.isOwner(player)) {
            return Optional.of(new WaystoneEditError.NotOwner());
        }

        if (waystone.getOrigin() != WaystoneOrigin.PLAYER && config.general.restrictedWaystones.contains(waystone.getOrigin())) {
            return Optional.of(new WaystoneEditError.NotOwner());
        }

        return Optional.empty();
    }

    public static boolean isAllowedVisibility(WaystoneVisibility visibility) {
        return !visibility.isLegacy() && DEFAULT_VISIBILITIES.contains(visibility);
    }

    public static boolean isAllowedVisibility(ServerPlayer player, WaystoneVisibility visibility) {
        if (visibility.isLegacy()) {
            return false;
        }
        if (visibility == WaystoneVisibility.GLOBAL) {
            return mayManageGlobalWaystones(player);
        }
        return DEFAULT_VISIBILITIES.contains(visibility);
    }

    public static boolean isOp(Player player) {
        final int requiredLevel = Math.max(1, WaystonesConfig.getActive().dungeonIntegration.globalWaystoneOpLevel);
        return player.hasPermissions(requiredLevel);
    }

    public static boolean mayManageGlobalWaystones(Player player) {
        return isOp(player);
    }

    public static boolean mayManageGlobalWaystones(ServerPlayer player) {
        return isOp(player);
    }

    public static boolean canEveryoneManageGlobalWaystones() {
        return false;
    }

    public static boolean skipsPermissions(ServerPlayer player) {
        return Balm.getPermissions().hasPermission(player, ModPermissions.EDIT_ALL);
    }

    public static boolean isEntityDeniedTeleports(Entity entity) {
        final var deniedEntities = WaystonesConfig.getActive().teleports.entityDenyList;
        return deniedEntities.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }
}
