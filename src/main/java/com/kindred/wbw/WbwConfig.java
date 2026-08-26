package com.kindred.wbw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class WbwConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int DEFAULT_HALF_SIZE = 50; // init values

    // one square per dimension, keyed by dimension id e.g. "minecraft:overworld"
    public Map<String, Bounds> dimensions = defaultDimensions();

    // legacy single-boundary config, folded into the overworld on load.
    // boxed so we can tell "absent" from 0; Gson drops nulls, so they vanish on the next save.
    public Integer minX;
    public Integer maxX;
    public Integer minZ;
    public Integer maxZ;

    public static class Bounds {

        public int minX = -DEFAULT_HALF_SIZE;
        public int maxX = DEFAULT_HALF_SIZE;
        public int minZ = -DEFAULT_HALF_SIZE;
        public int maxZ = DEFAULT_HALF_SIZE;

        public void setSquare(int halfSize) {
            minX = -halfSize;
            maxX = halfSize;
            minZ = -halfSize;
            maxZ = halfSize;
        }

        public boolean isInside(double x, double z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    private static Map<String, Bounds> defaultDimensions() {
        Map<String, Bounds> defaults = new LinkedHashMap<>();
        defaults.put(key(Level.OVERWORLD), new Bounds());
        defaults.put(key(Level.NETHER), new Bounds());
        defaults.put(key(Level.END), new Bounds());
        return defaults;
    }

    public static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }

    // null when the dimension has no boundary configured, so it is never warned about
    public Bounds boundsFor(ResourceKey<Level> dimension) {
        return dimensions == null ? null : dimensions.get(key(dimension));
    }

    // command path: editing an unconfigured dimension opts it in
    public Bounds getOrCreate(ResourceKey<Level> dimension) {
        if (dimensions == null) {
            dimensions = new LinkedHashMap<>();
        }
        return dimensions.computeIfAbsent(key(dimension), id -> new Bounds());
    }

    public static WbwConfig load(Path file) {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                WbwConfig loaded = GSON.fromJson(reader, WbwConfig.class);
                if (loaded != null) {
                    if (loaded.migrateLegacyBounds()) {
                        loaded.save(file);
                    }
                    return loaded;
                }
            } catch (IOException e) {
                WbwMod.LOGGER.warn("Failed to read Border Warning config, using default values", e);
            }
        }
        WbwConfig fresh = new WbwConfig();
        fresh.save(file);
        return fresh;
    }

    // pre-dimension configs stored one flat square, treat it as the overworld boundary
    private boolean migrateLegacyBounds() {
        if (dimensions == null) {
            dimensions = defaultDimensions();
        }
        if (minX == null && maxX == null && minZ == null && maxZ == null) {
            return false;
        }
        Bounds overworld = dimensions.computeIfAbsent(key(Level.OVERWORLD), id -> new Bounds());
        if (minX != null) overworld.minX = minX;
        if (maxX != null) overworld.maxX = maxX;
        if (minZ != null) overworld.minZ = minZ;
        if (maxZ != null) overworld.maxZ = maxZ;
        minX = maxX = minZ = maxZ = null;
        WbwMod.LOGGER.info("Moved legacy boundary into the {} entry", key(Level.OVERWORLD));
        return true;
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            WbwMod.LOGGER.warn("Failed to save Border Warning config", e);
        }
    }
}
