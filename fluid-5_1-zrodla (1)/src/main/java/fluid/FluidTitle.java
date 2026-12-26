package fluid;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class FluidTitle extends Screen {
    private final float[] hover = new float[10];
    private long start = System.currentTimeMillis();

    public FluidTitle() { super(Component.literal("Fluid")); }

    private static final net.minecraft.resources.Identifier MARK =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("fluid", "textures/gui/wordmark.png");
    private static boolean introDone;

    @Override
    public void added() { start = System.currentTimeMillis(); }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    /** Szklany napis z podpisem; alpha 0..1. */
    private void brand(GuiGraphics g, int cx, int y, int w, float alpha, boolean sign) {
        int a = (int) (alpha * 255);
        if (a < 8) return;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, MARK, cx - w / 2, y, 0f, 0f, w, w / 4, w, w / 4, w, w / 4, a << 24 | 0xFFFFFF);
        if (!sign) return;
        int sa = Math.max(8, (int) (alpha * 110));
        Txt.center(g, "daszekk!", cx, y + w / 4 - 4, sa << 24 | 0xE8F6FF);
    }

    /** Start gry: kropla z ekranu ładowania płynie do góry i rozpływa się w napis. */
    private boolean intro(GuiGraphics g) {
        if (introDone) return false;
        if (!Fluid.on[21]) { introDone = true; return false; }
        if (minecraft.getOverlay() != null) start = System.currentTimeMillis();
        float t = (System.currentTimeMillis() - start) / 1000f;
        if (t > 1.3f) { introDone = true; start = System.currentTimeMillis(); return false; }
        g.fillGradient(0, 0, width, height, 0xFF000000, 0xFF0C2436);
        float cover = ease((t - 0.9f) / 0.4f);
        if (cover > 0) {
            g.fill(0, 0, width, height, (int) (cover * 70) << 24 | 0x0C2436);
        }
        float move = ease(t / 0.7f);
        int big = Math.min(width, height) / 7;
        float from = height / 2f - big * 1.5f, to = height / 2f - 70;
        Drop.glass(g, width / 2f, from + (to - from) * move, big * (1 - 0.65f * move), 1f - ease((t - 0.45f) / 0.35f));
        brand(g, width / 2, height / 2 - 40, Math.min(280, width - 40), ease((t - 0.35f) / 0.5f), true);
        return true;
    }

    private int clockH() { return Math.max(44, Math.min(100, height / 5)); }
    private int extra() { return clockH() - 44; }
    private int top() {
        // blok: data, zegar, przyciski i karta Spotify (wysokość 176 + nadmiar zegara)
        return Math.max(40, (height - 176 - extra()) / 2);
    }

    /** Przyciski: 0 single, 1 multi, 2 serwer, 3-5 muzyka, 6 opcje, 7 wygląd, 8 wyjście. */
    private int[] rect(int i) {
        int cx = width / 2, y = top() + extra();
        return switch (i) {
            case 0 -> new int[]{cx - 114, y + 66, 110, 24};
            case 1 -> new int[]{cx + 4, y + 66, 110, 24};
            case 2 -> new int[]{-99, -99, 0, 0};
            case 3, 4, 5 -> new int[]{-99, -99, 0, 0};
            default -> new int[]{cx - 61 + (i - 6) * 32, height - 30, 26, 22};
        };
    }

    private static final net.minecraft.resources.Identifier DIGITS =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("fluid", "textures/gui/digits.png");

    /** Gładkie cyfry z tekstury. */
    private void clock(GuiGraphics g, String time, int cx, int y) {
        int ch = clockH(), cw = ch / 2, colon = ch * 3 / 11, x = cx - (4 * cw + colon) / 2;
        for (int i = 0; i < time.length(); i++) {
            int n = time.charAt(i) == ':' ? 10 : time.charAt(i) - '0';
            int w = n == 10 ? colon : cw;
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DIGITS, x - (cw - w) / 2, y,
                (float) (n * cw), 0f, cw, ch, cw, ch, cw * 11, ch, 0xFFFFFFFF);
            x += w;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        Backdrop.draw(g, width, height);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (intro(g)) return;
        float e = Fx.since(start, 0.35f);
        g.pose().pushMatrix();
        g.pose().translate(0f, (1 - e) * 8f);
        var now = LocalDateTime.now();
        int cx = width / 2, y = top();
        Txt.center(g, now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", new Locale("pl"))), cx, y, 0xFF8396A8);
        clock(g, now.format(DateTimeFormatter.ofPattern("HH:mm")), cx, y + 14);
        Spotify.card(g, cx - 110, y + 100 + extra(), mx, my);
        String[] text = {"Singleplayer", "Multiplayer", "", "⏮", "⏯", "⏭", "⚙", "✎", "✖", "R"};
        for (int i = 0; i < 10; i++) {
            if (i >= 2 && i <= 5) continue;
            int[] r = rect(i);
            hover[i] += ((inside(mx, my, r) ? 1 : 0) - hover[i]) * Math.min(1f, delta * 0.5f);
            MenuScreen.flat(g, r[0], r[1], r[2], r[3], (int) (150 + hover[i] * 80) << 24 | (i < 2 ? 0x1D232A : 0x12171C));
            int half = (int) (hover[i] * (r[2] / 2 - 6));
            if (half > 0) g.fill(r[0] + r[2] / 2 - half, r[1] + r[3] - 1, r[0] + r[2] / 2 + half, r[1] + r[3], Cfg.accent());
            Txt.center(g, text[i], r[0] + r[2] / 2, r[1] + (r[3] - 8) / 2, hover[i] > 0.5f ? Cfg.accent() : 0xFFF5F6F7);
        }
        g.pose().popMatrix();
        Txt.draw(g, "Tło: " + Cfg.label(16), 10, height - 14, 0xFF8396A8);

        String nick = minecraft.getUser().getName();
        int nw = Txt.width(nick) + 18;
        Drop.draw(g, width - nw - 2, 9, 4);
        Txt.draw(g, nick, width - nw + 8, 12, 0xFFF5F6F7);
        Drop.draw(g, 14, 8, 5);
        Txt.draw(g, "FLUID 4.3", 24, 12, 0xFFF5F6F7);
        Txt.draw(g, "daszekk!", width - Txt.width("daszekk!") - 8, height - 14, 0x80C8E8FF);
        Ripple.draw(g);
        Fx.fade(g, width, height, start);
    }

    private static boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent ev, boolean dbl) {
        Ripple.at(ev.x(), ev.y());
        if (!introDone) { introDone = true; start = System.currentTimeMillis(); return true; }
        if (Spotify.click(width / 2 - 110, top() + extra() + 100, ev.x(), ev.y())) return true;
        if (ev.x() < 90 && ev.y() > height - 20) { Cfg.cycle(16, 1); Backdrop.reload(); return true; }
        for (int i = 0; i < 10; i++) {
            if (!inside(ev.x(), ev.y(), rect(i))) continue;
            switch (i) {
                case 0 -> minecraft.setScreen(new BrowseScreen(this, false));
                case 1 -> minecraft.setScreen(new BrowseScreen(this, true));
                case 6 -> minecraft.setScreen(new OptionsScreen(this, minecraft.options));
                case 7 -> minecraft.setScreen(new LookScreen(this));
                case 9 -> minecraft.setScreen(new com.mojang.realmsclient.RealmsMainScreen(this));
                default -> minecraft.stop();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
