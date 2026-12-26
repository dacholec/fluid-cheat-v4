package fluid;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class ClientMenu extends Screen {
    private static final String[] TABS = {"All", "Cheaty", "HUD", "Gracz", "Widok", "Czat"};
    private static String tab = "All";
    private static final int W = 480, H = 238, BG = 0xF0262130, PANEL = 0xFF1A171F,
        SELECTED = 0xFF393041, ACCENT = 0xFFC7A6EA, TEXT = 0xFFEDE6F5, MUTED = 0xFF8E8499;

    private final Screen parent;

    public ClientMenu(Screen parent) { super(Component.literal("FLUID CLIENT")); this.parent = parent; }

    @Override public void onClose() { minecraft.setScreen(parent); }

    private final long opened = System.nanoTime();
    private long last = System.nanoTime();

    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; }
        return super.keyPressed(e);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int from = (a >>> s) & 255, to = (b >>> s) & 255;
            out |= (int) (from + (to - from) * t) << s;
        }
        return out;
    }

    @Override public boolean isPauseScreen() { return false; }

    // Rectangle with 3px rounded corners
    private void box(GuiGraphics g, int x, int y, int w, int h, int c) {
        g.fill(x + 3, y, x + w - 3, y + 1, c);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, c);
        g.fill(x, y + 3, x + w, y + h - 3, c);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, c);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, c);
    }

    private void text(GuiGraphics g, String s, int x, int y, int c) { g.drawString(font, s, x, y, c, false); }

    private final java.util.List<MenuScreen.Mod> all = new MenuScreen().mods;
    private final java.util.Map<String, float[]> anims = new java.util.HashMap<>();
    private float scroll, target, tabY = -1, tabTime = 1;

    private java.util.List<MenuScreen.Mod> shown() {
        return all.stream().filter(m -> tab.equals("All") || tab.equals(m.cat())).toList();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = (now - last) / 1e9f;
        float step = 1 - (float) Math.exp(-dt * 14);
        last = now;
        tabTime += dt;
        float open = Math.min(1, (now - opened) / 3e8f);
        int x = (width - W) / 2, y = (height - H) / 2 + (int) (24 * Math.pow(1 - open, 3));
        g.fill(0, 0, width, height, (int) (110 * open) << 24);
        box(g, x, y, W, H, BG);
        box(g, x + 6, y + 6, 92, H - 12, PANEL);
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("fluid", "icon.png"),
            x + 11, y + 11 + Math.round((float) Math.sin(now / 4e8) * 1.5f), 0, 0, 16, 16, 16, 16);
        text(g, "FLUID", x + 30, y + 16, mix(TEXT, ACCENT, (float) (Math.sin(now / 6e8) + 1) / 2));
        text(g, "Categories", x + 16, y + 36, ACCENT);
        float goal = java.util.Arrays.asList(TABS).indexOf(tab) * 20;
        tabY = tabY < 0 ? goal : tabY + (goal - tabY) * step;
        box(g, x + 10, y + 48 + Math.round(tabY), 84, 17, SELECTED);
        for (int i = 0; i < TABS.length; i++) text(g, TABS[i], x + 18, y + 53 + i * 20, TEXT);
        text(g, "Wygląd", x + 18, y + 183, ACCENT);
        text(g, "Edytuj HUD", x + 18, y + 203, ACCENT);
        box(g, x + 104, y + 6, W - 110, 24, PANEL);
        var list = shown();
        text(g, tab + " (" + list.size() + ")", x + 114, y + 14, TEXT);
        int max = Math.max(0, (list.size() + 2) / 3 * 28 - (H - 42));
        target = Math.max(0, Math.min(target, max));
        scroll += (target - scroll) * step;
        g.enableScissor(x + 104, y + 36, x + W - 6, y + H - 6);
        for (int i = 0; i < list.size(); i++) {
            MenuScreen.Mod m = list.get(i);
            float in = Math.max(0, Math.min(1, (tabTime - i * 0.025f) * 6));
            int cx = x + 104 + (i % 3) * 124 + (int) (30 * Math.pow(1 - in, 3));
            int cy = y + 36 + (i / 3) * 28 - Math.round(scroll);
            float[] an = anims.computeIfAbsent(m.name(), k -> new float[] {0, m.on() ? 1 : 0});
            boolean over = inside(mx, my, cx, cy, 121, 25) && inside(mx, my, x + 104, y + 36, W - 110, H - 42);
            an[0] += ((over ? 1 : 0) - an[0]) * step;
            an[1] += ((m.on() ? 1 : 0) - an[1]) * step;
            box(g, cx, cy, 121, 25, mix(PANEL, SELECTED, an[0]));
            g.fill(cx + 1, cy + 5, cx + 3, cy + 5 + Math.round(15 * an[1]), ACCENT);
            text(g, font.plainSubstrByWidth(m.name(), 86), cx + 6 + Math.round(2 * an[0]), cy + 9, mix(MUTED, TEXT, an[1]));
            box(g, cx + 95, cy + 7, 22, 10, mix(BG, ACCENT, an[1]));
            box(g, cx + 96 + Math.round(12 * an[1]), cy + 8, 8, 8, mix(MUTED, PANEL, an[1]));
        }
        g.disableScissor();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        target -= (float) sy * 28;
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < TABS.length; i++)
            if (inside(e.x(), e.y(), x + 10, y + 48 + i * 20, 84, 17)) {
                tab = TABS[i]; tabTime = 0; scroll = target = 0;
                return true;
            }
        if (inside(e.x(), e.y(), x + 10, y + 178, 84, 17)) { minecraft.setScreen(new LookScreen(this)); return true; }
        if (inside(e.x(), e.y(), x + 10, y + 198, 84, 17)) { minecraft.setScreen(new HudEditScreen()); return true; }
        if (inside(e.x(), e.y(), x + 104, y + 36, W - 110, H - 42)) {
            var list = shown();
            for (int i = 0; i < list.size(); i++)
                if (inside(e.x(), e.y(), x + 104 + (i % 3) * 124, y + 36 + (i / 3) * 28 - Math.round(scroll), 121, 25)) {
                    MenuScreen.flip(list.get(i));
                    return true;
                }
        }
        return super.mouseClicked(e, doubled);
    }
}
