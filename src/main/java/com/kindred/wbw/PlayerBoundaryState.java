package com.kindred.wbw;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerBoundaryState {

    private static final Map<UUID, Boolean> WARNED = new ConcurrentHashMap<>();
    private PlayerBoundaryState() {}
    public static boolean isWarned(UUID player) {
        return WARNED.getOrDefault(player, false);
    }
    public static void setWarned(UUID player, boolean warned) {
        WARNED.put(player, warned);
    }
    public static void clear(UUID player) {
        WARNED.remove(player);
    }
}
