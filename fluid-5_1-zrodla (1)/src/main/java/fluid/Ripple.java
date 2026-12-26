package fluid;

import net.minecraft.client.gui.GuiGraphics;

/** Kręgi na wodzie po kliknięciu. */
public class Ripple {
    private static double x, y;
    private static long at;

    static void at(double px, double py) { x = px; y = py; at = System.currentTimeMillis(); }

    static void draw(GuiGraphics g) {
        float t = (System.currentTimeMillis() - at) / 450f;
        if (t >= 1) return;
        for (int ring = 0; ring < 2; ring++) {
            float p = t - ring * 0.18f;
            if (p <= 0) continue;
            double r = 4 + 22 * (1 - (1 - p) * (1 - p));
            int color = (int) ((1 - p) * 170) << 24 | Cfg.rgb();
            for (int i = 0; i < 48; i++) {
                int px = (int) Math.round(x + Math.cos(i * Math.PI / 24) * r);
                int py = (int) Math.round(y + Math.sin(i * Math.PI / 24) * r * 0.55);
                g.fill(px, py, px + 1, py + 1, color);
            }
        }
    }
}
