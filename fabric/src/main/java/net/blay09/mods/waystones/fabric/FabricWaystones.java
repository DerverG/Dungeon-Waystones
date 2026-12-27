package net.blay09.mods.waystones.fabric;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.EmptyLoadContext;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.compat.Compat;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.InvocationTargetException;

public class FabricWaystones implements ModInitializer {

    private static final Logger logger = LoggerFactory.getLogger(FabricWaystones.class);

    @Override
    public void onInitialize() {
        Balm.initialize(Waystones.MOD_ID, EmptyLoadContext.INSTANCE, Waystones::initialize);

        // TODO would be nice if we could use Balm.initializeIfLoaded here, but it might run too late at the moment)
        if (Balm.isModLoaded("repurposed_structures")) {
            try {
                Class.forName("net.blay09.mods.waystones.compat.RepurposedStructuresIntegration").getConstructor().newInstance();
            } catch (InstantiationException | IllegalAccessException | NoSuchMethodException | ClassNotFoundException | InvocationTargetException e) {
                logger.error("Failed to load Repurposed Structures integration", e);
            }
        }

        loadCompatIfPresent(Compat.DUNGEON_PARTY, "net.blay09.mods.waystones.fabric.compat.dungeon.FabricDungeonPartyAdapter");
        loadCompatIfPresent(Compat.DUNGEON_CLAIMS, "net.blay09.mods.waystones.fabric.compat.dungeon.FabricDungeonClaimsAdapter");
    }

    private static void loadCompatIfPresent(String modId, String className) {
        if (!Balm.isModLoaded(modId)) {
            return;
        }
        try {
            Class.forName(className).getDeclaredConstructor().newInstance();
        } catch (Throwable t) {
            logger.warn("Failed to load optional integration for '{}' ({}): {}", modId, className, t.toString());
        }
    }
}
