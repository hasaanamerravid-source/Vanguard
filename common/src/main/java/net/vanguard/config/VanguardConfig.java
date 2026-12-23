package net.vanguard.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.minecraft.client.Minecraft;
import net.vanguard.Vanguard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Plain JSON configuration stored at {@code config/vanguard.json}. The file is read once, on the
 * render thread, the first time an optimization needs a setting. The same fields back the Cloth
 * Config screen; whatever writes them, {@link #validate()} clamps everything back into range
 * before it is used or saved, and invalid or non-finite values fall back to their defaults.
 */
public final class VanguardConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static VanguardConfig instance;

    public boolean enabled = true;

    public boolean predictiveCulling = true;
    public double predictionStrength = 1.0;
    public double maxPredictionOffset = 6.0;

    public boolean occlusionCulling = true;
    public int occlusionBudget = 24;
    public int occlusionCacheMillis = 120;
    public double occlusionMinDistance = 4.0;
    public double occlusionMaxDistance = 96.0;

    public boolean blockEntityOcclusion = true;
    public int blockEntityOcclusionBudget = 32;
    /** Block entities farther than this many blocks are not rendered; 0 keeps vanilla behaviour. */
    public double blockEntityMaxDistance = 0.0;

    public boolean blockEntityLod = true;
    public int blockEntityRefreshFrames = 4;

    public boolean foveatedLod = true;
    public double lodNearDistance = 24.0;
    public double lodFarDistance = 64.0;
    public double lodFoveaRatio = 0.7;
    public int animationRefreshFrames = 4;

    /** Scales vanilla per-entity render distance down; 1.0 keeps vanilla behaviour. */
    public double entityRenderDistance = 1.0;
    /** Entities farther than this many blocks are not rendered; 0 keeps vanilla behaviour. */
    public double entityMaxDistance = 0.0;

    public boolean particleCulling = true;
    public double particleMinDistance = 12.0;
    public double particleFovRatio = 1.0;
    /** Particles farther than this many blocks are not spawned; 0 keeps vanilla behaviour. */
    public double particleMaxDistance = 0.0;

    public boolean debugLine = true;

    /**
     * Client-thread lazy initialization. Every caller is on the render thread,
     * so no synchronization is required.
     */
    public static VanguardConfig get() {
        VanguardConfig config = instance;
        if (config == null) {
            config = load();
            instance = config;
        }
        return config;
    }

    /** Re-reads the config file from disk, replacing the live instance. */
    public static void reload() {
        instance = load();
    }

    private static VanguardConfig load() {
        Path path = configPath();
        boolean writeBack = !Files.exists(path);
        VanguardConfig config = new VanguardConfig();

        if (!writeBack) {
            try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                VanguardConfig parsed = GSON.fromJson(reader, VanguardConfig.class);
                if (parsed != null) {
                    config = parsed;
                } else {
                    writeBack = true;
                }
            } catch (IOException | JsonParseException exception) {
                Vanguard.LOGGER.warn("Could not read {}; keeping a copy as {}.broken and using defaults",
                        path, path.getFileName(), exception);
                backupBroken(path);
                writeBack = true;
            }
        }

        config.validate();

        if (writeBack) {
            // Repair a missing, empty, or malformed file immediately so the next launch does not
            // repeat the same warning.
            config.save(path);
        }
        return config;
    }

    private static void backupBroken(Path path) {
        Path backup = path.resolveSibling(path.getFileName() + ".broken");
        try {
            Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            Vanguard.LOGGER.warn("Could not back up {} to {}", path, backup, exception);
        }
    }

    /** Clamps every field into range and persists this config to {@code config/vanguard.json}. */
    public void save() {
        validate();
        save(configPath());
    }

    /** Resets every field to its default value; does not write to disk. */
    public void resetToDefaults() {
        VanguardConfig defaults = new VanguardConfig();
        copyInto(defaults, this);
    }

    /** Copies every tunable from {@code source} into {@code target}. */
    public static void copyInto(VanguardConfig source, VanguardConfig target) {
        target.enabled = source.enabled;
        target.predictiveCulling = source.predictiveCulling;
        target.predictionStrength = source.predictionStrength;
        target.maxPredictionOffset = source.maxPredictionOffset;
        target.occlusionCulling = source.occlusionCulling;
        target.occlusionBudget = source.occlusionBudget;
        target.occlusionCacheMillis = source.occlusionCacheMillis;
        target.occlusionMinDistance = source.occlusionMinDistance;
        target.occlusionMaxDistance = source.occlusionMaxDistance;
        target.blockEntityOcclusion = source.blockEntityOcclusion;
        target.blockEntityOcclusionBudget = source.blockEntityOcclusionBudget;
        target.blockEntityMaxDistance = source.blockEntityMaxDistance;
        target.blockEntityLod = source.blockEntityLod;
        target.blockEntityRefreshFrames = source.blockEntityRefreshFrames;
        target.foveatedLod = source.foveatedLod;
        target.lodNearDistance = source.lodNearDistance;
        target.lodFarDistance = source.lodFarDistance;
        target.lodFoveaRatio = source.lodFoveaRatio;
        target.animationRefreshFrames = source.animationRefreshFrames;
        target.entityRenderDistance = source.entityRenderDistance;
        target.entityMaxDistance = source.entityMaxDistance;
        target.particleCulling = source.particleCulling;
        target.particleMinDistance = source.particleMinDistance;
        target.particleFovRatio = source.particleFovRatio;
        target.particleMaxDistance = source.particleMaxDistance;
        target.debugLine = source.debugLine;
    }

    /** Returns the on-disk location of the config file. */
    public static Path configPath() {
        Minecraft minecraft = Minecraft.getInstance();
        Path gameDirectory = minecraft == null ? Path.of(".") : minecraft.gameDirectory.toPath();
        return gameDirectory.resolve("config").resolve("vanguard.json");
    }

    /** Clamps every field into its documented range, repairing non-finite values to defaults. */
    public void validate() {
        predictionStrength = clamp(predictionStrength, 0.0, 4.0, 1.0);
        maxPredictionOffset = clamp(maxPredictionOffset, 0.0, 16.0, 6.0);

        occlusionBudget = clamp(occlusionBudget, 0, 128);
        occlusionCacheMillis = clamp(occlusionCacheMillis, 0, 2000);
        occlusionMinDistance = clamp(occlusionMinDistance, 0.0, 32.0, 4.0);
        occlusionMaxDistance = clamp(occlusionMaxDistance, 16.0, 256.0, 96.0);
        if (occlusionMaxDistance <= occlusionMinDistance) {
            occlusionMaxDistance = occlusionMinDistance + 1.0;
        }

        blockEntityOcclusionBudget = clamp(blockEntityOcclusionBudget, 0, 128);
        blockEntityMaxDistance = clamp(blockEntityMaxDistance, 0.0, 256.0, 0.0);
        blockEntityRefreshFrames = clamp(blockEntityRefreshFrames, 2, 20);

        lodNearDistance = clamp(lodNearDistance, 4.0, 128.0, 24.0);
        lodFarDistance = clamp(lodFarDistance, lodNearDistance, 256.0, 64.0);
        lodFoveaRatio = clamp(lodFoveaRatio, 0.1, 2.0, 0.7);
        animationRefreshFrames = clamp(animationRefreshFrames, 2, 20);

        entityRenderDistance = clamp(entityRenderDistance, 0.25, 1.0, 1.0);
        entityMaxDistance = clamp(entityMaxDistance, 0.0, 512.0, 0.0);

        particleMinDistance = clamp(particleMinDistance, 0.0, 64.0, 12.0);
        particleFovRatio = clamp(particleFovRatio, 0.1, 3.0, 1.0);
        particleMaxDistance = clamp(particleMaxDistance, 0.0, 256.0, 0.0);
    }

    private void save(Path path) {
        Path temporary = null;
        try {
            Path directory = path.getParent();
            Files.createDirectories(directory);
            // Write a complete sibling file first, then replace the config in one step. A crash or
            // full disk can no longer leave a half-written vanguard.json behind.
            temporary = Files.createTempFile(directory, "vanguard-", ".json.tmp");
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            temporary = null;
        } catch (IOException exception) {
            Vanguard.LOGGER.warn("Could not write {}", path, exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Best-effort cleanup of the temporary file.
                }
            }
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }
}
