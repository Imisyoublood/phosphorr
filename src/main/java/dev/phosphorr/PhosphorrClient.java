package dev.phosphorr;

import dev.phosphorr.autoparkour.AutoParkour;
import dev.phosphorr.command.PhosphorrCommand;
import dev.phosphorr.config.AutoParkourConfig;
import dev.phosphorr.hud.HudFlash;
import dev.phosphorr.input.KeybindManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * Client entrypoint.
 *
 * <p>Wires together: config, the {@link AutoParkour} engine, keybind manager,
 * HUD overlay, and the {@code /autoparkour} command.</p>
 *
 * <p>The actual jump injection happens inside the Mixins under
 * {@code dev.phosphorr.mixin}; this class just owns lifecycle and state.</p>
 */
public final class PhosphorrClient implements ClientModInitializer {

    private static AutoParkourConfig CONFIG;
    private static AutoParkour ENGINE;
    private static KeybindManager KEYS;

    public static AutoParkourConfig config() { return CONFIG; }
    public static AutoParkour engine()       { return ENGINE; }
    public static KeybindManager keys()      { return KEYS;  }

    @Override
    public void onInitializeClient() {
        CONFIG = AutoParkourConfig.load();
        ENGINE = new AutoParkour();

        KEYS = new KeybindManager();
        KEYS.register();
        KEYS.applyConfigKey();

        HudFlash.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            KEYS.tick(mc);
            ENGINE.tick(mc, CONFIG);
            HudFlash.tick();
        });

        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registry) -> PhosphorrCommand.register(dispatcher));

        Phosphorr.LOG.info("{} AutoParkour initialized", Phosphorr.DISPLAY);
    }
}
