package net.blay09.mods.waystones.compat.dungeon;

import net.minecraft.network.chat.Component;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

public interface DungeonPartyBridge {
    boolean isServerRunning();

    Optional<UUID> getPartyId(UUID playerUid);

    Optional<String> getPartyName(UUID playerUid);

    boolean isSameParty(UUID firstPlayerUid, UUID secondPlayerUid);

    boolean areAllies(UUID firstPlayerUid, UUID secondPlayerUid);

    void notifyParty(UUID partyId, Component message);

    boolean isClientAvailable();

    OptionalInt getClientPartyColor();
}
