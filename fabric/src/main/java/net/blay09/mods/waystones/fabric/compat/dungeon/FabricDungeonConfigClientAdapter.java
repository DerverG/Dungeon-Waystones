package net.blay09.mods.waystones.fabric.compat.dungeon;

import com.frikinjay.dungeonconfig.api.ConfigEntry;
import com.frikinjay.dungeonconfig.api.DungeonConfig;
import com.frikinjay.dungeonconfig.client.ExternalConfigs;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.compat.dungeon.DungeonConfigIntegration;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.config.WaystonesConfigData;

import java.util.List;

public class FabricDungeonConfigClientAdapter {

    private static final String CATEGORY = "dungeon_integration";
    private static final String WORLD_GEN_CATEGORY = "world_gen";

    private final ConfigEntry<Integer> globalWaystoneOpLevel;
    private final ConfigEntry<Boolean> enableDungeonParty;
    private final ConfigEntry<Boolean> enableDungeonClaims;
    private final ConfigEntry<Boolean> enableDungeonMap;
    private final ConfigEntry<Boolean> enableDungeonMinimap;
    private final ConfigEntry<Boolean> enableDungeonConfigBridge;
    private final ConfigEntry<Boolean> notifyPartyOnShare;
    private final ConfigEntry<Boolean> protectGlobalWaystonesFromClaims;
    private final ConfigEntry<Boolean> allowUsingWaystonesInClaims;
    private final ConfigEntry<Boolean> allowUsingWaystonesInSpawnProtection;
    private final ConfigEntry<Boolean> showClaimInWaystoneList;
    private final ConfigEntry<Boolean> showWaystonesInWorldOnMap;
    private final ConfigEntry<WaystonesConfigData.MapTeleportMode> mapTeleportMode;
    private final ConfigEntry<Boolean> allowDimensionalTeleport;
    private final ConfigEntry<Boolean> preventBreakingNaturalWaystones;

    public FabricDungeonConfigClientAdapter() {
        final DungeonConfig.Backend backend = new DungeonConfig.Backend() {
            @Override
            public void reload(DungeonConfig cfg) {
                syncFromBalm();
            }

            @Override
            public boolean save(DungeonConfig cfg) {
                saveToBalm();
                return true;
            }

            @Override
            public String iconModId() {
                return Waystones.MOD_ID;
            }
        };

        final var config = DungeonConfig.external(Waystones.MOD_ID, "Dungeon Waystones", backend);

        globalWaystoneOpLevel = config.addInt("globalWaystoneOpLevel", CATEGORY, 2, 1, 4,
                "Minimum OP permission level required to create, edit, or manage GLOBAL (Everyone) waystones.");
        enableDungeonParty = config.addBoolean("enableDungeonParty", CATEGORY, true,
                "If enabled, PARTY and PARTY_AND_ALLIES visibility modes integrate with DungeonParty when installed.");
        enableDungeonClaims = config.addBoolean("enableDungeonClaims", CATEGORY, true,
                "If enabled, placement, breaking, interaction, and teleportation respect DungeonClaims rules when installed.");
        enableDungeonMap = config.addBoolean("enableDungeonMap", CATEGORY, true,
                "If enabled, visible waystones are exposed as markers on DungeonMap when installed.");
        enableDungeonMinimap = config.addBoolean("enableDungeonMinimap", CATEGORY, true,
                "If enabled, visible waystones are exposed as markers on DungeonMinimap when installed (without duplicating DungeonMap markers).");
        enableDungeonConfigBridge = config.addBoolean("enableDungeonConfigBridge", CATEGORY, true,
                "If enabled, exposes Waystones Dungeon integration settings to DungeonConfig when installed.");
        notifyPartyOnShare = config.addBoolean("notifyPartyOnShare", CATEGORY, true,
                "If enabled, notifies your DungeonParty chat when you share a waystone with PARTY or PARTY_AND_ALLIES.");
        protectGlobalWaystonesFromClaims = config.addBoolean("protectGlobalWaystonesFromClaims", CATEGORY, true,
                "If enabled, non-OP players cannot claim chunks containing a GLOBAL (Everyone) waystone.");
        allowUsingWaystonesInClaims = config.addBoolean("allowUsingWaystonesInClaims", CATEGORY, true,
                "If enabled, players can still activate and use waystones inside DungeonClaims even without claim interaction permission.")
                .withLabel("Allow Using Waystones in Claims")
                .synced();
        allowUsingWaystonesInSpawnProtection = config.addBoolean("allowUsingWaystonesInSpawnProtection", CATEGORY, true,
                "If enabled, players can still activate and use waystones inside vanilla Spawn Protection.")
                .withLabel("Allow Using Waystones in Spawn Protection")
                .synced();
        showClaimInWaystoneList = config.addBoolean("showClaimInWaystoneList", CATEGORY, false,
                "If enabled, shows the DungeonClaims owner name and color in the waystone selection tooltip.");
        showWaystonesInWorldOnMap = config.addBoolean("showWaystonesInWorldOnMap", CATEGORY, false,
                "If enabled, waystone markers supplied to DungeonMap/DungeonMinimap are also shown as in-world icons.");
        mapTeleportMode = config.add(new ConfigEntry<>(
                "mapTeleportMode",
                "Controls right-click teleportation from DungeonMap waystone markers: DISABLED, INVENTORY_BUTTON_OR_ITEM, or ALWAYS.",
                CATEGORY,
                WaystonesConfigData.MapTeleportMode.INVENTORY_BUTTON_OR_ITEM,
                WaystonesConfigData.MapTeleportMode.class));
        allowDimensionalTeleport = config.addBoolean("allowDimensionalTeleport", CATEGORY, true,
                "Set to false to block teleportation between different dimensions.");
        preventBreakingNaturalWaystones = config.addBoolean("preventBreakingNaturalWaystones", WORLD_GEN_CATEGORY, false,
                "Set to true to prevent non-OP players (permission level < 2, non-creative) from breaking or picking up naturally generated waystones (village, wilderness, or dungeon).")
                .withLabel("Prevent Breaking Natural Waystones")
                .withSection("Natural Waystones")
                .synced();

        syncFromBalm();

        ExternalConfigs.register(() ->
                WaystonesConfig.getActive().dungeonIntegration.enableDungeonConfigBridge
                        ? List.of(new ExternalConfigs.Entry(config, null))
                        : List.of());
        DungeonConfigIntegration.registerBridge(this::syncFromBalm);
    }

    private void syncFromBalm() {
        final var integration = WaystonesConfig.getActive().dungeonIntegration;
        globalWaystoneOpLevel.setLocalValueQuietly(integration.globalWaystoneOpLevel);
        enableDungeonParty.setLocalValueQuietly(integration.enableDungeonParty);
        enableDungeonClaims.setLocalValueQuietly(integration.enableDungeonClaims);
        enableDungeonMap.setLocalValueQuietly(integration.enableDungeonMap);
        enableDungeonMinimap.setLocalValueQuietly(integration.enableDungeonMinimap);
        enableDungeonConfigBridge.setLocalValueQuietly(integration.enableDungeonConfigBridge);
        notifyPartyOnShare.setLocalValueQuietly(integration.notifyPartyOnShare);
        protectGlobalWaystonesFromClaims.setLocalValueQuietly(integration.protectGlobalWaystonesFromClaims);
        allowUsingWaystonesInClaims.setLocalValueQuietly(integration.allowUsingWaystonesInClaims);
        allowUsingWaystonesInSpawnProtection.setLocalValueQuietly(integration.allowUsingWaystonesInSpawnProtection);
        showClaimInWaystoneList.setLocalValueQuietly(integration.showClaimInWaystoneList);
        showWaystonesInWorldOnMap.setLocalValueQuietly(integration.showWaystonesInWorldOnMap);
        mapTeleportMode.setLocalValueQuietly(integration.mapTeleportMode);
        allowDimensionalTeleport.setLocalValueQuietly(WaystonesConfig.getActive().teleports.allowDimensionalTeleport);
        preventBreakingNaturalWaystones.setLocalValueQuietly(WaystonesConfig.getActive().worldGen.preventBreakingNaturalWaystones);
    }

    private void saveToBalm() {
        Balm.getConfig().updateLocalConfig(WaystonesConfigData.class, data -> {
            final var integration = data.dungeonIntegration;
            integration.globalWaystoneOpLevel = globalWaystoneOpLevel.getLocalValue();
            integration.enableDungeonParty = enableDungeonParty.getLocalValue();
            integration.enableDungeonClaims = enableDungeonClaims.getLocalValue();
            integration.enableDungeonMap = enableDungeonMap.getLocalValue();
            integration.enableDungeonMinimap = enableDungeonMinimap.getLocalValue();
            integration.enableDungeonConfigBridge = enableDungeonConfigBridge.getLocalValue();
            integration.notifyPartyOnShare = notifyPartyOnShare.getLocalValue();
            integration.protectGlobalWaystonesFromClaims = protectGlobalWaystonesFromClaims.getLocalValue();
            integration.allowUsingWaystonesInClaims = allowUsingWaystonesInClaims.getLocalValue();
            integration.allowUsingWaystonesInSpawnProtection = allowUsingWaystonesInSpawnProtection.getLocalValue();
            integration.showClaimInWaystoneList = showClaimInWaystoneList.getLocalValue();
            integration.showWaystonesInWorldOnMap = showWaystonesInWorldOnMap.getLocalValue();
            integration.mapTeleportMode = mapTeleportMode.getLocalValue();
            data.teleports.allowDimensionalTeleport = allowDimensionalTeleport.getLocalValue();
            data.worldGen.preventBreakingNaturalWaystones = preventBreakingNaturalWaystones.getLocalValue();
        });
        Balm.getConfig().saveBackingConfig(WaystonesConfigData.class);
    }
}
