package com.mrorangemist.gearscounter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GearsCounterConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("GearsCounter/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static GearsCounterConfig instance;

    public int defaultWindCharges = 128;
    public int defaultEnderPearls = 192;
    public boolean inventoryMode = false;
    public boolean hudBackground = true;
    public float hudScale = 1.0f;
    public float hudXPercent = 2.0f;
    public float hudYPercent = 30.0f;
    public int backgroundOpacity = 96;

    public static synchronized GearsCounterConfig get() {
        if (instance == null) {
            instance = loadFromDisk();
        }
        return instance;
    }

    private static GearsCounterConfig loadFromDisk() {
        Path path = configPath();
        if (Files.exists(path)) {
            try {
                GearsCounterConfig loaded = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), GearsCounterConfig.class);
                if (loaded != null) {
                    loaded.normalize();
                    return loaded;
                }
            } catch (IOException | RuntimeException exception) {
                LOGGER.warn("Could not read config, using defaults", exception);
            }
        }
        GearsCounterConfig created = new GearsCounterConfig();
        created.normalize();
        return created;
    }

    public synchronized void save() {
        normalize();
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            LOGGER.warn("Could not save config", exception);
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("gearscounter.json");
    }

    private void normalize() {
        defaultWindCharges = clamp(defaultWindCharges, 0, 100_000);
        defaultEnderPearls = clamp(defaultEnderPearls, 0, 100_000);
        hudScale = clamp(hudScale, 0.5f, 3.0f);
        hudXPercent = clamp(hudXPercent, 0.0f, 100.0f);
        hudYPercent = clamp(hudYPercent, 0.0f, 100.0f);
        backgroundOpacity = clamp(backgroundOpacity, 0, 255);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
