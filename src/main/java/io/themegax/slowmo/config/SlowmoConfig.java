package io.themegax.slowmo.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.themegax.slowmo.SlowmoMain;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings stored in config/slowmo.json. Same options as the 1.19 version, which used CompleteConfig
 * (that library does not exist for 26.x).
 */
public final class SlowmoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SlowmoConfig instance = new SlowmoConfig();

    /** Permission level needed for /slowmo, /tps, /ticks and /tickrate (0-4). */
    public int permissionLevel = 2;
    /** Most client ticks run in one rendered frame (10-1000). */
    public int maxClientTicks = 100;
    /** Register the commands at all (needs a restart). */
    public boolean tickrateCommands = true;
    /** Change sound pitch with the world tickrate. */
    public boolean changeSound = true;
    /** Keep the pitch change between 0.2x and 5x. */
    public boolean doClampPitch = true;
    /** How strongly the tickrate bends the pitch, in percent (1-200). */
    public int pitchPercentage = 50;
    /** Desaturate the screen while the world runs slower than 20 TPS. */
    public boolean colorSaturation = true;
    /** How long pitch and color take to fade to a new tickrate, in milliseconds (1-10000). */
    public int fadeTimeMillis = 2000;
    /** Keep a player's own tickrate after death. */
    public boolean keepTickrateOnDeath = true;

    public static SlowmoConfig get() {
        return instance;
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(SlowmoMain.getModID() + ".json");
        SlowmoConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(reader, SlowmoConfig.class);
            } catch (Exception e) {
                SlowmoMain.getLogger().error("Could not read {}, using defaults", file, e);
            }
        }
        instance = loaded != null ? loaded : new SlowmoConfig();
        instance.clamp();

        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            SlowmoMain.getLogger().error("Could not write {}", file, e);
        }
    }

    private void clamp() {
        permissionLevel = Mth.clamp(permissionLevel, 0, 4);
        maxClientTicks = Mth.clamp(maxClientTicks, 10, 1000);
        pitchPercentage = Mth.clamp(pitchPercentage, 1, 200);
        fadeTimeMillis = Mth.clamp(fadeTimeMillis, 1, 10000);
    }

    public float getPitchPercentage() {
        return pitchPercentage / 100f;
    }
}
