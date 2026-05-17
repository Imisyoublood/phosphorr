package dev.phosphorr.module.impl;

import dev.phosphorr.hud.HudFlash;
import dev.phosphorr.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;

/**
 * Crit-punish window detector.
 *
 * <p>After you land a hit, the victim gets knocked up by ~0.4 blocks (vanilla KB).
 * That gives a small window where they're airborne and falling — landing your
 * next hit during that window means it auto-crits AND continues the combo.</p>
 *
 * <p>This module simply <em>observes</em> the last victim and flashes a HUD
 * indicator + plays a soft cue when the punish window is "ripe": victim is
 * airborne, vertical velocity has just turned negative, and your own
 * attack cooldown is close to ready.</p>
 */
public final class PunishCrit extends Module {

    private LivingEntity victim;
    private int ticksSinceHit = 0;
    private boolean cuedThisWindow = false;

    public PunishCrit() {
        super("punishcrit");
    }

    @Override public boolean isEnabled() { return cfg().punishCrit; }
    @Override public void setEnabled(boolean v) { cfg().punishCrit = v; cfg().save(); }

    @Override
    public void onLocalHit(MinecraftClient mc, Entity hit) {
        if (hit instanceof LivingEntity le) {
            victim = le;
            ticksSinceHit = 0;
            cuedThisWindow = false;
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (victim == null || mc.player == null) return;

        ticksSinceHit++;
        if (ticksSinceHit > cfg().punishWindowTicks) {
            victim = null;
            return;
        }

        if (victim.isRemoved() || !victim.isAlive()) {
            victim = null;
            return;
        }

        // "Ripe" punish window: victim airborne, vertical velocity just turned
        // negative (apex of KB), our own swing is close to ready.
        boolean airborne = !victim.isOnGround();
        double vy = victim.getVelocity().y;
        float ourCooldown = mc.player.getAttackCooldownProgress(0.5f);

        boolean ripe = airborne && vy < 0.05 && vy > -0.4 && ourCooldown > 0.85f;
        if (ripe && !cuedThisWindow) {
            cuedThisWindow = true;
            HudFlash.flash("§e>> PUNISH CRIT", 14);
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 0.6f, 1.8f);
        }
    }
}
