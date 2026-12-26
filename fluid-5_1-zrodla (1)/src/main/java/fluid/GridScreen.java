package fluid;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.*;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

/** Wyśrodkowany panel fluid: pauza albo ustawienia. */
public class GridScreen extends Screen {
    private record Tile(String name, Runnable run) {}

    /** true = pokaż jeden raz oryginalny ekran (przycisk "Więcej"). */
    static boolean original;
    private final Screen parent;
    private final boolean pause;
    private final List<Tile> tiles = new ArrayList<>();

    public GridScreen(Screen parent, boolean pause) {
        super(Component.literal(pause ? "Pauza" : "Ustawienia"));
        this.parent = parent;
        this.pause = pause;
    }

    private void go(Screen s) { minecraft.setScreen(s); }

    @Override
    protected void init() {
        tiles.clear();
        var o = minecraft.options;
        if (pause) {
            tiles.add(new Tile("Wróć do gry", this::onClose));
            tiles.add(new Tile("Ustawienia", () -> go(new GridScreen(this, false))));
            tiles.add(new Tile("Osiągnięcia", () -> go(new AdvancementsScreen(minecraft.player.connection.getAdvancements(), this))));
            tiles.add(new Tile("Statystyki", () -> go(new StatsScreen(this, minecraft.player.getStats()))));
            if (minecraft.hasSingleplayerServer()) tiles.add(new Tile("Otwórz w LAN", () -> go(new net.minecraft.client.gui.screens.ShareToLanScreen(this))));
            tiles.add(new Tile("Menu FLUID", () -> go(new ClientMenu(this))));
            tiles.add(new Tile("Więcej / Mody", () -> { original = true; go(new PauseScreen(true)); }));
            tiles.add(new Tile("Wyjdź", () -> PauseScreen.disconnectFromWorld(minecraft, ClientLevel.DEFAULT_QUIT_MESSAGE)));
        } else {
            tiles.add(new Tile("FOV: " + o.fov().get(), () -> { o.fov().set(o.fov().get() >= 110 ? 30 : o.fov().get() + 5); o.save(); rebuildWidgets(); }));
            tiles.add(new Tile("Grafika", () -> go(new VideoSettingsScreen(this, minecraft, o))));
            tiles.add(new Tile("Dźwięk", () -> go(new SoundOptionsScreen(this, o))));
            tiles.add(new Tile("Sterowanie", () -> go(new ControlsScreen(this, o))));
            tiles.add(new Tile("Język", () -> go(new LanguageSelectScreen(this, o, minecraft.getLanguageManager()))));
            tiles.add(new Tile("Czat", () -> go(new ChatOptionsScreen(this, o))));
            tiles.add(new Tile("Skórka", () -> go(new SkinCustomizationScreen(this, o))));
            tiles.add(new Tile("Dostępność", () -> go(new AccessibilityOptionsScreen(this, o))));
            tiles.add(new Tile("Paczki zasobów", () -> go(new PackSelectionScreen(minecraft.getResourcePackRepository(),
                r -> { o.updateResourcePacks(r); go(this); }, minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title")))));
            tiles.add(new Tile("Wygląd FLUID", () -> go(new LookScreen(this))));
            tiles.add(new Tile("Więcej", () -> { original = true; go(new OptionsScreen(this, o)); }));
            tiles.add(new Tile("Gotowe", this::onClose));
        }
    }

    private int top() { return height / 2 - (tiles.size() + 1) / 2 * 13; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        if (minecraft.level == null) Backdrop.draw(g, width, height);
        else g.fill(0, 0, width, height, 0x99000000);
        Drop.rain(g, width, height, Cfg.drops() / 4);
    }

    private boolean over(double mx, double my, int i) {
        int x = width / 2 - 154 + i % 2 * 156, y = top() + i / 2 * 26;
        return mx >= x && mx < x + 152 && my >= y && my < y + 22;
    }

    private long shownAt;

    @Override
    public void added() { shownAt = System.currentTimeMillis(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int y = top(), rows = (tiles.size() + 1) / 2;
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y - 22);
        g.pose().scale(2.5f, 2.5f);
        Txt.center(g, title.getString(), 0, -4, 0xFFFFFFFF);
        g.pose().popMatrix();
        for (int i = 0; i < tiles.size(); i++) {
            int x = width / 2 - 154 + i % 2 * 156, ty = y + i / 2 * 26;
            MenuScreen.round(g, x, ty, 152, 22, over(mx, my, i) ? 0x78253040 : 0x50253040);
            Txt.center(g, tiles.get(i).name, x + 76, ty + 7, over(mx, my, i) ? Cfg.accent() : 0xFFE8E9F0);
        }
        Fx.fade(g, width, height, shownAt);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        for (int i = 0; i < tiles.size(); i++)
            if (over(e.x(), e.y(), i)) { tiles.get(i).run.run(); return true; }
        return false;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return minecraft.level != null; }
}
