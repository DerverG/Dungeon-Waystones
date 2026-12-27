package net.blay09.mods.waystones.compat.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Optional;

public interface DungeonClaimsBridge {
    record ClaimSnapshot(String ownerName, int color, boolean server, boolean mine, boolean ally) {
    }

    boolean isServerRunning();

    boolean canPlace(ServerPlayer player, Level level, BlockPos pos);

    boolean canBreak(ServerPlayer player, Level level, BlockPos pos);

    boolean canInteract(ServerPlayer player, Level level, BlockPos pos);

    boolean canUseItems(ServerPlayer player, Level level, BlockPos pos);

    Optional<ClaimSnapshot> getClientClaimAt(ResourceKey<Level> dimension, BlockPos pos);
}
