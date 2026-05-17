package dev.phosphorr.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Central registry that fans out lifecycle callbacks to every module. */
public final class ModuleRegistry {

    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module m) {
        modules.put(m.id(), m);
    }

    public Module get(String id) {
        return modules.get(id);
    }

    public List<Module> all() {
        return new ArrayList<>(modules.values());
    }

    public void tick(MinecraftClient mc, boolean masterEnabled) {
        if (!masterEnabled) return;
        for (Module m : modules.values()) {
            if (m.isEnabled()) m.onTick(mc);
        }
    }

    public void fireLocalHit(MinecraftClient mc, Entity victim, boolean masterEnabled) {
        if (!masterEnabled) return;
        for (Module m : modules.values()) {
            if (m.isEnabled()) m.onLocalHit(mc, victim);
        }
    }
}
