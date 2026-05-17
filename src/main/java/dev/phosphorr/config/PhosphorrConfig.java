package dev.phosphorr.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.phosphorr.Phosphorr;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent JSON config for Phosphorr.
 * Location: {@code <gameDir>/config/phosphorr.json}
 */
public final class PhosphorrConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Master switch. When false, every module is treated as disabled. */
    public boolean enabled = true;

    /** Smart crit assist — jumps right before sprint-reset hit when conditions are perfect. */
    public boolean critAssist = true;

    /** Visual + sound cue when a crit punish window is open on a knocked-back target. */
    public boolean punishCrit = true;

    /** Visual/sound cue prompting you to W-tap after a sprint-hit (no input automation). */
    public boolean sprintCue = true;

    /** GLFW key code for the master toggle bind. -1 = unbound. */
    public int toggleKey = -1;

    /* --- Tunables (sane defaults for 1.21+ post sprint-fix) --- */

    /** Cooldown ratio threshold below which we won't try to crit (fishing rod / weak hits). */
    public float minCooldownForCrit = 0.92f;

    /** Max horizontal distance (blocks) the target may be from us for crit-assist to trigger. */
    public double maxCritReach = 3.0;

    /** Ticks after we hit the target during which a punish-crit is "ripe" (target lifted by KB). */
    public int punishWindowTicks = 12;

    /** Ticks the SprintCue indicator stays on the HUD after a sprint-hit. */
    public int sprintCueTicks = 6;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(Phosphorr.MOD_ID + ".json");
    }

    public static PhosphorrConfig load() {
        Path p = path();
        if (Files.exists(p)) {
            try {
                String json = Files.readString(p);
                PhosphorrConfig cfg = GSON.fromJson(json, PhosphorrConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                Phosphorr.LOG.warn("Failed to read config, using defaults", e);
            }
        }
        PhosphorrConfig fresh = new PhosphorrConfig();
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
