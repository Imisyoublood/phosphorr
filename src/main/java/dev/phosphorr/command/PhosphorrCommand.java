package dev.phosphorr.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.phosphorr.PhosphorrClient;
import dev.phosphorr.input.KeybindManager;
import dev.phosphorr.module.Module;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * {@code /phosphor} command tree.
 *
 * <pre>
 * /phosphor on
 * /phosphor off
 * /phosphor toggle &lt;module|all&gt;
 * /phosphor bind &lt;key|none&gt;
 * /phosphor status
 * </pre>
 *
 * <p>The shorthand {@code /phosphor on/off} flips the master switch.
 * Module names: {@code critassist}, {@code punishcrit}, {@code sprintcue}.</p>
 */
public final class PhosphorrCommand {

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("phosphor")
                .executes(ctx -> { sendStatus(ctx.getSource()); return 1; })

                .then(literal("on").executes(ctx -> {
                    PhosphorrClient.config().enabled = true;
                    PhosphorrClient.config().save();
                    ctx.getSource().sendFeedback(Text.translatable("phosphorr.toggle.on"));
                    return 1;
                }))

                .then(literal("off").executes(ctx -> {
                    PhosphorrClient.config().enabled = false;
                    PhosphorrClient.config().save();
                    ctx.getSource().sendFeedback(Text.translatable("phosphorr.toggle.off"));
                    return 1;
                }))

                .then(literal("toggle")
                        .then(argument("module", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "module");
                                    return runToggle(ctx.getSource(), name);
                                })))

                .then(literal("bind")
                        .then(argument("key", StringArgumentType.word())
                                .executes(ctx -> {
                                    String key = StringArgumentType.getString(ctx, "key");
                                    int code = KeybindManager.parseKey(key);
                                    PhosphorrClient.keys().rebind(code);
                                    if (code < 0) {
                                        ctx.getSource().sendFeedback(
                                                Text.translatable("phosphorr.bind.cleared"));
                                    } else {
                                        ctx.getSource().sendFeedback(
                                                Text.translatable("phosphorr.bind.set",
                                                        KeybindManager.keyDisplay(code)));
                                    }
                                    return 1;
                                })))

                .then(literal("status").executes(ctx -> { sendStatus(ctx.getSource()); return 1; }))
        );
    }

    private static int runToggle(FabricClientCommandSource src, String name) {
        var cfg = PhosphorrClient.config();
        if (name.equalsIgnoreCase("all")) {
            cfg.enabled = !cfg.enabled;
            cfg.save();
            src.sendFeedback(Text.translatable(cfg.enabled
                    ? "phosphorr.toggle.on" : "phosphorr.toggle.off"));
            return 1;
        }

        Module m = PhosphorrClient.modules().get(name.toLowerCase());
        if (m == null) {
            src.sendError(Text.literal("Unknown module: " + name));
            return 0;
        }
        m.setEnabled(!m.isEnabled());
        src.sendFeedback(Text.translatable(
                m.isEnabled() ? "phosphorr.module.on" : "phosphorr.module.off", m.id()));
        return 1;
    }

    private static void sendStatus(FabricClientCommandSource src) {
        var cfg = PhosphorrClient.config();
        src.sendFeedback(Text.translatable("phosphorr.status.header"));
        src.sendFeedback(Text.literal(" master: " + (cfg.enabled ? "§aon" : "§coff")));
        for (Module m : PhosphorrClient.modules().all()) {
            src.sendFeedback(Text.literal("  " + m.id() + ": "
                    + (m.isEnabled() ? "§aon" : "§coff")));
        }
        src.sendFeedback(Text.literal(" bind: §e"
                + KeybindManager.keyDisplay(cfg.toggleKey)));
    }
}
