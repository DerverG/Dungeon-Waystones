package net.blay09.mods.waystones.handler;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.BreakBlockEvent;
import net.blay09.mods.balm.api.event.LivingDamageEvent;
import net.blay09.mods.balm.api.event.PlayerLoginEvent;
import net.blay09.mods.balm.api.event.UseBlockEvent;
import net.blay09.mods.balm.api.event.server.ServerStartedEvent;
import net.blay09.mods.waystones.api.event.WaystoneActivatedEvent;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.blay09.mods.waystones.block.WaystoneBlockBase;
import net.blay09.mods.waystones.block.entity.WaystoneBlockEntityBase;
import net.blay09.mods.waystones.compat.dungeon.DungeonClaimsIntegration;
import net.blay09.mods.waystones.core.FleetingMemorialManager;
import net.blay09.mods.waystones.core.InvalidWaystone;
import net.blay09.mods.waystones.core.WaystoneIndexManager;
import net.blay09.mods.waystones.core.WaystoneManagerImpl;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ModEventHandlers {
    public static void initialize() {
        EpitaphDeathHandler.register();
        Balm.getEvents().onEvent(PlayerLoginEvent.class, LoginHandler::onPlayerLogin);
        Balm.getEvents().onEvent(LivingDamageEvent.class, WarpDamageResetHandler::onDamage);
        Balm.getEvents().onEvent(WaystoneActivatedEvent.class, WaystoneActivationStatHandler::onWaystoneActivated);
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Complete.class, FleetingMemorialManager::handleTeleportComplete);
        Balm.getEvents().onEvent(UseBlockEvent.class, WaystoneDebugHandler::onWaystoneUsed);
        Balm.getEvents().onEvent(BreakBlockEvent.class, ModEventHandlers::onBreakBlock);
        Balm.getEvents().onEvent(ServerStartedEvent.class, event -> WaystoneIndexManager.rebuildIndex(event.getServer()));
    }

    private static void onBreakBlock(BreakBlockEvent event) {
        if (event.getLevel().isClientSide
                || !(event.getPlayer() instanceof ServerPlayer serverPlayer)
                || !(event.getState().getBlock() instanceof WaystoneBlockBase)) {
            return;
        }
        final var waystone = event.getBlockEntity() instanceof WaystoneBlockEntityBase be && be.getWaystone().isValid()
                ? be.getWaystone()
                : WaystoneManagerImpl.get(serverPlayer.server).getWaystoneAt(event.getLevel(), event.getPos()).orElse(InvalidWaystone.INSTANCE);
        if (DungeonClaimsIntegration.isNaturalWaystoneProtected(serverPlayer, event.getLevel(), event.getPos(), waystone)) {
            event.setCanceled(true);
            serverPlayer.displayClientMessage(Component.translatable("chat.waystones.cannot_break_natural_waystone").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!DungeonClaimsIntegration.canBreakWaystone(serverPlayer, event.getLevel(), event.getPos(), waystone)) {
            event.setCanceled(true);
            serverPlayer.displayClientMessage(Component.translatable("chat.waystones.cannot_break_waystone").withStyle(ChatFormatting.RED), true);
        }
    }
}
