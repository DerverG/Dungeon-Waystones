package net.blay09.mods.waystones.network.message;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.api.TeleportFlags;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.config.WaystonesConfigData;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystonePermissionManager;
import net.blay09.mods.waystones.tag.ModItemTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ServerboundMapTeleportWaystoneMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerboundMapTeleportWaystoneMessage> TYPE =
            new CustomPacketPayload.Type<>(Waystones.id("map_teleport"));

    private final UUID waystoneUid;

    public ServerboundMapTeleportWaystoneMessage(UUID waystoneUid) {
        this.waystoneUid = waystoneUid;
    }

    public static void encode(FriendlyByteBuf buf, ServerboundMapTeleportWaystoneMessage message) {
        buf.writeUUID(message.waystoneUid);
    }

    public static ServerboundMapTeleportWaystoneMessage decode(FriendlyByteBuf buf) {
        return new ServerboundMapTeleportWaystoneMessage(buf.readUUID());
    }

    public static void handle(final ServerPlayer player, ServerboundMapTeleportWaystoneMessage message) {
        final var config = WaystonesConfig.getActive();
        final var mode = config.dungeonIntegration.mapTeleportMode;
        if (!config.dungeonIntegration.enableDungeonMap || mode == WaystonesConfigData.MapTeleportMode.DISABLED) {
            player.displayClientMessage(Component.translatable("chat.waystones.map_teleport_disabled").withStyle(ChatFormatting.RED), true);
            return;
        }

        final var targetOpt = PlayerWaystoneManager.getTargetsForPlayer(player).stream()
                .filter(w -> w.getWaystoneUid().equals(message.waystoneUid))
                .findFirst();
        if (targetOpt.isEmpty()) {
            Waystones.logger.warn("{} tried to map-teleport to waystone {} that they don't have access to.",
                    player.getName().getString(),
                    message.waystoneUid);
            return;
        }

        final var waystone = targetOpt.get();
        if (waystone.getVisibility().isLegacy()) {
            player.displayClientMessage(Component.translatable("chat.waystones.legacy_visibility_reconfigure_other").withStyle(ChatFormatting.RED), true);
            return;
        }

        final boolean bypassItem = WaystonePermissionManager.isOp(player) || player.getAbilities().instabuild;
        boolean useInventoryButtonFlag = false;
        @Nullable ItemStack warpItem = null;
        if (mode == WaystonesConfigData.MapTeleportMode.INVENTORY_BUTTON_OR_ITEM && !bypassItem) {
            if (config.getInventoryButtonMode().isEnabled()) {
                useInventoryButtonFlag = true;
            } else {
                warpItem = findWarpItem(player);
                if (warpItem == null) {
                    player.displayClientMessage(Component.translatable("chat.waystones.map_teleport_requires_item").withStyle(ChatFormatting.RED), true);
                    return;
                }
            }
        }

        final boolean finalUseInventoryButtonFlag = useInventoryButtonFlag;
        final ItemStack finalWarpItem = warpItem != null ? warpItem : ItemStack.EMPTY;
        WaystonesAPI.createUncheckedDefaultTeleportContext(player, waystone, ctx -> {
                    if (finalUseInventoryButtonFlag) {
                        ctx.addFlag(TeleportFlags.INVENTORY_BUTTON);
                    }
                    if (!finalWarpItem.isEmpty()) {
                        ctx.setWarpItem(finalWarpItem);
                    }
                })
                .ifLeft(context -> WaystonesAPI.tryTeleportAsync(context)
                        .thenAccept(result -> result
                                .ifLeft(ignored -> consumeWarpItemAfterTeleport(player, finalWarpItem))
                                .ifRight(error -> player.displayClientMessage(error.getComponent().copy().withStyle(ChatFormatting.DARK_RED), true))))
                .ifRight(error -> player.displayClientMessage(error.getComponent().copy().withStyle(ChatFormatting.DARK_RED), true));
    }

    @Nullable
    private static ItemStack findWarpItem(ServerPlayer player) {
        final var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            final var stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(ModItemTags.WARP_STONES)) {
                return stack;
            }
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            final var stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(ModItemTags.WARP_SCROLLS)) {
                return stack;
            }
        }
        return null;
    }

    private static void consumeWarpItemAfterTeleport(ServerPlayer player, ItemStack warpItem) {
        if (warpItem.isEmpty() || player.getAbilities().instabuild) {
            return;
        }
        if (warpItem.is(ModItemTags.WARP_STONES)) {
            if (WaystonesConfig.getActive().teleports.enableDurability) {
                warpItem.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
        } else if (warpItem.is(ModItemTags.WARP_SCROLLS)) {
            warpItem.consume(1, player);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
