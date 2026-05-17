package dev.phosphorr.hud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Tiny on-screen flash used by the cue modules. Only one message at a time —
 * each new {@link #flash} replaces whatever was there.
 *
 * <p>Registered as a HUD element via Fabric's 1.21.6+ {@link HudElementRegistry}.</p>
 */
public final class HudFlash {

    private static final Identifier LAYER_ID = Identifier.of("phosphorr", "cue");

    private static String message = null;
    private static int ticksRemaining = 0;

    private HudFlash() {}

    /** Register the HUD element. Must be called from the client init. */
    public static void register() {
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.BOSS_BAR,
                LAYER_ID,
                HudFlash::render
        );
    }

    public static void flash(String text, int ticks) {
        message = text;
        ticksRemaining = ticks;
    }

    /** Drive countdown — call from a client tick listener. */
    public static void tick() {
        if (ticksRemaining > 0 && --ticksRemaining == 0) {
            message = null;
        }
    }

    private static void render(DrawContext ctx, RenderTickCounter t) {
        if (message == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();

        int textW = tr.getWidth(message);
        int x = (sw - textW) / 2;
        int y = sh - 60; // sit just above the hotbar

        ctx.fill(x - 4, y - 2, x + textW + 4, y + tr.fontHeight + 2, 0x80000000);
        ctx.drawTextWithShadow(tr, Text.literal(message), x, y, 0xFFFFFFFF);
    }
}
