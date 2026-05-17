package dev.phosphorr.autoparkour;

import dev.phosphorr.config.AutoParkourConfig;
import dev.phosphorr.hud.HudFlash;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Decides, every client tick, whether the player <em>should</em> jump on the
 * next input poll.
 *
 * <h2>How it stays "server-safe"</h2>
 * <ul>
 *   <li>We never touch player velocity, position, fall-distance or the network
 *       layer. We only flip a boolean — {@link #consumeJumpRequest()} — that the
 *       Mixin into {@code KeyboardInput.tick} reads to set
 *       {@link net.minecraft.util.PlayerInput#jump()}.</li>
 *   <li>That means the engine asks the game to jump exactly the way pressing
 *       space would: vanilla calls {@code LivingEntity.jump()}, vanilla packets
 *       are produced, and the server's anti-cheat sees a perfectly legal jump.</li>
 *   <li>We rate-limit ({@link AutoParkourConfig#maxJumpsPerSecond}) and gate on
 *       {@code onGround}, vertical velocity, sneak, vehicles and forward input
 *       so we never produce a jump in a frame the server would reject.</li>
 * </ul>
 *
 * <h2>Edge detection</h2>
 * <p>Cast a short ray (~0.45 blocks) from the player's feet along their facing
 * direction. If the column at the ray endpoint has air at foot height AND a
 * lower drop than {@link AutoParkourConfig#maxGapDepth}, AND the next ledge is
 * within reach, we request a jump.</p>
 */
public final class AutoParkour {

    /** Set true for one tick when the engine wants the next input poll to jump. */
    private final AtomicBoolean jumpRequested = new AtomicBoolean(false);

    /** Cooldown counter (ticks). */
    private int cooldownTicks = 0;

    /** When the engine last ran (used for jumps-per-second window). */
    private long jumpsWindowStart = 0L;
    private int  jumpsThisWindow  = 0;

    /** Public flag so commands/HUD can read whether the engine just fired. */
    private boolean lastDecisionWasJump = false;

    /**
     * Called by the {@code KeyboardInputMixin}; clears and returns whether a
     * jump was queued. We use a one-shot flag so a jump request that misses
     * its tick is dropped rather than queued indefinitely.
     */
    public boolean consumeJumpRequest() {
        return jumpRequested.compareAndSet(true, false);
    }

    public boolean isReady() {
        return cooldownTicks <= 0;
    }

    public void tick(MinecraftClient mc, AutoParkourConfig cfg) {
        if (cooldownTicks > 0) cooldownTicks--;

        if (!cfg.enabled) {
            jumpRequested.set(false);
            return;
        }
        if (mc == null || mc.player == null || mc.world == null || mc.currentScreen != null) {
            jumpRequested.set(false);
            return;
        }

        ClientPlayerEntity p = mc.player;

        // Hard gates — every one of these would also block a normal player's jump
        // server-side, so this list mirrors what NCP/vanilla checks.
        if (p.isSpectator() || p.getAbilities().flying)        return;
        if (p.hasVehicle())                                    return;
        if (p.isSwimming() || p.isTouchingWater() || p.isInLava()) return;
        if (p.isClimbing() || p.isGliding())                   return;
        if (cfg.blockedWhenSneaking && p.isSneaking())         return;
        if (cfg.onlyOnGround && !p.isOnGround())               return;
        if (Math.abs(p.getVelocity().y) > 0.08)                return;

        if (p.input == null || p.input.playerInput == null) return;
        if (cfg.requireForwardInput && !p.input.playerInput.forward()) return;

        // Rate limit — sliding 1-second window.
        long now = mc.world.getTime();
        if (now - jumpsWindowStart >= 20) {
            jumpsWindowStart = now;
            jumpsThisWindow = 0;
        }
        if (jumpsThisWindow >= cfg.maxJumpsPerSecond) return;

        if (cooldownTicks > 0) return;

        if (!shouldJump(p, mc.world, cfg)) {
            lastDecisionWasJump = false;
            return;
        }

        // Queue a jump for the next input frame.
        jumpRequested.set(true);
        cooldownTicks = 5;            // 0.25s — matches a normal player tap-to-jump rhythm.
        jumpsThisWindow++;
        lastDecisionWasJump = true;
        HudFlash.flash("JUMP", cfg.hudCueTicks);
    }

    /* ------------------------------------------------------------------- */
    /* Decision                                                            */
    /* ------------------------------------------------------------------- */

    /**
     * Edge / gap detector. Looks ~{@link AutoParkourConfig#lookAhead} blocks
     * forward of the player's feet and decides whether stepping off the
     * current block onto that target would be a jump-worthy move.
     */
    private static boolean shouldJump(ClientPlayerEntity p, World world, AutoParkourConfig cfg) {
        var pi = p.input.playerInput;

        float forward = pi.forward()  ?  1f : pi.backward() ? -1f : 0f;
        float strafe  = pi.left()     ?  1f : pi.right()    ? -1f : 0f;
        if (forward == 0f && strafe == 0f) return false;

        float yawRad = (float) Math.toRadians(p.getYaw());
        double sin = MathHelper.sin(yawRad);
        double cos = MathHelper.cos(yawRad);
        double dx = -forward * sin - strafe * cos;
        double dz =  forward * cos - strafe * sin;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0e-4) return false;
        dx /= len;
        dz /= len;

        Vec3d feet = new Vec3d(p.getX(), p.getY(), p.getZ());
        double ax = feet.x + dx * cfg.lookAhead;
        double az = feet.z + dz * cfg.lookAhead;
        BlockPos ahead = BlockPos.ofFloored(ax, feet.y, az);

        // (a) The block at foot height in front must be air-ish. Otherwise
        //     vanilla's step-up handles it (no jump needed).
        if (!isPassable(world, ahead)) return false;

        // (b) The block one below must be missing. If solid, we're on flat
        //     ground; no edge to clear.
        BlockPos belowAhead = ahead.down();
        if (isStandable(world, belowAhead)) return false;

        // (c) Find the target landing block. Drop until we hit standable ground
        //     or exceed maxGapDepth. The target's surface must be within maxRise
        //     of the player's feet so we can actually clear it.
        BlockPos cursor = belowAhead;
        for (int drop = 0; drop <= cfg.maxGapDepth; drop++) {
            if (isStandable(world, cursor)) {
                int rise = cursor.getY() + 1 - ahead.getY();
                if (rise > cfg.maxRise) return false;
                return true;
            }
            cursor = cursor.down();
        }

        // No reachable landing within budget — refuse to jump.
        return false;
    }

    /** True if {@code pos} has no collision (walkable through). */
    private static boolean isPassable(World w, BlockPos pos) {
        BlockState s = w.getBlockState(pos);
        return s.getCollisionShape(w, pos).isEmpty();
    }

    /** True if {@code pos} is solid enough to stand on. */
    private static boolean isStandable(World w, BlockPos pos) {
        BlockState s = w.getBlockState(pos);
        return !s.getCollisionShape(w, pos).isEmpty();
    }

    public boolean lastDecisionWasJump() { return lastDecisionWasJump; }
}
