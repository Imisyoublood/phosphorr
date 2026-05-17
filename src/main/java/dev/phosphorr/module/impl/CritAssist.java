package dev.phosphorr.module.impl;

import dev.phosphorr.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.ItemTags;

/**
 * Smart auto-crit. A vanilla critical hit requires the attacker to be
 * <ul>
 *   <li>airborne and moving downward,</li>
 *   <li>not on a ladder / vine / scaffold,</li>
 *   <li>not in water,</li>
 *   <li>not riding,</li>
 *   <li>not sprinting (sprint-attacks suppress crits in 1.16+),</li>
 *   <li>not under Blindness/Slow Falling.</li>
 * </ul>
 * When all conditions check out and the cooldown is full, we VETO the attack
 * for one tick, schedule a single jump, then let the player's next attack
 * (the auto-retry on hold or the next click) land mid-fall as a crit.
 */
public final class CritAssist extends Module {

    private int jumpHoldTicks = 0;
    private int sprintReleaseTicks = 0;
    private long lastVetoTick = -1L;

    public CritAssist() {
        super("critassist");
    }

    @Override public boolean isEnabled() { return cfg().critAssist; }
    @Override public void setEnabled(boolean v) { cfg().critAssist = v; cfg().save(); }

    /**
     * Decide whether the about-to-be-fired attack should be cancelled in favour of
     * a one-tick prep (jump + sprint release) so the next click lands as a crit.
     */
    public boolean shouldVetoForJump(PlayerEntity player, Entity target) {
        if (!(target instanceof LivingEntity)) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return false;

        // Avoid veto loops — only veto once per ~5 ticks.
        long now = mc.world == null ? 0 : mc.world.getTime();
        if (now - lastVetoTick < 5) return false;

        // Cooldown must be (essentially) full — partial-charge hits are never crits.
        if (mc.player.getAttackCooldownProgress(0.5f) < cfg().minCooldownForCrit) return false;

        // Already mid-jump going down? Then it's already a crit, don't interfere.
        if (!mc.player.isOnGround() && mc.player.getVelocity().y < 0.0) return false;

        // Disqualifying states for vanilla crits.
        if (mc.player.isTouchingWater()) return false;
        if (mc.player.isClimbing()) return false;
        if (mc.player.hasVehicle()) return false;
        if (mc.player.hasStatusEffect(StatusEffects.BLINDNESS)) return false;
        if (mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)) return false;

        // Reach sanity — don't try to crit-jump on something far away.
        if (mc.player.squaredDistanceTo(target) > cfg().maxCritReach * cfg().maxCritReach) return false;

        // Must be on the ground and have something sword-like / mace-like to bother.
        if (!mc.player.isOnGround()) return false;
        if (!isMeleeWeapon(mc.player)) return false;

        lastVetoTick = now;
        return true;
    }

    public void scheduleJump(PlayerEntity player) {
        // 2 ticks is enough for the player to leave the ground and start descending.
        jumpHoldTicks = 2;
        // Sprint-attack suppresses crits, so briefly drop sprint while we're prepping.
        sprintReleaseTicks = 2;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.options == null) return;

        if (jumpHoldTicks > 0) {
            // Hold the jump key for one tick — vanilla movement code will pick it up.
            mc.options.jumpKey.setPressed(true);
            jumpHoldTicks--;
            if (jumpHoldTicks == 0) {
                mc.options.jumpKey.setPressed(false);
            }
        }

        if (sprintReleaseTicks > 0) {
            // Force-stop sprinting so the upcoming hit isn't a sprint-attack
            // (which would convert the crit into a knockback hit).
            mc.player.setSprinting(false);
            sprintReleaseTicks--;
        }
    }

    private static boolean isMeleeWeapon(PlayerEntity p) {
        var stack = p.getMainHandStack();
        if (stack == null || stack.isEmpty()) return false;
        // Covers swords, axes, mace, trident — anything with a real melee profile.
        return stack.isIn(ItemTags.MELEE_WEAPON_ENCHANTABLE);
    }
}
