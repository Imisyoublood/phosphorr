package dev.phosphorr.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.phosphorr.Phosphorr;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent JSON config for the AutoParkour mod.
 *
 * <p>File: {@code <gameDir>/config/phosphorr.json}.</p>
 *
 * <p>All numeric thresholds are tuned to feel like a normal human player.
 * The defaults were picked to stay well inside vanilla physics so server-side
 * anti-cheats see only legal jumps.</p>
 */
public final class AutoParkourConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Master switch. */
    public boolean enabled = false;

    /** Only auto-jump while the forward key is held (server expects forward motion). */
    public boolean requireForwardInput = true;

    /**
     * Don't auto-jump while sneaking. Sneaking already prevents falling off
     * edges, so triggering then would look very robotic.
     */
    public boolean blockedWhenSneaking = true;

    /**
     * If true, never auto-jump while the player has any vertical velocity (in air,
     * on a slime block bouncing, riding a horse, etc.). Strongly recommended.
     */
    public boolean onlyOnGround = true;

    /**
     * Hard ceiling on jumps per second. Anti-cheats that count jump packets per
     * window will flag higher rates as "JumpFly". 4-5 is a comfortable maximum.
     */
    public int maxJumpsPerSecond = 5;

    /**
     * Look-ahead distance (blocks) when checking for an edge. Slightly larger
     * than the player's per-tick movement, smaller than 1 block.
     */
    public double lookAhead = 0.45;

    /**
     * Drop the auto-jump if the gap is deeper than this (blocks). Keeps you
     * from "stepping off into the void" the moment you walk forward.
     */
    public int maxGapDepth = 3;

    /**
     * Drop the auto-jump if the far ledge is more than this many blocks higher
     * than your feet. Vanilla single-jump can clear ~1.25 blocks; we cap at 1.
     */
    public int maxRise = 1;

    /** GLFW key code for the master toggle bind. -1 = unbound. */
    public int toggleKey = -1;

    /** HUD ticks for the "JUMP" cue overlay. */
    public int hudCueTicks = 4;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(Phosphorr.MOD_ID + ".json");
    }

    public static AutoParkourConfig load() {
        Path p = path();
        if (Files.exists(p)) {
            try {
                String json = Files.readString(p);
                AutoParkourConfig cfg = GSON.fromJson(json, AutoParkourConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                Phosphorr.LOG.warn("Failed to read config, using defaults", e);
            }
        }
        AutoParkourConfig fresh = new AutoParkourConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            Files.writeString(p, GSON.toJson(this));
        } catch (IOException e) {
            Phosphorr.LOG.warn("Failed to write config", e);
        }
    }
}
