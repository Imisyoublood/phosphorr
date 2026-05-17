package dev.phosphorr;

import dev.phosphorr.command.PhosphorrCommand;
import dev.phosphorr.config.PhosphorrConfig;
import dev.phosphorr.hud.HudFlash;
import dev.phosphorr.input.KeybindManager;
import dev.phosphorr.module.ModuleRegistry;
import dev.phosphorr.module.impl.CritAssist;
import dev.phosphorr.module.impl.PunishCrit;
import dev.phosphorr.module.impl.SprintCue;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/**
 * Client entrypoint for Phosphorr.
 *
 * <p>Wires up:</p>
 * <ul>
 *     <li>config load/save</li>
 *     <li>module registry &amp; per-tick fan-out</li>
 *     <li>{@link AttackEntityCallback} hook used by both CritAssist (pre-hit veto)
 *         and the after-hit cue modules (PunishCrit + SprintCue)</li>
 *     <li>HUD overlay, keybinding manager, and {@code /phosphor} command</li>
 * </ul>
 */
public final class PhosphorrClient implements ClientModInitializer {

    private static PhosphorrConfig CONFIG;
    private static ModuleRegistry MODULES;
    private static CritAssist CRIT_ASSIST;
    private static KeybindManager KEYS;

    public static PhosphorrConfig config() { return CONFIG; }
    public static ModuleRegistry modules() { return MODULES; }
    public static KeybindManager keys()    { return KEYS; }

    @Override
    public void onInitializeClient() {
        CONFIG = PhosphorrConfig.load();
        MODULES = new ModuleRegistry();

        CRIT_ASSIST = new CritAssist();
        MODULES.register(CRIT_ASSIST);
        MODULES.register(new PunishCrit());
        MODULES.register(new SprintCue());

        KEYS = new KeybindManager();
        KEYS.register();
        KEYS.applyConfigKey();

        HudFlash.register();

        // Per-tick driver
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            KEYS.tick(mc);
            MODULES.tick(mc, CONFIG.enabled);
            HudFlash.tick();
        });

        // Attack hook — main hot-path. Runs only client-side because we early-out
        // on `!world.isClient`.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (!CONFIG.enabled) return ActionResult.PASS;

            // CritAssist may VETO the attack to slip in a jump first; the player's
            // next click then lands as a falling crit.
            if (CRIT_ASSIST.isEnabled() && CRIT_ASSIST.shouldVetoForJump(player, entity)) {
                CRIT_ASSIST.scheduleJump(player);
                return ActionResult.FAIL;
            }

            // Otherwise the attack will go through. Fan-out post-hit listeners
            // (PunishCrit tracker, SprintCue indicator).
            MODULES.fireLocalHit(MinecraftClient.getInstance(), entity, CONFIG.enabled);
            return ActionResult.PASS;
        });

        // /phosphor command tree
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                PhosphorrCommand.register(dispatcher));

        Phosphorr.LOG.info("{} initialized", Phosphorr.DISPLAY);
    }
}
