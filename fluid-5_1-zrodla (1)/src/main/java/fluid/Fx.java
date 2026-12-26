package fluid;

import net.minecraft.client.gui.GuiGraphics;

/** Wspólne krzywe i przejście między ekranami. */
public class Fx {
    static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    static float since(long from, float seconds) {
        return smooth((System.currentTimeMillis() - from) * Cfg.speed() / (seconds * 1000f));
    }

    /** Rozjaśnienie nowego ekranu; rysować na końcu render(). */
    static void fade(GuiGraphics g, int w, int h, long opened) {
        int a = (int) ((1 - since(opened, 0.18f)) * 255);
        if (a > 3) g.fill(0, 0, w, h, a << 24 | 0x050B12);
    }
}
