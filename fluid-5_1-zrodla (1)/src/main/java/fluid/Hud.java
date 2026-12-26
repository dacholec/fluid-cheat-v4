package fluid;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class Hud {
    /** id -> {x, y} we współrzędnych HUD (przed skalą). */
    static final Map<Integer, int[]> pos = new HashMap<>();
    /** id -> {x, y, szer, wys} z ostatniej klatki, dla edytora. */
    static final Map<Integer, int[]> box = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fluid-pos.txt");
    private static final long STARTED = System.currentTimeMillis();
    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private static boolean mouseWas;

    static void load() {
        try {
            for (String line : Files.readAllLines(FILE)) {
                String[] p = line.split(" ");
                pos.put(Integer.parseInt(p[0]), new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2])});
            }
        } catch (Exception ignored) {}
    }

    static void save() {
        StringBuilder b = new StringBuilder();
        pos.forEach((k, v) -> b.append(k).append(' ').append(v[0]).append(' ').append(v[1]).append('\n'));
        try { Files.writeString(FILE, b); } catch (java.io.IOException ignored) {}
    }

    private static int count(net.minecraft.world.entity.player.Player p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var s = p.getInventory().getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    private static int height(int id, List<String> lines) { return id == 6 ? 40 : lines.size() * 12 + 7; }

    private static void key(GuiGraphics g, boolean down, String name, int x, int y) {
        MenuScreen.round(g, x, y, 20, 19, down ? Cfg.tint(0xD0) : Cfg.panel(0x0E1620));
        Txt.center(g, name, x + 10, y + 6, down ? 0xFF061018 : 0xFFFFFFFF);
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.screen instanceof MenuScreen || mc.options.hideGui) return;
        boolean[] on = Fluid.on;
        long now = System.currentTimeMillis();
        boolean click = GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (click && !mouseWas) clicks.add(now);
        mouseWas = click;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        if (on[20]) Island.render(g, mc);

        var w = new LinkedHashMap<Integer, List<String>>();
        if (on[0]) w.put(0, List.of("FPS " + mc.getFps()));
        if (on[1]) w.put(1, List.of(String.format("XYZ %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())));
        if (on[2]) w.put(2, List.of("Kierunek " + p.getDirection().getName()));
        if (on[3]) w.put(3, List.of(java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))));
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        if (on[4] && info != null) w.put(4, List.of("Ping " + info.getLatency() + " ms"));
        if (on[5]) w.put(5, List.of("CPS " + clicks.size()));
        if (on[6]) w.put(6, List.of((mc.options.keyUp.isDown() ? "[W]" : " W ") + (mc.options.keyLeft.isDown() ? "[A]" : " A ")
            + (mc.options.keyDown.isDown() ? "[S]" : " S ") + (mc.options.keyRight.isDown() ? "[D]" : " D ")));
        var item = p.getMainHandItem();
        if (on[7] && item.isDamageableItem()) w.put(7, List.of("Przedmiot " + (item.getMaxDamage() - item.getDamageValue())));
        if (on[8]) {
            var armor = new ArrayList<String>();
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var a = p.getItemBySlot(slot);
                if (a.isDamageableItem()) armor.add(a.getHoverName().getString() + " " + (a.getMaxDamage() - a.getDamageValue()));
            }
            if (!armor.isEmpty()) w.put(8, armor);
        }
        Runtime r = Runtime.getRuntime();
        if (on[9]) w.put(9, List.of("RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB"));
        if (on[11]) w.put(11, List.of("Dzień " + mc.level.getDayTime() / 24000));
        if (on[12]) w.put(12, List.of(String.format("%.1f bl/s", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20)));
        if (on[13]) w.put(13, List.of("Światło " + mc.level.getMaxLocalRawBrightness(p.blockPosition())));
        if (on[22]) { long m = (now - STARTED) / 60000; w.put(22, List.of("Sesja " + m / 60 + "h " + m % 60 + "min")); }
        if (on[23]) w.put(23, List.of("Totemy " + count(p, Items.TOTEM_OF_UNDYING)));
        if (on[24]) w.put(24, List.of("Strzały " + count(p, Items.ARROW)));
        if (on[26]) w.put(26, List.of("Biom " + mc.level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("?")));
        if (on[27]) { long t = (mc.level.getDayTime() + 6000) % 24000; w.put(27, List.of(String.format("W grze %02d:%02d", t / 1000, t % 1000 * 60 / 1000))); }
        if (on[28] && mc.getConnection() != null) w.put(28, List.of("Gracze " + mc.getConnection().getOnlinePlayers().size()));
        if (on[29]) w.put(29, List.of("W ręce " + item.getCount()));
        if (on[32]) w.put(32, List.of("Chunk " + (p.blockPosition().getX() >> 4) + " " + (p.blockPosition().getZ() >> 4)));
        if (on[33]) w.put(33, List.of("Data " + java.time.LocalDate.now()));
        if (on[34]) { int free = 0; for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++; w.put(34, List.of("Sloty " + free)); }
        if (on[35]) w.put(35, List.of("XP " + p.experienceLevel));
        if (on[36]) w.put(36, List.of("Zdrowie " + (int) Math.ceil(p.getHealth())));
        if (on[37]) w.put(37, List.of("Głód " + p.getFoodData().getFoodLevel()));
        if (on[30]) {
            var fx = new ArrayList<String>();
            for (var f : p.getActiveEffects()) fx.add(f.getEffect().value().getDisplayName().getString() + (f.getAmplifier() > 0 ? " " + (f.getAmplifier() + 1) : "") + (f.isInfiniteDuration() ? "" : " " + f.getDuration() / 20 + "s"));
            if (!fx.isEmpty()) w.put(30, fx);
        }
        if (on[31]) {
            var act = new ArrayList<String>();
            for (int i = 0; i < 30; i++) if (on[i] && i != 10 && i != 19 && i != 21) act.add(MenuScreen.OWN[i]);
            if (!act.isEmpty()) w.put(31, act);
        }
        if (on[25] && mc.screen == null) g.fill(g.guiWidth() / 2 - 1, g.guiHeight() / 2 - 1, g.guiWidth() / 2 + 1, g.guiHeight() / 2 + 1, Cfg.accent());

        float sc = Cfg.scale();
        int sw = (int) (g.guiWidth() / sc), sh = (int) (g.guiHeight() / sc);
        boolean right = Cfg.v[2] % 2 == 1;
        int total = 0;
        for (var e : w.entrySet()) total += height(e.getKey(), e.getValue()) + 4;
        int y = Cfg.v[2] >= 2 ? sh - total - 4 : 6;
        int color = on[18] ? 0xFF000000 | java.awt.Color.HSBtoRGB(now % 4000 / 4000f, 0.5f, 1f) : 0xFFFFFFFF;
        box.clear();
        g.pose().pushMatrix();
        g.pose().scale(sc, sc);
        for (var e : w.entrySet()) {
            int id = e.getKey();
            boolean labeled = Set.of(0, 1, 2, 4, 5, 9, 11, 13, 23, 24, 26, 28, 32, 33, 34, 35, 36, 37).contains(id);
            int bw = id == 6 ? 62 : 0;
            if (id != 6) {
                for (String s : e.getValue()) bw = Math.max(bw, Txt.width(s) + 30);
                bw = Math.max(bw, 84);
            }
            int bh = height(id, e.getValue());
            int[] at = pos.get(id);
            int x = at != null ? at[0] : right ? sw - bw - 4 : 4;
            int by = at != null ? at[1] : y;
            if (at == null) y += bh + 4;
            x = Math.max(0, Math.min(x, sw - bw));
            by = Math.max(0, Math.min(by, sh - bh));
            box.put(id, new int[]{x, by, bw, bh});
            if (id == 6) {
                key(g, mc.options.keyUp.isDown(), "W", x + 21, by);
                key(g, mc.options.keyLeft.isDown(), "A", x, by + 21);
                key(g, mc.options.keyDown.isDown(), "S", x + 21, by + 21);
                key(g, mc.options.keyRight.isDown(), "D", x + 42, by + 21);
                continue;
            }
            if (on[17]) {
                MenuScreen.round(g, x, by, bw, bh, Cfg.panel(0x0E1620));
                MenuScreen.flat(g, x + 4, by + 4, 9, bh - 8, Cfg.tint(0x38));
                g.fill(x + 8, by + bh / 2 - 1, x + 10, by + bh / 2 + 1, Cfg.accent());
            }
            for (int i = 0; i < e.getValue().size(); i++) {
                String s = e.getValue().get(i);
                int cut = labeled ? s.indexOf(' ') : -1;
                int ly = by + 5 + i * 12;
                if (cut < 0) Txt.draw(g, s, x + 18, ly, color);
                else {
                    // etykieta po lewej, wartość wyrównana do prawej
                    String value = s.substring(cut + 1);
                    Txt.draw(g, s.substring(0, cut), x + 18, ly, 0xFF93A6BD);
                    Txt.draw(g, value, x + bw - 7 - Txt.width(value), ly, color);
                }
            }
        }
        g.pose().popMatrix();
    }
}
