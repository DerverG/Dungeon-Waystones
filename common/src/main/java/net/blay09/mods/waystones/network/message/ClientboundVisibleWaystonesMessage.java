package net.blay09.mods.waystones.network.message;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.client.ClientVisibleWaystonesCache;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ClientboundVisibleWaystonesMessage implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClientboundVisibleWaystonesMessage> TYPE =
            new CustomPacketPayload.Type<>(Waystones.id("visible_waystones"));

    private final List<ClientVisibleWaystonesCache.VisibleWaystoneEntry> entries;

    public ClientboundVisibleWaystonesMessage(Collection<ClientVisibleWaystonesCache.VisibleWaystoneEntry> entries) {
        this.entries = List.copyOf(entries);
    }

    public static void encode(RegistryFriendlyByteBuf buf, ClientboundVisibleWaystonesMessage message) {
        buf.writeVarInt(message.entries.size());
        for (final var entry : message.entries) {
            buf.writeUUID(entry.waystoneUid());
            buf.writeResourceLocation(entry.waystoneType());
            ComponentSerialization.STREAM_CODEC.encode(buf, entry.name());
            buf.writeEnum(entry.visibility());
            buf.writeResourceLocation(entry.dimension().location());
            buf.writeBlockPos(entry.pos());
            buf.writeBoolean(entry.ownerUid() != null);
            if (entry.ownerUid() != null) {
                buf.writeUUID(entry.ownerUid());
            }
            buf.writeBoolean(entry.ownerName() != null);
            if (entry.ownerName() != null) {
                buf.writeUtf(entry.ownerName(), 64);
            }
            buf.writeBoolean(entry.activated());
            buf.writeBoolean(entry.sameParty());
            buf.writeBoolean(entry.allyParty());
        }
    }

    public static ClientboundVisibleWaystonesMessage decode(RegistryFriendlyByteBuf buf) {
        final int count = buf.readVarInt();
        final var entries = new ArrayList<ClientVisibleWaystonesCache.VisibleWaystoneEntry>(count);
        for (int i = 0; i < count; i++) {
            final var waystoneUid = buf.readUUID();
            final var waystoneType = buf.readResourceLocation();
            final var name = ComponentSerialization.STREAM_CODEC.decode(buf);
            final var visibility = buf.readEnum(WaystoneVisibility.class);
            final var dimension = ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation());
            final var pos = buf.readBlockPos();
            final var ownerUid = buf.readBoolean() ? buf.readUUID() : null;
            final var ownerName = buf.readBoolean() ? buf.readUtf(64) : null;
            final var activated = buf.readBoolean();
            final var sameParty = buf.readBoolean();
            final var allyParty = buf.readBoolean();
            entries.add(new ClientVisibleWaystonesCache.VisibleWaystoneEntry(
                    waystoneUid,
                    waystoneType,
                    name,
                    visibility,
                    dimension,
                    pos,
                    ownerUid,
                    ownerName,
                    activated,
                    sameParty,
                    allyParty));
        }
        return new ClientboundVisibleWaystonesMessage(entries);
    }

    public static void handle(Player player, ClientboundVisibleWaystonesMessage message) {
        ClientVisibleWaystonesCache.replaceAll(message.entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
