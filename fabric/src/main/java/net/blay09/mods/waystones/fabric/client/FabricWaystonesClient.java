package net.blay09.mods.waystones.fabric.client;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.EmptyLoadContext;
import net.blay09.mods.balm.api.client.BalmClient;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.client.WaystonesClient;
import net.blay09.mods.waystones.compat.Compat;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FabricWaystonesClient implements ClientModInitializer {

    private static final Logger logger = LoggerFactory.getLogger(FabricWaystonesClient.class);

    @Override
    public void onInitializeClient() {
        BalmClient.initializeMod(Waystones.MOD_ID, EmptyLoadContext.INSTANCE, WaystonesClient::initialize);

        final boolean hasDungeonMap = Balm.isModLoaded(Compat.DUNGEON_MAP);
        loadCompatIfPresent(Compat.DUNGEON_MAP, "net.blay09.mods.waystones.fabric.compat.dungeon.FabricDungeonMapClientAdapter");
        if (!hasDungeonMap) {
            loadCompatIfPresent(Compat.DUNGEON_MINIMAP, "net.blay09.mods.waystones.fabric.compat.dungeon.FabricDungeonMinimapClientAdapter");
        }
        loadCompatIfPresent(Compat.DUNGEON_CONFIG, "net.blay09.mods.waystones.fabric.compat.dungeon.FabricDungeonConfigClientAdapter");
    }

    private static void loadCompatIfPresent(String modId, String className) {
        if (!Balm.isModLoaded(modId)) {
            return;
        }
        try {
            Class.forName(className).getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            logger.warn("Failed to load optional client integration for '{}' ({}): {}", modId, className, t.toString());
        }
    }
}
