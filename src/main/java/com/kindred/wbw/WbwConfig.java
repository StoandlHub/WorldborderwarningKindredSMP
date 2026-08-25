package com.kindred.wbw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class WbwConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int DEFAULT_HALF_SIZE = 50; // init values

    public int minX = -DEFAULT_HALF_SIZE;
    public int maxX = DEFAULT_HALF_SIZE;
    public int minZ = -DEFAULT_HALF_SIZE;
    public int maxZ = DEFAULT_HALF_SIZE;

    public void resetToDefault() {
        minX = -DEFAULT_HALF_SIZE;
        maxX = DEFAULT_HALF_SIZE;
        minZ = -DEFAULT_HALF_SIZE;
        maxZ = DEFAULT_HALF_SIZE;
    }

    public void setSquare(int halfSize) {
        minX = -halfSize;
        maxX = halfSize;
        minZ = -halfSize;
        maxZ = halfSize;
    }

    public boolean isInside(double x, double z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public static WbwConfig load(Path file) {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                WbwConfig loaded = GSON.fromJson(reader, WbwConfig.class);
                if (loaded != null) {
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
