package fluid;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;

/** Duży podgląd świata albo serwera z paskiem miniatur. */
public class BrowseScreen extends Screen {
    private record Item(String name, String sub, String info, FaviconTexture icon, boolean hasIcon, Runnable play) {}

    private final Screen parent;
    private final boolean servers;
    private final List<Item> items = new ArrayList<>();
    private CompletableFuture<List<LevelSummary>> worlds;
    private int sel;

    public BrowseScreen(Screen parent, boolean servers) {
        super(Component.literal(servers ? "Serwery" : "Światy"));
        this.parent = parent;
        this.servers = servers;
    }

    @Override
    protected void init() {
        clear();
        if (servers) {
            ServerList list = new ServerList(minecraft);
            list.load();
            for (int i = 0; i < list.size(); i++) {
                ServerData s = list.get(i);
                FaviconTexture icon = FaviconTexture.forServer(minecraft.getTextureManager(), s.ip);
                boolean ok = false;
                try {
                    if (s.getIconBytes() != null) { icon.upload(NativeImage.read(s.getIconBytes())); ok = true; }
                } catch (Exception ignored) {}
                items.add(new Item(s.name, s.ip, "Serwer wieloosobowy", icon, ok,
                    () -> ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(s.ip), s, false, null)));
            }
        } else {
            try {
                var source = minecraft.getLevelSource();
                worlds = source.loadLevelSummaries(source.findLevelCandidates());
            } catch (Exception e) { worlds = CompletableFuture.completedFuture(List.of()); }
        }
    }

    private void addWorlds(List<LevelSummary> found) {
        for (LevelSummary w : found.stream().sorted().toList()) {
            FaviconTexture icon = FaviconTexture.forWorld(minecraft.getTextureManager(), w.getLevelId());
            boolean ok = false;
            try (var in = Files.newInputStream(w.getIcon())) { icon.upload(NativeImage.read(in)); ok = true; }
            catch (Exception ignored) {}
            items.add(new Item(w.getLevelName(), w.getLevelId(),
                w.getGameMode().getName() + "  •  " + new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(w.getLastPlayed())), icon, ok,
                () -> minecraft.createWorldOpenFlows().openWorld(w.getLevelId(), () -> minecraft.setScreen(this))));
        }
    }

    private void clear() {
        for (Item i : items) i.icon.close();
        items.clear();
        sel = 0;
    }

    @Override
    public void removed() { clear(); worlds = null; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF05060A, 0xFF0C2436);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, String s) {
        MenuScreen.flat(g, x, y, w, 20, in(mx, my, x, y, w, 20) ? 0xFF25354A : 0xFF161C26);
        Txt.center(g, s, x + w / 2, y + 6, 0xFFFFFFFF);
    }

    private void icon(GuiGraphics g, Item it, int x, int y, int size) {
        if (it.hasIcon) g.blit(RenderPipelines.GUI_TEXTURED, it.icon.textureLocation(), x, y, 0f, 0f, size, size, 64, 64, 64, 64);
        else {
            MenuScreen.flat(g, x, y, size, size, 0xFF161C26);
            Drop.draw(g, x + size / 2, y + size / 2 - size / 4, size / 6);
        }
    }

    /** Lewa krawędź paska: do 7 miniatur plus przycisk "+". */
    private int first() { return Math.max(0, Math.min(sel - 3, items.size() - 7)); }
    private int stripX() { return width / 2 - (Math.min(7, items.size()) + 1) * 34 / 2; }

    private long shownAt;

    @Override
    public void added() { shownAt = System.currentTimeMillis(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        if (worlds != null && worlds.isDone()) {
            var done = worlds;
            worlds = null;
            if (!done.isCompletedExceptionally()) addWorlds(done.join());
        }
        button(g, mx, my, 10, 10, 60, "< Menu");
        int cx = width / 2, top = Math.max(12, height / 2 - 108);
        if (items.isEmpty()) {
            Txt.center(g, worlds != null ? "Wczytywanie..." : "Nic tu jeszcze nie ma. Kliknij +", cx, height / 2 - 20, 0xFFC4C6D2);
        } else {
            Item it = items.get(sel);
            icon(g, it, cx - 36, top, 72);
            g.pose().pushMatrix();
            g.pose().translate(cx, top + 88);
            g.pose().scale(2f, 2f);
            Txt.center(g, it.name, 0, -4, 0xFFFFFFFF);
            g.pose().popMatrix();
            Txt.center(g, it.sub, cx, top + 102, 0xFF6F7385);
            Txt.center(g, it.info, cx, top + 115, 0xFFC4C6D2);
            button(g, mx, my, cx - 40, top + 130, 80, servers ? "▶  Dołącz" : "▶  Graj");
        }
        int sx = stripX(), sy = top + 164, n = Math.min(7, items.size());
        for (int i = 0; i < n; i++) {
            int index = first() + i;
            if (index == sel) MenuScreen.flat(g, sx + i * 34, sy - 3, 34, 34, Cfg.accent());
            icon(g, items.get(index), sx + i * 34 + 3, sy, 28);
        }
        button(g, mx, my, sx + n * 34 + 4, sy + 4, 26, "+");
        Fx.fade(g, width, height, shownAt);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (in(mx, my, 10, 10, 60, 20)) { onClose(); return true; }
        int cx = width / 2, top = Math.max(12, height / 2 - 108), sx = stripX(), sy = top + 164, n = Math.min(7, items.size());
        if (!items.isEmpty() && in(mx, my, cx - 40, top + 130, 80, 20)) { items.get(sel).play.run(); return true; }
        for (int i = 0; i < n; i++)
            if (in(mx, my, sx + i * 34, sy - 3, 34, 34)) { sel = first() + i; return true; }
        if (in(mx, my, sx + n * 34 + 4, sy + 4, 26, 20)) {
            if (servers) minecraft.setScreen(new Add(this));
            else CreateWorldScreen.openFresh(minecraft, () -> minecraft.setScreen(this));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!items.isEmpty()) sel = Math.floorMod(sel - (int) Math.signum(dy), items.size());
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    private static class Add extends Screen {
        private final Screen parent;
        private EditBox name, ip;

        Add(Screen parent) { super(Component.literal("Dodaj serwer")); this.parent = parent; }

        @Override
        protected void init() {
            name = addRenderableWidget(new EditBox(font, width / 2 - 100, height / 2 - 30, 200, 20, Component.literal("Nazwa")));
            name.setHint(Component.literal("Nazwa"));
            ip = addRenderableWidget(new EditBox(font, width / 2 - 100, height / 2 - 6, 200, 20, Component.literal("Adres")));
            ip.setHint(Component.literal("Adres serwera"));
            addRenderableWidget(Button.builder(Component.literal("Dodaj"), b -> {
                if (ip.getValue().isBlank()) return;
                ServerList list = new ServerList(minecraft);
                list.load();
                list.add(new ServerData(name.getValue().isBlank() ? ip.getValue() : name.getValue(), ip.getValue().trim(), ServerData.Type.OTHER), false);
                list.save();
                onClose();
            }).bounds(width / 2 - 100, height / 2 + 22, 98, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Anuluj"), b -> onClose()).bounds(width / 2 + 2, height / 2 + 22, 98, 20).build());
        }

        @Override
        public void onClose() { minecraft.setScreen(parent); }
    }
}
