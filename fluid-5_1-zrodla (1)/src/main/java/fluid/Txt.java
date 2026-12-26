package fluid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Własne napisy FLUID (Inter); atlas dopasowany do skali GUI, więc ostre. */
public class Txt {
    private static final Identifier[] ATLAS = new Identifier[6];
    static {
        for (int i = 0; i < 6; i++) ATLAS[i] = Identifier.fromNamespaceAndPath("fluid", "textures/gui/font" + (i + 1) + ".png");
    }
    private static final String CHARS = " !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~ąćęłńóśźżĄĆĘŁŃÓŚŹŻ•⏮⏯⏭▶★☆✖⚙✎✥⌕▦▣☺◉✉✔";
    private static final float[] W = {2.37f,2.71f,4.40f,5.68f,5.75f,8.84f,5.81f,2.79f,3.28f,3.28f,4.63f,5.94f,2.70f,4.12f,2.70f,3.29f,5.75f,3.69f,5.48f,5.58f,5.84f,5.50f,5.61f,5.08f,5.60f,5.61f,2.70f,2.81f,5.94f,5.94f,5.94f,4.69f,8.74f,6.31f,5.84f,6.53f,6.42f,5.37f,5.25f,6.65f,6.63f,2.42f,5.12f,6.12f,5.03f,8.12f,6.73f,6.82f,5.71f,6.84f,5.77f,5.75f,5.81f,6.59f,6.31f,8.93f,6.24f,6.20f,5.70f,3.28f,3.29f,3.28f,4.24f,4.12f,3.00f,5.05f,5.50f,5.14f,5.50f,5.23f,3.38f,5.51f,5.35f,2.24f,2.24f,4.98f,2.24f,7.90f,5.35f,5.38f,5.50f,5.50f,3.44f,4.79f,3.03f,5.35f,5.11f,7.38f,4.96f,5.12f,4.98f,3.92f,3.08f,3.92f,5.94f,5.05f,5.14f,5.23f,2.24f,5.35f,5.38f,4.79f,4.98f,4.98f,6.31f,6.53f,5.37f,5.32f,6.73f,6.82f,5.75f,5.70f,5.70f,4.75f,5.10f,5.10f,5.10f,8.27f,9.30f,9.30f,7.12f,7.62f,7.12f,7.12f,5.10f,8.03f,8.03f,8.86f,7.42f,7.12f,7.12f};

    private static int index(char c) { int n = CHARS.indexOf(c); return n < 0 ? 0 : n; }

    static int width(String s) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += W[index(s.charAt(i))];
        return (int) Math.ceil(w);
    }

    static void draw(GuiGraphics g, String s, int x, int y, int color) {
        int k = Math.max(1, Math.min(6, (int) Minecraft.getInstance().getWindow().getGuiScale()));
        int c = 12 * k;
        g.pose().pushMatrix();
        g.pose().translate(x, y - 2);
        g.pose().scale(1f / k, 1f / k);
        float cx = 0;
        for (int i = 0; i < s.length(); i++) {
            int n = index(s.charAt(i));
            if (n > 0) g.blit(RenderPipelines.GUI_TEXTURED, ATLAS[k - 1], Math.round(cx) - k, 0, (float) (n % 16 * c), (float) (n / 16 * c), c, c, c, c, 16 * c, 9 * c, color);
            cx += W[n] * k;
        }
        g.pose().popMatrix();
    }

    static void center(GuiGraphics g, String s, int cx, int y, int color) { draw(g, s, cx - width(s) / 2, y, color); }
}
