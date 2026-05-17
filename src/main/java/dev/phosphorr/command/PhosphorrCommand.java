package dev.phosphorr.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.phosphorr.PhosphorrClient;
import dev.phosphorr.config.AutoParkourConfig;
import dev.phosphorr.input.KeybindManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/**
 * {@code /autoparkour} command tree.
 *
 * <pre>
 * /autoparkour                    -- show status
 * /autoparkour on
 * /autoparkour off
 * /autoparkour toggle
 * /autoparkour bind &lt;key|none&gt;
 * /autoparkour rate &lt;jumps-per-second&gt;
 * /autoparkour gap &lt;blocks&gt;       -- maxGapDepth
 * /autoparkour rise &lt;blocks&gt;      -- maxRise
 * </pre>
 */
public final class PhosphorrCommand {

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("autoparkour")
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

                .then(literal("toggle").executes(ctx -> {
                    AutoParkourConfig cfg = PhosphorrClient.config();
                    cfg.enabled = !cfg.enabled;
                    cfg.save();
                    ctx.getSource().sendFeedback(Text.translatable(
                            cfg.enabled ? "phosphorr.toggle.on" : "phosphorr.toggle.off"));
                    return 1;
                }))

                .then(literal("bind")
                        .then(argument("key", StringArgumentType.word())
                                .executes(ctx -> {
                                    String key = StringArgumentType.getString(ctx, "key");
                                    int code = KeybindManager.parseKey(key);
                                    PhosphorrClient.keys().rebind(code);
                                    ctx.getSource().sendFeedback(code < 0
                                            ? Text.translatable("phosphorr.bind.cleared")
                                            : Text.translatable("phosphorr.bind.set",
                                                    KeybindManager.keyDisplay(code)));
                                    return 1;
                                })))

                .then(literal("rate")
                        .then(argument("jumps", IntegerArgumentType.integer(1, 20))
                                .executes(ctx -> {
                                    int v = IntegerArgumentType.getInteger(ctx, "jumps");
                                    PhosphorrClient.config().maxJumpsPerSecond = v;
                                    PhosphorrClient.config().save();
                                    ctx.getSource().sendFeedback(
                                            Text.literal("§b[Phosphorr] §fmax jumps/sec → §e" + v));
                                    return 1;
                                })))

                .then(literal("gap")
                        .then(argument("blocks", IntegerArgumentType.integer(0, 16))
                                .executes(ctx -> {
                                    int v = IntegerArgumentType.getInteger(ctx, "blocks");
                                    PhosphorrClient.config().maxGapDepth = v;
                                    PhosphorrClient.config().save();
                                    ctx.getSource().sendFeedback(
                                            Text.literal("§b[Phosphorr] §fmax gap depth → §e" + v));
                                    return 1;
                                })))

                .then(literal("rise")
                        .then(argument("blocks", IntegerArgumentType.integer(0, 2))
                                .executes(ctx -> {
                                    int v = IntegerArgumentType.getInteger(ctx, "blocks");
                                    PhosphorrClient.config().maxRise = v;
                                    PhosphorrClient.config().save();
                                    ctx.getSource().sendFeedback(
                                            Text.literal("§b[Phosphorr] §fmax rise → §e" + v));
                                    return 1;
                                })))
        );
    }

    private static void sendStatus(FabricClientCommandSource src) {
        AutoParkourConfig cfg = PhosphorrClient.config();
        src.sendFeedback(Text.translatable("phosphorr.status.header"));
        src.sendFeedback(Text.literal(" enabled:        " + (cfg.enabled ? "§aon" : "§coff")));
        src.sendFeedback(Text.literal(" require-W:      " + cfg.requireForwardInput));
        src.sendFeedback(Text.literal(" no-sneak:       " + cfg.blockedWhenSneaking));
        src.sendFeedback(Text.literal(" only-on-ground: " + cfg.onlyOnGround));
        src.sendFeedback(Text.literal(" max-rate:       §e" + cfg.maxJumpsPerSecond + "§f /s"));
        src.sendFeedback(Text.literal(" max-gap-depth:  §e" + cfg.maxGapDepth + "§f blocks"));
        src.sendFeedback(Text.literal(" max-rise:       §e" + cfg.maxRise + "§f blocks"));
        src.sendFeedback(Text.literal(" bind:           §e"
                + KeybindManager.keyDisplay(cfg.toggleKey)));
    }
}
