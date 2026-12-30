package net.blay09.mods.waystones.compat.dungeon;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneOrigin;
import net.blay09.mods.waystones.api.WaystoneTeleportContext;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.block.WaystoneBlockBase;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.WaystoneManagerImpl;
import net.blay09.mods.waystones.core.WaystonePermissionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public final class DungeonClaimsIntegration {
    private static volatile @Nullable DungeonClaimsBridge bridge;
    private static final AtomicBoolean loggedBridgeError = new AtomicBoolean(false);

    private DungeonClaimsIntegration() {
    }

    public static void registerBridge(@Nullable DungeonClaimsBridge newBridge) {
        bridge = newBridge;
        loggedBridgeError.set(false);
    }

    public static boolean isAvailable() {
        if (!WaystonesConfig.getActive().dungeonIntegration.enableDungeonClaims) {
            return false;
        }
        final var current = bridge;
        if (current == null) {
            return false;
        }
        try {
            return current.isServerRunning();
        } catch (Throwable t) {
            logOnce("Failed checking DungeonClaims server state", t);
            return false;
        }
    }

    public static boolean canPlaceWaystone(ServerPlayer player, Level level, BlockPos pos, boolean isDoubleBlock) {
        if (!isAvailable()) {
            return true;
        }
        try {
            if (!bridge.canPlace(player, level, pos)) {
                return false;
            }
            if (isDoubleBlock && !bridge.canPlace(player, level, pos.above())) {
                return false;
            }
            return true;
        } catch (Throwable t) {
            logOnce("Failed querying DungeonClaims canPlace", t);
            return true;
        }
    }

    public static boolean isNaturalWaystoneProtected(ServerPlayer player, Level level, BlockPos pos, Waystone waystone) {
        if (!WaystonesConfig.getActive().worldGen.preventBreakingNaturalWaystones) {
            return false;
        }
        if (player.getAbilities().instabuild || player.hasPermissions(2)) {
            return false;
        }
        if (waystone.wasGenerated()) {
            return true;
        }
        if (!waystone.isValid()) {
            final var state = level.getBlockState(pos);
            if (state.hasProperty(WaystoneBlockBase.ORIGIN)) {
                final var origin = state.getValue(WaystoneBlockBase.ORIGIN);
                return origin == WaystoneOrigin.VILLAGE
                        || origin == WaystoneOrigin.WILDERNESS
                        || origin == WaystoneOrigin.DUNGEON;
            }
        }
        return false;
    }

    public static boolean canBreakWaystone(ServerPlayer player, Level level, BlockPos pos, Waystone waystone) {
        if (isNaturalWaystoneProtected(player, level, pos, waystone)) {
            return false;
        }

        if (waystone.getVisibility() == WaystoneVisibility.GLOBAL && !WaystonePermissionManager.mayManageGlobalWaystones(player)) {
            return false;
        }

        final var config = WaystonesConfig.getActive();
        if (waystone.hasOwner()
                && config.general.restrictedWaystones.contains(WaystoneOrigin.PLAYER)
                && !waystone.isOwner(player)
                && !WaystonePermissionManager.isOp(player)) {
            return false;
        }

        if (!isAvailable()) {
            return true;
        }
        try {
            return bridge.canBreak(player, level, pos);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonClaims canBreak", t);
            return true;
        }
    }

    public static boolean canInteractWithWaystone(ServerPlayer player, Level level, BlockPos pos, Waystone waystone) {
        if (WaystonesConfig.getActive().dungeonIntegration.allowUsingWaystonesInClaims) {
            return true;
        }
        if (waystone.getVisibility() == WaystoneVisibility.GLOBAL) {
            return true;
        }
        if (!isAvailable()) {
            return true;
        }
        try {
            return bridge.canInteract(player, level, pos);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonClaims canInteract", t);
            return true;
        }
    }

    public static boolean canTeleportFrom(ServerPlayer player, WaystoneTeleportContext context) {
        if (!isAvailable()) {
            return true;
        }
        final var fromWaystone = context.getFromWaystone();
        if (fromWaystone.isPresent()) {
            final var source = fromWaystone.get();
            final var sourceLevel = player.server.getLevel(source.getDimension());
            return canInteractWithWaystone(player, sourceLevel != null ? sourceLevel : player.level(), source.getPos(), source);
        }
        if (!context.getWarpItem().isEmpty()) {
            try {
                return bridge.canUseItems(player, player.level(), player.blockPosition());
            } catch (Throwable t) {
                logOnce("Failed querying DungeonClaims canUseItems", t);
                return true;
            }
        }
        return true;
    }

    public static boolean canTeleportTo(ServerPlayer player, ServerLevel targetLevel, Waystone targetWaystone) {
        if (targetWaystone.getVisibility() == WaystoneVisibility.GLOBAL) {
            return true;
        }
        if (!isAvailable()) {
            return true;
        }
        try {
            return bridge.canInteract(player, targetLevel, targetWaystone.getPos());
        } catch (Throwable t) {
            logOnce("Failed querying DungeonClaims canInteract (destination)", t);
            return true;
        }
    }

    public static boolean shouldAllowClaimOnChunk(MinecraftServer server, @Nullable ServerPlayer player, ResourceKey<Level> dimension, ChunkPos chunk) {
        final var config = WaystonesConfig.getActive().dungeonIntegration;
        if (!config.enableDungeonClaims || !config.protectGlobalWaystonesFromClaims) {
            return true;
        }
        if (player != null && WaystonePermissionManager.mayManageGlobalWaystones(player)) {
            return true;
        }
        final var store = WaystoneManagerImpl.get(server);
        return store.getWaystones().noneMatch(w ->
                !w.isTransient()
                        && w.getVisibility() == WaystoneVisibility.GLOBAL
                        && dimension.equals(w.getDimension())
                        && new ChunkPos(w.getPos()).equals(chunk));
    }

    @Nullable
    public static Boolean evaluateProtectionHook(ServerPlayer player, Level level, BlockPos pos, boolean isContainerAction, boolean isInteractAction) {
        if (!isAvailable() || level.isClientSide) {
            return null;
        }
        if (!(level.getBlockState(pos).getBlock() instanceof WaystoneBlockBase)) {
            return null;
        }
        final var waystoneOpt = WaystoneManagerImpl.get(level.getServer()).getWaystoneAt(level, pos);
        if (isInteractAction && WaystonesConfig.getActive().dungeonIntegration.allowUsingWaystonesInClaims) {
            return Boolean.TRUE;
        }
        if (waystoneOpt.isPresent() && waystoneOpt.get().getVisibility() == WaystoneVisibility.GLOBAL) {
            if (isContainerAction || isInteractAction) {
                return Boolean.TRUE;
            }
        }
        if (isContainerAction) {
            try {
                return bridge.canInteract(player, level, pos);
            } catch (Throwable t) {
                logOnce("Failed evaluating DungeonClaims protection hook", t);
                return null;
            }
        }
        return null;
    }

    public static Optional<DungeonClaimsBridge.ClaimSnapshot> getClientClaimAt(ResourceKey<Level> dimension, BlockPos pos) {
        final var config = WaystonesConfig.getActive().dungeonIntegration;
        if (!config.enableDungeonClaims || !config.showClaimInWaystoneList) {
            return Optional.empty();
        }
        final var current = bridge;
        if (current == null) {
            return Optional.empty();
        }
        try {
            return current.getClientClaimAt(dimension, pos);
        } catch (Throwable t) {
            logOnce("Failed querying DungeonClaims client claim", t);
            return Optional.empty();
        }
    }

    private static void logOnce(String message, Throwable t) {
        if (loggedBridgeError.compareAndSet(false, true)) {
            Waystones.logger.warn("{}: {}", message, t.toString());
        }
    }
}
