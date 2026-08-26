package com.kindred.wbw;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerBoundaryState {

    // tracked per dimension, so a portal trip is not mistaken for a boundary crossing
    private record Key(UUID player, ResourceKey<Level> dimension) {}

    private static final Map<Key, Boolean> WARNED = new ConcurrentHashMap<>();
    private PlayerBoundaryState() {}
    public static boolean isWarned(UUID player, ResourceKey<Level> dimension) {
        return WARNED.getOrDefault(new Key(player, dimension), false);
    }
    public static void setWarned(UUID player, ResourceKey<Level> dimension, boolean warned) {
        WARNED.put(new Key(player, dimension), warned);
    }
    public static void clear(UUID player) {
        WARNED.keySet().removeIf(key -> key.player().equals(player));
    }
}
