package dev.phosphorr.module;

import dev.phosphorr.PhosphorrClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

/**
 * Base contract for an in-game assist module. Subclasses hook into the lifecycle methods
 * they need; everything else is a no-op by default.
 */
public abstract class Module {

    private final String id;

    protected Module(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public abstract boolean isEnabled();
    public abstract void setEnabled(boolean v);

    /** Run every client tick while the master switch is on and this module is enabled. */
    public void onTick(MinecraftClient mc) {}

    /** Called the moment the local player lands a melee hit on {@code victim}. */
    public void onLocalHit(MinecraftClient mc, Entity victim) {}

    /** Convenience accessor — most modules need the live config. */
    protected static dev.phosphorr.config.PhosphorrConfig cfg() {
        return PhosphorrClient.config();
    }
}
