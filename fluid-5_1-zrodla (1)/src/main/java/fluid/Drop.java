package fluid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Szklana kropla rysowana w fizycznych pikselach (gładkie krawędzie, bez "kwadratów"). */
public class Drop {
    public static void draw(GuiGraphics g, int cx, int top, int r) { glass(g, cx, top, r, 1f); }

    static void glass(GuiGraphics g, float cx, float top, float r, float alpha) {
        float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(cx, top);
        g.pose().scale(1f / s, 1f / s);
        double R = r * s, cy = R * 2;
        int rgb = Cfg.rgb();
        for (int y = 0; y < cy + R; y++) {
            double yy = y + 0.5;
            double half = yy < cy - R / 2
                ? yy / (cy - R / 2) * R * 0.866
                : Math.sqrt(Math.max(0, R * R - (yy - cy) * (yy - cy)));
            int h = (int) half;
            int body = (int) (alpha * (35 + 110 * yy / (cy + R)));
            int rim = Math.max(1, (int) (R / 9));
            g.fill(-h, y, h, y + 1, body << 24 | rgb);
            int soft = (int) (alpha * (half - h) * 180) << 24 | 0xE8F6FF;
            g.fill(-h - 1, y, -h, y + 1, soft);
            g.fill(h, y, h + 1, y + 1, soft);
            if (h > rim) {
                g.fill(-h, y, -h + rim, y + 1, (int) (alpha * 210) << 24 | 0xE8F6FF);
                g.fill(h - rim, y, h, y + 1, (int) (alpha * 110) << 24 | 0xE8F6FF);
            }
            double d = (yy - cy + R * 0.1) / (R * 0.45);
            if (Math.abs(d) < 1) {
                int x = (int) (-R * 0.52 + d * d * R * 0.18);
                g.fill(x, y, x + Math.max(1, (int) (R * 0.16 * (1 - d * d))), y + 1, (int) (alpha * 220) << 24 | 0xFFFFFF);
            }
        }
        g.pose().popMatrix();
    }

    public static void rain(GuiGraphics g, int w, int h, int n) {
        if (n <= 0 || h <= 0) return;
        double t = System.nanoTime() / 1.0e9;
        for (int i = 0; i < n; i++) {
            int layer = i % 3;
            double p = (t * (0.06 + layer * 0.025) + i * 0.618034) % 1.0;
            float fade = (float) Math.min(1, Math.min(p, 1 - p) * 6);
            if (fade < 0.03f) continue;
            float r = 3f + layer * 1.3f;
            glass(g, (i + 0.5f) * w / n, (float) (p * (h + 40) - 20), r, fade * (0.5f + layer * 0.25f));
        }
    }
}
