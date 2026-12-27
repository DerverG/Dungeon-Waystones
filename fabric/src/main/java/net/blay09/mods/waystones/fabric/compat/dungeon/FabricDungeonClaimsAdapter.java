package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonclaims.api.Action;
import com.frikinjay.dungeonclaims.api.ClaimEvents;
import com.frikinjay.dungeonclaims.api.DungeonClaimsApi;
import com.frikinjay.dungeonclaims.api.client.DungeonClaimsClientApi;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.compat.dungeon.DungeonClaimsBridge;
import net.blay09.mods.waystones.compat.dungeon.DungeonClaimsIntegration;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Optional;

public class FabricDungeonClaimsAdapter implements DungeonClaimsBridge {

    public FabricDungeonClaimsAdapter() {
        DungeonClaimsIntegration.registerBridge(this);
        DungeonClaimsApi.addProtectionHook((player, level, pos, action, claim) ->
                DungeonClaimsIntegration.evaluateProtectionHook(
                        player,
                        level,
                        pos,
                        action == Action.CONTAINERS,
                        action == Action.INTERACT));
        ClaimEvents.BEFORE_CLAIM.register((player, dimension, chunk, team) -> {
            final var server = Balm.getHooks().getServer();
            return server == null || DungeonClaimsIntegration.shouldAllowClaimOnChunk(server, player, dimension, chunk);
        });
    }

    @Override
    public boolean isServerRunning() {
        return DungeonClaimsApi.isRunning();
    }

    @Override
    public boolean canPlace(ServerPlayer player, Level level, BlockPos pos) {
        return DungeonClaimsApi.can(player, level, pos, Action.PLACE);
    }

    @Override
    public boolean canBreak(ServerPlayer player, Level level, BlockPos pos) {
        return DungeonClaimsApi.can(player, level, pos, Action.BREAK);
    }

    @Override
    public boolean canInteract(ServerPlayer player, Level level, BlockPos pos) {
        return DungeonClaimsApi.can(player, level, pos, Action.INTERACT);
    }

    @Override
    public boolean canUseItems(ServerPlayer player, Level level, BlockPos pos) {
        return DungeonClaimsApi.can(player, level, pos, Action.ITEMS);
    }

    @Override
    public Optional<ClaimSnapshot> getClientClaimAt(ResourceKey<Level> dimension, BlockPos pos) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return Optional.empty();
        }
        return ClientHelper.claimAt(dimension, pos);
    }

    private static final class ClientHelper {
        private static Optional<ClaimSnapshot> claimAt(ResourceKey<Level> dimension, BlockPos pos) {
            if (!DungeonClaimsClientApi.serverHasDungeonClaims()) {
                return Optional.empty();
            }
            final var mc = Minecraft.getInstance();
            if (mc.level == null || !mc.level.dimension().equals(dimension)) {
                return Optional.empty();
            }
            return DungeonClaimsClientApi.claimAt(pos.getX() >> 4, pos.getZ() >> 4)
                    .map(info -> new ClaimSnapshot(
                            info.name(),
                            info.color(),
                            info.server(),
                            DungeonClaimsClientApi.isMine(info.team()),
                            DungeonClaimsClientApi.isAlly(info.team())));
        }
    }
}
