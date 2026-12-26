package fluid;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import org.lwjgl.glfw.GLFW;

public class Fluid implements ClientModInitializer {
    public static final boolean[] on = new boolean[38];
    private static final java.nio.file.Path CFG = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("fluid.txt");
    private final java.util.ArrayDeque<Long> clicks = new java.util.ArrayDeque<>();
    private boolean mouseWas;

    private static final long STARTED = System.currentTimeMillis();

    static void save() {
        StringBuilder b = new StringBuilder();
        for (boolean v : on) b.append(v ? '1' : '0');
        try { java.nio.file.Files.writeString(CFG, b); } catch (java.io.IOException ignored) {}
    }

    private static void load() {
        for (int i : new int[]{10, 15, 16, 17, 20, 21}) on[i] = true;
        try {
            String s = java.nio.file.Files.readString(CFG);
            for (int i = 0; i < Math.min(s.length(), on.length); i++) on[i] = s.charAt(i) == '1';
        } catch (java.io.IOException ignored) {}
    }

    private net.minecraft.client.gui.screens.Screen last;
    private boolean shiftWas, zooming;
    private int oldFov;

    private static boolean down(Minecraft mc, int key) {
        return GLFW.glfwGetKey(mc.getWindow().handle(), key) == GLFW.GLFW_PRESS;
    }

    @Override
    public void onInitializeClient() {
        new Cheats().init();
        load();
        Binds.load();
        Cfg.load();
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screens.ChatScreen)
                net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
                    .register((s, e) -> !(on[20] && Island.click(e.x(), e.y())));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen) mc.setScreen(new FluidTitle());
            boolean shift = down(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (shift && !shiftWas && !(mc.screen instanceof ClientMenu)) { mc.setScreen(new ClientMenu(mc.screen)); }
            shiftWas = shift;
            Binds.tick(mc);
            var sc = mc.screen;
            if (sc != last) {
                boolean options = sc != null && sc.getClass() == net.minecraft.client.gui.screens.options.OptionsScreen.class;
                boolean pause = sc != null && sc.getClass() == net.minecraft.client.gui.screens.PauseScreen.class
                    && ((net.minecraft.client.gui.screens.PauseScreen) sc).showsPauseMenu();
                if (GridScreen.original && (options || pause)) GridScreen.original = false;
                else if (options) mc.setScreen(new GridScreen(last, false));
                else if (pause) mc.setScreen(new GridScreen(null, true));
                last = mc.screen;
            }

            if (on[14] && mc.screen == null && mc.options.keyUp.isDown()) mc.options.keySprint.setDown(true);

            boolean want = on[15] && mc.screen == null && down(mc, GLFW.GLFW_KEY_C);
            if (want && !zooming) { oldFov = mc.options.fov().get(); mc.options.fov().set(30 + Cfg.v[15] * 10); }
            if (!want && zooming) mc.options.fov().set(oldFov);
            zooming = want;
        });

        Hud.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("fluid", "hud"), (g, delta) -> Hud.render(g));
    }
}
