package net.blay09.mods.waystones.network.message;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.compat.dungeon.DungeonClaimsIntegration;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.core.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class EditWaystoneMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<EditWaystoneMessage> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Waystones.MOD_ID,
            "edit_waystone"));

    private final UUID waystoneUid;
    private final String name;
    private final WaystoneVisibility visibility;

    public EditWaystoneMessage(UUID waystoneUid, String name, WaystoneVisibility visibility) {
        this.waystoneUid = waystoneUid;
        this.name = name;
        this.visibility = visibility;
    }

    public static void encode(FriendlyByteBuf buf, EditWaystoneMessage message) {
        buf.writeUUID(message.waystoneUid);
        buf.writeUtf(message.name);
        buf.writeEnum(message.visibility);
    }

    public static EditWaystoneMessage decode(FriendlyByteBuf buf) {
        final var waystoneUid = buf.readUUID();
        final var name = buf.readUtf(255);
        final var visibility = buf.readEnum(WaystoneVisibility.class);
        return new EditWaystoneMessage(waystoneUid, name, visibility);
    }

    public static void handle(ServerPlayer player, EditWaystoneMessage message) {
        final var waystone = new WaystoneProxy(player.server, message.waystoneUid);
        if (!waystone.isValid()) {
            Waystones.logger.warn("{} tried to edit an invalid waystone with id {}", player.getName().getString(), message.waystoneUid);
            return;
        }

        final var error = WaystonePermissionManager.mayEditWaystone(player, waystone);
        if (error.isPresent()) {
            return;
        }

        if (!DungeonClaimsIntegration.canInteractWithWaystone(player, player.level(), waystone.getPos(), waystone)) {
            player.displayClientMessage(Component.translatable("chat.waystones.claim_interact_denied").withStyle(ChatFormatting.RED), true);
            return;
        }

        final var visibility = message.visibility;
        if (visibility.isLegacy()) {
            Waystones.logger.warn("{} tried to save legacy visibility {} on waystone {}", player.getName().getString(), visibility, message.waystoneUid);
            return;
        }

        if (visibility == WaystoneVisibility.GLOBAL && !WaystonePermissionManager.mayManageGlobalWaystones(player)) {
            Waystones.logger.warn("{} tried to set GLOBAL visibility without OP permission", player.getName().getString());
            return;
        }

        final var visibilityOptions = WaystoneVisibilities.getVisibilityOptions(player, waystone);
        if (!visibilityOptions.contains(visibility) || !WaystonePermissionManager.isAllowedVisibility(player, visibility)) {
            Waystones.logger.warn("{} tried to edit a waystone with an invalid or disallowed visibility {}", player.getName().getString(), visibility);
            return;
        }

        if (!player.canInteractWithBlock(waystone.getPos(), 4f)) {
            return;
        }

        final var backingWaystone = (WaystoneImpl) waystone.getBackingWaystone();
        final var legalName = makeNameLegal(player.server, message.name);
        backingWaystone.setName(legalName);

        final var previousVisibility = backingWaystone.getVisibility();
        backingWaystone.setVisibility(visibility);
        WaystoneIndexManager.visibilityChanged(player.server, backingWaystone, previousVisibility);

        WaystoneManagerImpl.get(player.server).setDirty();
        WaystoneSyncManager.sendWaystoneUpdateToAll(player.server, backingWaystone);
        WaystoneSyncManager.sendVisibleWaystonesToAll(player.server);

        if (previousVisibility != visibility
                && visibility.isPartyShared()
                && WaystonesConfig.getActive().dungeonIntegration.notifyPartyOnShare) {
            DungeonPartyIntegration.getPartyId(player.getUUID()).ifPresent(partyId -> {
                final var key = visibility == WaystoneVisibility.PARTY_AND_ALLIES
                        ? "chat.waystones.party_shared_allies"
                        : "chat.waystones.party_shared";
                DungeonPartyIntegration.notifyParty(partyId, Component.translatable(key, player.getDisplayName(), backingWaystone.getEffectiveName()));
            });
        }
    }

    private static Component makeNameLegal(MinecraftServer server, String input) {
        if (input.trim().isEmpty()) {
            return Component.translatable("waystones.untitled_waystone");
        }
        final var inventoryButtonMode = WaystonesConfig.getActive().inventoryButton.inventoryButton;
        if (inventoryButtonMode.equals(input) && WaystoneManagerImpl.get(server).findWaystoneByName(input).isPresent()) {
            return Component.literal(input + "*");
        }

        return Component.literal(input);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
