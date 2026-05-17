package dev.phosphorr.module.impl;

import dev.phosphorr.hud.HudFlash;
import dev.phosphorr.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.sound.SoundEvents;

/**
 * Sprint-reset CUE (no input automation).
 *
 * <p>If you land a hit while sprinting, the next sprint-attack will keep dealing
 * sprint-knockback only if you let go of W and re-press it before swinging again.
 * This module just shows a brief "W-TAP" prompt so you build muscle memory; it
 * never touches your inputs.</p>
 */
public final class SprintCue extends Module {

    public SprintCue() {
        super("sprintcue");
    }

    @Override public boolean isEnabled() { return cfg().sprintCue; }
    @Override public void setEnabled(boolean v) { cfg().sprintCue = v; cfg().save(); }

    @Override
    public void onLocalHit(MinecraftClient mc, Entity victim) {
        if (mc.player == null) return;
        if (!mc.player.isSprinting()) return;

        HudFlash.flash("§b<-- W-TAP", cfg().sprintCueTicks);
        mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.4f, 2.0f);
    }
}
