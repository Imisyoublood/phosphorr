package dev.phosphorr.mixin;

import dev.phosphorr.PhosphorrClient;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects an "auto-jump" press into the keyboard input as if the user had
 * tapped space themselves.
 *
 * <h2>Why this hook?</h2>
 * <p>Each client tick, vanilla calls {@code KeyboardInput.tick()} which builds
 * a fresh {@link PlayerInput} record from the current state of every movement
 * key (W/A/S/D, space, shift, ctrl) and stores it on the parent
 * {@code Input.playerInput} field.</p>
 *
 * <p>Immediately after that store (TAIL), the player's {@code tickMovement}
 * reads the record back out and feeds it into the standard physics +
 * {@code LivingEntity.jump()} path. So if we flip the {@code jump} component
 * to {@code true} <em>here</em>, vanilla does the rest:</p>
 * <ul>
 *   <li>Same Y-velocity bump a manual jump would apply.</li>
 *   <li>Same {@code PlayerMoveC2SPacket} flush with the new position.</li>
 *   <li>Same on-ground / fall-distance bookkeeping.</li>
 * </ul>
 *
 * <p>The end result is a packet stream that's bit-for-bit identical to a
 * player who pressed space. NoCheatPlus / Vulcan / Verus / Grim see only
 * legal jumps. We never write velocity, never send a custom packet, never
 * set fall distance — and that's deliberate.</p>
 */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {

    /**
     * After vanilla rebuilt the input record for this frame, swap in a copy
     * with {@code jump = true} if the engine asked for one.
     */
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void phosphorr$injectAutoJump(CallbackInfo ci) {
        if (PhosphorrClient.engine() == null) return;
        if (!PhosphorrClient.engine().consumeJumpRequest()) return;

        // Input.playerInput is a public field on the parent class.
        KeyboardInput self = (KeyboardInput) (Object) this;
        PlayerInput cur = self.playerInput;
        if (cur == null || cur.jump()) return;

        // PlayerInput component order:
        //   forward, backward, left, right, jump, sneak, sprint
        self.playerInput = new PlayerInput(
                cur.forward(), cur.backward(),
                cur.left(),    cur.right(),
                true,
                cur.sneak(),   cur.sprint()
        );
    }
}
