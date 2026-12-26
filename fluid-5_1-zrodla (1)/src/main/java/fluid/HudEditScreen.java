package fluid;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditScreen extends Screen {
    private int held = -1;
    private double offX, offY;

    public HudEditScreen() { super(Component.literal("Przesuwanie widżetów")); }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Gotowe"), b -> onClose()).bounds(width / 2 - 104, height - 52, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Resetuj"), b -> { Hud.pos.clear(); Hud.save(); }).bounds(width / 2 + 4, height - 52, 100, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        float s = Cfg.scale();
        for (int[] b : Hud.box.values())
            g.fill((int) (b[0] * s), (int) (b[1] * s), (int) ((b[0] + b[2]) * s), (int) ((b[1] + b[3]) * s), Cfg.tint(0x50));
        g.drawCenteredString(font, "Przeciągnij widżet myszką", width / 2, height - 66, 0xFFFFFFFF);
        super.render(g, mx, my, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double x = e.x() / Cfg.scale(), y = e.y() / Cfg.scale();
        for (var w : Hud.box.entrySet()) {
            int[] b = w.getValue();
            if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) {
                held = w.getKey();
                offX = x - b[0];
                offY = y - b[1];
                return true;
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (held < 0) return super.mouseDragged(e, dx, dy);
        Hud.pos.put(held, new int[]{(int) (e.x() / Cfg.scale() - offX), (int) (e.y() / Cfg.scale() - offY)});
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (held >= 0) { held = -1; Hud.save(); return true; }
        return super.mouseReleased(e);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
