package fluid.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zakrywa ekran Mojang; same prostokąty, bo tekstury moda mogą jeszcze nie być wczytane. */
@Mixin(LoadingOverlay.class)
public class LoadingMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void fluid$cover(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h, 0xFF000000, 0xFF0C2436);
        int big = Math.min(w, h) / 7;
        fluid.Drop.draw(g, w / 2, h / 2 - big * 3 / 2, big);
    }
}
