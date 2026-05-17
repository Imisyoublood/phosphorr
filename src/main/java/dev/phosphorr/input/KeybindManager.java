package dev.phosphorr.input;

import dev.phosphorr.PhosphorrClient;
import dev.phosphorr.config.PhosphorrConfig;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Manages the master toggle keybind. The user can either:
 * <ul>
 *   <li>open Minecraft's Controls menu and rebind the entry registered here, or</li>
 *   <li>run {@code /phosphor bind <key>} which writes directly to config and
 *       re-applies the bind.</li>
 * </ul>
 */
public final class KeybindManager {

    private KeyBinding toggle;
    private boolean wasDown = false;

    public void register() {
        int initialKey = PhosphorrClient.config().toggleKey;
        if (initialKey < 0) initialKey = -1; // GLFW_KEY_UNKNOWN
        toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.phosphorr.toggle",
                InputUtil.Type.KEYSYM,
                initialKey,
                KeyBinding.Category.GAMEPLAY
        ));
    }

    /** Apply whatever key code is currently in config. */
    public void applyConfigKey() {
        if (toggle == null) return;
        int k = PhosphorrClient.config().toggleKey;
        if (k < 0) {
            toggle.setBoundKey(InputUtil.UNKNOWN_KEY);
        } else {
            // KeyInput record: (key, scancode, modifiers); MC handles the rest.
            toggle.setBoundKey(InputUtil.fromKeyCode(new KeyInput(k, 0, 0)));
        }
    }

    /** Set bind to a GLFW key code (-1 to unbind). */
    public void rebind(int glfwKey) {
        PhosphorrClient.config().toggleKey = glfwKey;
        PhosphorrClient.config().save();
        applyConfigKey();
    }

    /** Drive bind state — must be called every client tick. */
    public void tick(MinecraftClient mc) {
        if (toggle == null) return;
        boolean down = toggle.isPressed();
        if (down && !wasDown) {
            PhosphorrConfig cfg = PhosphorrClient.config();
            cfg.enabled = !cfg.enabled;
            cfg.save();
            if (mc.player != null) {
                mc.player.sendMessage(Text.translatable(
                        cfg.enabled ? "phosphorr.toggle.on" : "phosphorr.toggle.off"), true);
            }
        }
        wasDown = down;
    }

    /** Look up a GLFW key code by friendly name (e.g. "v", "rcontrol", "f6"). */
    public static int parseKey(String name) {
        if (name == null) return -1;
        String n = name.trim().toLowerCase();
        if (n.isEmpty() || n.equals("none") || n.equals("unbound")) return -1;

        if (n.length() == 1) {
            char c = Character.toUpperCase(n.charAt(0));
            if (c >= 'A' && c <= 'Z') return GLFW.GLFW_KEY_A + (c - 'A');
            if (c >= '0' && c <= '9') return GLFW.GLFW_KEY_0 + (c - '0');
        }

        if (n.matches("f\\d{1,2}")) {
            int idx = Integer.parseInt(n.substring(1));
            if (idx >= 1 && idx <= 25) return GLFW.GLFW_KEY_F1 + (idx - 1);
        }

        return switch (n) {
            case "space"   -> GLFW.GLFW_KEY_SPACE;
            case "tab"     -> GLFW.GLFW_KEY_TAB;
            case "enter"   -> GLFW.GLFW_KEY_ENTER;
            case "escape", "esc" -> GLFW.GLFW_KEY_ESCAPE;
            case "lshift", "leftshift"   -> GLFW.GLFW_KEY_LEFT_SHIFT;
            case "rshift", "rightshift"  -> GLFW.GLFW_KEY_RIGHT_SHIFT;
            case "lctrl",  "leftctrl",  "lcontrol", "leftcontrol"  -> GLFW.GLFW_KEY_LEFT_CONTROL;
            case "rctrl",  "rightctrl", "rcontrol", "rightcontrol" -> GLFW.GLFW_KEY_RIGHT_CONTROL;
            case "lalt", "leftalt"   -> GLFW.GLFW_KEY_LEFT_ALT;
            case "ralt", "rightalt"  -> GLFW.GLFW_KEY_RIGHT_ALT;
            case "minus", "-"        -> GLFW.GLFW_KEY_MINUS;
            case "equal", "equals", "=" -> GLFW.GLFW_KEY_EQUAL;
            case "comma", ","        -> GLFW.GLFW_KEY_COMMA;
            case "period", "dot", "." -> GLFW.GLFW_KEY_PERIOD;
            case "slash", "/"        -> GLFW.GLFW_KEY_SLASH;
            case "backslash", "\\"   -> GLFW.GLFW_KEY_BACKSLASH;
            case "semicolon", ";"    -> GLFW.GLFW_KEY_SEMICOLON;
            case "apostrophe", "'"   -> GLFW.GLFW_KEY_APOSTROPHE;
            case "lbracket", "["     -> GLFW.GLFW_KEY_LEFT_BRACKET;
            case "rbracket", "]"     -> GLFW.GLFW_KEY_RIGHT_BRACKET;
            case "grave", "tilde", "`" -> GLFW.GLFW_KEY_GRAVE_ACCENT;
            default -> -1;
        };
    }

    public static String keyDisplay(int code) {
        if (code < 0) return "NONE";
        return InputUtil.fromKeyCode(new KeyInput(code, 0, 0))
                .getLocalizedText().getString();
    }
}
