package com.kindred.wbw;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WbwPlayerPrefs {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // uuid -> chat warnings enabled. absent means enabled, so only opt-outs are stored
    public Map<String, Boolean> chatWarnings = new ConcurrentHashMap<>();

    public boolean isEnabled(UUID player) {
        return chatWarnings.getOrDefault(player.toString(), true);
    }

    public void setEnabled(UUID player, boolean enabled) {
        if (enabled) {
            chatWarnings.remove(player.toString());
        } else {
            chatWarnings.put(player.toString(), false);
        }
    }

    public boolean toggle(UUID player) {
        boolean enabled = !isEnabled(player);
        setEnabled(player, enabled);
        return enabled;
    }

    public static WbwPlayerPrefs load(Path file) {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                WbwPlayerPrefs loaded = GSON.fromJson(reader, WbwPlayerPrefs.class);
                if (loaded != null) {
                    // gson hands back a plain LinkedHashMap, but the tick loop reads this
                    loaded.chatWarnings = loaded.chatWarnings == null
                            ? new ConcurrentHashMap<>()
                            : new ConcurrentHashMap<>(loaded.chatWarnings);
                    return loaded;
                }
            } catch (IOException e) {
                WbwMod.LOGGER.warn("Failed to read Border Warning player preferences, using defaults", e);
            }
        }
        return new WbwPlayerPrefs();
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            WbwMod.LOGGER.warn("Failed to save Border Warning player preferences", e);
        }
    }
}
