package fluid;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Klawisze i ulubione; linia: nazwa|klawisz|ulubiony. */
public class Binds {
    static final Map<String, Integer> keys = new HashMap<>();
    static final Set<String> fav = new HashSet<>();
    private static final Set<String> held = new HashSet<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fluid-binds.txt");

    static void tick(Minecraft mc) {
        for (var e : keys.entrySet()) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), e.getValue()) == GLFW.GLFW_PRESS;
            if (!down) held.remove(e.getKey());
            else if (held.add(e.getKey()) && mc.screen == null) MenuScreen.toggle(e.getKey());
        }
    }

    static void save() {
        var all = new HashSet<>(fav);
        all.addAll(keys.keySet());
        var lines = new ArrayList<String>();
        for (String n : all) lines.add(n + "|" + keys.getOrDefault(n, -1) + "|" + fav.contains(n));
        try { Files.write(FILE, lines); } catch (java.io.IOException ignored) {}
    }

    static void load() {
        try {
            for (String l : Files.readAllLines(FILE)) {
                String[] p = l.split("\\|");
                int k = Integer.parseInt(p[1]);
                if (k >= 0) keys.put(p[0], k);
                if (p[2].equals("true")) fav.add(p[0]);
            }
        } catch (Exception ignored) {}
    }
}
