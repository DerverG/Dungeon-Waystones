package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonparty.api.DungeonPartyApi;
import com.frikinjay.dungeonparty.api.PartyEvents;
import com.frikinjay.dungeonparty.api.PartyInfo;
import com.frikinjay.dungeonparty.api.client.DungeonPartyClientApi;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyBridge;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

public class FabricDungeonPartyAdapter implements DungeonPartyBridge {

    public FabricDungeonPartyAdapter() {
        DungeonPartyIntegration.registerBridge(this);
        PartyEvents.listen(new PartyEvents.Listener() {
            @Override
            public void created(PartyInfo party) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }

            @Override
            public void disbanded(PartyInfo party) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }

            @Override
            public void joined(PartyInfo party, UUID player) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }

            @Override
            public void left(PartyInfo party, UUID player, boolean kicked) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }

            @Override
            public void changed(PartyInfo party) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }

            @Override
            public void allied(PartyInfo party, UUID other, boolean allied) {
                DungeonPartyIntegration.onPartyTopologyChanged(Balm.getHooks().getServer());
            }
        });
    }

    @Override
    public boolean isServerRunning() {
        return DungeonPartyApi.isRunning();
    }

    @Override
    public Optional<UUID> getPartyId(UUID playerUid) {
        return DungeonPartyApi.partyOf(playerUid).map(PartyInfo::id);
    }

    @Override
    public Optional<String> getPartyName(UUID playerUid) {
        return DungeonPartyApi.partyOf(playerUid).map(PartyInfo::name);
    }

    @Override
    public boolean isSameParty(UUID firstPlayerUid, UUID secondPlayerUid) {
        return DungeonPartyApi.sameParty(firstPlayerUid, secondPlayerUid);
    }

    @Override
    public boolean areAllies(UUID firstPlayerUid, UUID secondPlayerUid) {
        return DungeonPartyApi.areAllies(firstPlayerUid, secondPlayerUid);
    }

    @Override
    public void notifyParty(UUID partyId, Component message) {
        DungeonPartyApi.tell(partyId, message);
    }

    @Override
    public boolean isClientAvailable() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && ClientHelper.isAvailable();
    }

    @Override
    public OptionalInt getClientPartyColor() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return OptionalInt.empty();
        }
        return ClientHelper.partyColor();
    }

    private static final class ClientHelper {
        private static boolean isAvailable() {
            return DungeonPartyClientApi.serverHasDungeonParty();
        }

        private static OptionalInt partyColor() {
            return DungeonPartyClientApi.inParty()
                    ? OptionalInt.of(0xFF000000 | DungeonPartyClientApi.partyColor())
                    : OptionalInt.empty();
        }
    }
}
