package fluid;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Wspólne tło: niebo, noc, czerń albo własny plik config/fluid-bg.png. */
public class Backdrop {
    private static final Identifier SKY = Identifier.fromNamespaceAndPath("fluid", "textures/gui/sky.png");
    private static final Identifier CUSTOM = Identifier.fromNamespaceAndPath("fluid", "custom_bg");
    private static boolean tried;
    private static int cw, ch;

    static void reload() { tried = false; cw = 0; }

    private static void cover(GuiGraphics g, Identifier id, int w, int h, int tw, int th) {
        float s = Math.max((float) w / tw, (float) h / th);
        int dw = (int) Math.ceil(tw * s), dh = (int) Math.ceil(th * s);
        g.blit(RenderPipelines.GUI_TEXTURED, id, (w - dw) / 2, (h - dh) / 2, 0f, 0f, dw, dh, dw, dh);
    }

    static void draw(GuiGraphics g, int w, int h) {
        int mode = Cfg.v[16];
        if (mode == 3 && !tried) {
            tried = true;
            try (var in = Files.newInputStream(FabricLoader.getInstance().getConfigDir().resolve("fluid-bg.png"))) {
                NativeImage img = NativeImage.read(in);
                cw = img.getWidth();
                ch = img.getHeight();
                Minecraft.getInstance().getTextureManager().register(CUSTOM, new DynamicTexture(() -> "fluid bg", img));
            } catch (Exception ignored) {}
        }
        if (mode == 0) cover(g, SKY, w, h, 1920, 1080);
        else if (mode == 3 && cw > 0) cover(g, CUSTOM, w, h, cw, ch);
        else if (mode >= 4) cover(g, Identifier.fromNamespaceAndPath("fluid", "textures/gui/" + new String[]{"aurora", "waves", "depth", "ice", "sunset", "peaks", "stars", "bubbles"}[mode - 4] + ".png"), w, h, 960, 540);
        else g.fillGradient(0, 0, w, h, mode == 2 ? 0xFF000000 : 0xFF05060A, mode == 2 ? 0xFF000000 : 0xFF0C2436);
        g.fill(0, 0, w, h, 0x40000000);
    }
}
