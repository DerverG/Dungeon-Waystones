package net.blay09.mods.waystones.compat.dungeon;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public interface DungeonMapClientBridge {
    void onVisibleWaystonesUpdated();

    default boolean openMap(ResourceKey<Level> dimension, double x, double z) {
        return false;
    }
}
