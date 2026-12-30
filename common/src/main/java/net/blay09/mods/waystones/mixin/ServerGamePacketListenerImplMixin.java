package net.blay09.mods.waystones.mixin;

import net.blay09.mods.waystones.block.WaystoneBlockBase;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Redirect(
            method = "handleUseItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"
            )
    )
    private boolean waystones$allowUsingWaystonesInSpawnProtection(ServerLevel level, Player player, BlockPos pos) {
        if (level.mayInteract(player, pos)) {
            return true;
        }
        return WaystonesConfig.getActive().dungeonIntegration.allowUsingWaystonesInSpawnProtection
                && level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos).getBlock() instanceof WaystoneBlockBase;
    }
}
