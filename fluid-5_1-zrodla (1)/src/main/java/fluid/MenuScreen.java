package fluid;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    record Mod(String cat, String name, int own, OptionInstance<Boolean> van) {
        boolean on() { return van != null ? van.get() : own >= 0 ? Fluid.on[own] : Cheats.MODULES.get(-2 - own).on; }
    }

    private static final String[] CATS = {"Wszystkie", "HUD", "Gracz", "Widok", "Czat", "Ulubione", "Aktywne", "Cheaty"};
    static Screen back;
    private static int cat = 0;
    final List<Mod> mods = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private double scroll, target;
    private String query = "";
    private int x, y, w, h;
    private static final int SIDE = 108, ROW = 38;
    private static final String DESCS = "Licznik FPS=Klatki na sekundę;Koordynaty=Pozycja XYZ;Kierunek=Strona świata;Zegar=Aktualna godzina;Ping=Opóźnienie serwera;CPS=Kliknięcia na sekundę;Klawisze WASD=Wciśnięte klawisze;Trwałość przedmiotu=Stan narzędzia;Trwałość zbroi=Stan pancerza;Pamięć RAM=Zużycie pamięci;Spotify=Aktualny utwór;Dzień gry=Numer dnia;Prędkość=Bloki na sekundę;Poziom światła=Jasność w miejscu;Auto sprint=Biegnij bez klawisza;Zoom (C)=Przybliżenie pod C;Cień tekstu=Cień napisów HUD;Tło HUD=Tło pod napisami;Tęczowy kolor=Zmienne kolory;Dynamic Island=Wyspa u góry;Intro=Animacja startowa;Czas sesji=Jak długo grasz;Totemy=Liczba totemów;Strzały=Liczba strzał;Kropka celownika=Punkt na środku;Biom=Gdzie jesteś;Godzina w grze=Czas w świecie;Liczba graczy=Gracze na serwerze;Ilość w ręce=Rozmiar stosu;Efekty mikstur=Czas trwania efektów;Aktywne moduły=Lista włączonych;Chunk=Numer chunka;Data=Dzisiejsza data;Wolne sloty=Miejsce w ekwipunku;Poziom XP=Twoje doświadczenie;Zdrowie=Punkty życia;Głód=Poziom sytości";

    private static String desc(String name) {
        for (String d : DESCS.split(";")) if (d.startsWith(name + "=")) return d.substring(name.length() + 1);
        return "Ustawienie gry";
    }

    static final String[] OWN = "Licznik FPS,Koordynaty,Kierunek,Zegar,Ping,CPS,Klawisze WASD,Trwałość przedmiotu,Trwałość zbroi,Pamięć RAM,Spotify,Dzień gry,Prędkość,Poziom światła,Auto sprint,Zoom (C),Cień tekstu,Tło HUD,Tęczowy kolor,(róg HUD w Wygląd),Dynamic Island,Intro,Czas sesji,Totemy,Strzały,Kropka celownika,Biom,Godzina w grze,Liczba graczy,Ilość w ręce,Efekty mikstur,Aktywne moduły,Chunk,Data,Wolne sloty,Poziom XP,Zdrowie,Głód".split(",");
    private String binding;

    public MenuScreen() {
        super(Component.literal("fluid"));
        Options o = Minecraft.getInstance().options;
        String[] own = OWN;
        for (int i = 0; i < own.length; i++) if (i != 19 && i != 10) mods.add(new Mod(i == 14 ? "Gracz" : i == 15 ? "Widok" : "HUD", own[i], i, null));
        for (int i = 0; i < Cheats.MODULES.size(); i++) mods.add(new Mod("Cheaty", Cheats.MODULES.get(i).name, -2 - i, null));
        add("Gracz", "Auto skok", o.autoJump());
        add("Gracz", "Kucanie przełączane", o.toggleCrouch());
        add("Widok", "Kołysanie widoku", o.bobView());
        add("Widok", "Cienie mobów", o.entityShadows());
        add("Widok", "VSync", o.enableVsync());
        add("Widok", "Bez błysków piorunów", o.hideLightningFlash());
        add("Widok", "Ciemny ekran startowy", o.darkMojangStudiosBackground());
        add("Widok", "Ikona zapisu", o.showAutosaveIndicator());
        add("Widok", "Mniej danych F3", o.reducedDebugInfo());
        add("Gracz", "Sprint przełączany", o.toggleSprint());
        add("Gracz", "Surowy ruch myszy", o.rawMouseInput());
        add("Gracz", "Skokowe przewijanie", o.discreteMouseScroll());
        add("Gracz", "Tryb dotykowy", o.touchscreen());
        add("Widok", "Pełny ekran", o.fullscreen());
        add("Widok", "Czcionka unicode", o.forceUnicodeFont());
        add("Czat", "Powiadomienia Realms", o.realmsNotifications());
        add("Czat", "Widoczny na liście", o.allowServerListing());
        add("Czat", "Napisy dźwięków", o.showSubtitles());
        add("Czat", "Kolory czatu", o.chatColors());
        add("Czat", "Linki na czacie", o.chatLinks());
        add("Czat", "Tło tylko czatu", o.backgroundForChatOnly());
    }

    private void add(String c, String n, OptionInstance<Boolean> v) { mods.add(new Mod(c, n, -1, v)); }

    static void flip(Mod m) {
        if (m.own <= -2) { var c = Cheats.MODULES.get(-2 - m.own); c.on = !c.on; }
        else if (m.van == null) { Fluid.on[m.own] = !Fluid.on[m.own]; Fluid.save(); }
        else { m.van.set(!m.van.get()); Minecraft.getInstance().options.save(); }
    }

    @Override public void onClose() { minecraft.setScreen(back); }

    static void toggle(String name) {
        for (Mod m : new MenuScreen().mods) if (m.name.equals(name)) flip(m);
    }

    private List<Mod> shown() {
        String q = query.toLowerCase();
        return mods.stream().filter(m -> (cat == 0 || cat == 5 && Binds.fav.contains(m.name) || cat == 6 && m.on() || m.cat.equals(CATS[cat])) && m.name.toLowerCase().contains(q)).toList();
    }

    /** Szkło: cień, tafla z zaokrągleniem, jasna krawędź i połysk u góry. */
    static void round(GuiGraphics g, int x, int y, int w, int h, int c) {
        int r = Math.min(9, Math.min(w, h) / 2);
        slice(g, x - 1, y + 1, w + 2, h + 1, r + 1, 0x28000000, 0);
        slice(g, x, y, w, h, r, c, 0x50FFFFFF);
        g.fillGradient(x + r, y + 1, x + w - r, y + Math.max(2, h / 3), 0x22FFFFFF, 0x00FFFFFF);
    }

    private static void slice(GuiGraphics g, int x, int y, int w, int h, int r, int c, int edge) {
        for (int i = 0; i < r; i++) {
            int cut = (int) Math.round(r - Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x + cut, y + i, x + w - cut, y + i + 1, c);
            g.fill(x + cut, y + h - 1 - i, x + w - cut, y + h - i, c);
            if (edge == 0) continue;
            g.fill(x + cut, y + i, x + cut + 1, y + i + 1, edge);
            g.fill(x + w - cut - 1, y + i, x + w - cut, y + i + 1, edge);
        }
        g.fill(x, y + r, x + w, y + h - r, c);
        if (edge == 0) return;
        g.fill(x + r, y, x + w - r, y + 1, edge);
        g.fill(x, y + r, x + 1, y + h / 2, edge);
        g.fill(x + w - 1, y + r, x + w, y + h / 2, edge);
        g.fill(x, y + h / 2, x + 1, y + h - r, 0x20FFFFFF);
        g.fill(x + w - 1, y + h / 2, x + w, y + h - r, 0x20FFFFFF);
    }

    static void flat(GuiGraphics g, int x, int y, int w, int h, int c) {
        slice(g, x, y, w, h, Math.min(6, Math.min(w, h) / 2), c, 0);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Mod open;
    private float mark = -1;
    private final java.util.Map<String, Float> anim = new java.util.HashMap<>();
    private static final int CH = 34;

    @Override
    protected void init() {
        w = Math.min(560, width - 8);
        h = Math.min(300, height - 8);
        x = (width - w) / 2;
        y = (height - h) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    private int cols() { return w >= 480 ? 3 : 2; }
    private int cardW() { return (w - SIDE - 14 - (cols() - 1) * 4) / cols(); }
    private int px() { return x + w - 150; }

    private void text(GuiGraphics g, String s, int tx, int ty, int c) { Txt.draw(g, s, tx, ty, c); }

    private void toggleSwitch(GuiGraphics g, String name, boolean on, int sx, int sy, float delta) {
        float a = anim.getOrDefault(name, on ? 1f : 0f);
        a += ((on ? 1 : 0) - a) * Math.min(1f, delta * 0.6f);
        anim.put(name, a);
        flat(g, sx, sy, 18, 10, on ? Cfg.tint(0xFF) : 0xFF2A2E38);
        flat(g, sx + 2 + Math.round(a * 8), sy + 2, 6, 6, on ? 0xFF0B0C0F : 0xFF9AA0B0);
    }

    private String keyName(String name) {
        Integer k = Binds.keys.get(name);
        if (name.equals(binding)) return "...";
        return k == null ? "-" : com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) * Cfg.speed() / 220f);
        scroll += (target - scroll) * Math.min(1f, delta * 0.45f);
        g.pose().pushMatrix();
        g.pose().translate(0f, (float) Math.round(Math.pow(1 - t, 3) * 10));
        flat(g, x, y, w, h, 0xF212171C);
        g.fill(x + SIDE, y + 8, x + SIDE + 1, y + h - 8, 0xFF323C48);
        Drop.draw(g, x + 15, y + 9, 5);
        text(g, "FLUID", x + 26, y + 14, 0xFFF5F6F7);
        // podświetlenie płynnie przesuwa się na wybraną kategorię
        float want = y + 34 + cat * 17;
        mark = mark < 0 ? want : mark + (want - mark) * Math.min(1f, delta * 0.55f);
        flat(g, x + 6, Math.round(mark), SIDE - 12, 15, 0xFF242E38);
        for (int i = 0; i < CATS.length; i++) {
            if (i != cat && in(mx, my, x + 6, y + 34 + i * 17, SIDE - 12, 15)) flat(g, x + 6, y + 34 + i * 17, SIDE - 12, 15, 0x14FFFFFF);
            text(g, CATS[i], x + 13, y + 38 + i * 17, i == cat ? Cfg.accent() : 0xFFD5DADD);
        }
        g.fill(x + 12, y + 170, x + SIDE - 12, y + 171, 0xFF323C48);
        item(g, mx, my, y + 182, "Motywy", false);
        item(g, mx, my, y + 199, "Przesuń HUD", false);
        text(g, Minecraft.getInstance().getUser().getName(), x + 13, y + h - 18, 0xFF8396A8);

        int gx = x + SIDE + 6, cw = cardW();
        text(g, CATS[cat], gx + 4, y + 13, 0xFFF5F6F7);
        flat(g, gx + 80, y + 8, w - SIDE - 92, 18, 0xFF1D232A);
        text(g, query.isEmpty() ? "⌕  Szukaj..." : query + "_", gx + 88, y + 13, 0xFF8396A8);
        List<Mod> list = shown();
        g.enableScissor(gx, y + 33, x + w - 4, y + h - 5);
        for (int i = 0; i < list.size(); i++) {
            Mod m = list.get(i);
            int cx = gx + i % cols() * (cw + 4), cy = y + 33 + i / cols() * (CH + 4) - (int) scroll;
            if (cy > y + h || cy + CH < y + 33) continue;
            if (open != null && m.name.equals(open.name)) flat(g, cx, cy, cw, CH, Cfg.tint(0xFF));
            flat(g, cx + 1, cy + 1, cw - 2, CH - 2, in(mx, my, cx, cy, cw, CH) ? 0xFF222B35 : 0xFF1D232A);
            if (m.on()) g.fill(cx + 1, cy + 9, cx + 3, cy + CH - 9, Cfg.accent());
            boolean hover = in(mx, my, cx, cy, cw, CH);
            boolean key = hover || Binds.keys.containsKey(m.name) || m.name.equals(binding);
            g.enableScissor(cx + 5, cy, cx + cw - 28, cy + CH);
            text(g, m.name, cx + 8, cy + 7, m.on() ? 0xFFF5F6F7 : 0xFFA9B4BE);
            g.disableScissor();
            g.enableScissor(cx + 5, cy, cx + cw - (key ? 52 : 18), cy + CH);
            text(g, m.own <= -2 ? "Tylko singleplayer" : desc(m.name), cx + 8, cy + 20, 0xFF8396A8);
            g.disableScissor();
            if (key) text(g, keyName(m.name), cx + cw - 46, cy + 20, 0xFFA9B4BE);
            if (hover || Binds.fav.contains(m.name)) text(g, Binds.fav.contains(m.name) ? "★" : "☆", cx + cw - 14, cy + 20, Cfg.accent());
            toggleSwitch(g, m.name, m.on(), cx + cw - 24, cy + 6, delta);
        }
        g.disableScissor();
        if (list.isEmpty()) Txt.center(g, "Brak modów", gx + (w - SIDE - 11) / 2, y + 60, 0xFF8396A8);
        int view = h - 38, total = (list.size() + cols() - 1) / cols() * (CH + 4);
        if (total > view) {
            int bar = Math.max(16, view * view / total);
            int by = y + 33 + (int) ((view - bar) * Math.max(0, Math.min(1, scroll / (total - view))));
            g.fill(x + w - 3, by, x + w - 1, by + bar, Cfg.tint(0xB0));
        }

        if (open != null) {
            int p = px();
            flat(g, p, y + 33, 145, h - 38, 0xFF242E38);
            text(g, open.name, p + 8, y + 42, Cfg.accent());
            text(g, "✖", p + 132, y + 42, 0xFFFFFFFF);
            text(g, desc(open.name), p + 8, y + 56, 0xFF8396A8);
            String[] rows = rows();
            for (int i = 0; i < rows.length; i++) {
                int ry = y + 74 + i * 22;
                flat(g, p + 6, ry, 133, 18, in(mx, my, p + 6, ry, 133, 18) ? 0xFF323C48 : 0xFF1D232A);
                text(g, rows[i], p + 12, ry + 5, 0xFFE8E9F0);
            }
        }
        g.pose().popMatrix();
    }

    private String[] rows() {
        var r = new ArrayList<String>();
        r.add("Włączone: " + (open.on() ? "tak" : "nie"));
        r.add("Klawisz: " + keyName(open.name));
        r.add("Ulubione: " + (Binds.fav.contains(open.name) ? "tak" : "nie"));
        if (open.name.startsWith("Zoom")) r.add("Kąt zoomu: " + Cfg.label(15));
        if (open.cat.equals("HUD")) {
            r.add("Rozmiar HUD: " + Cfg.label(3));
            r.add("Krycie: " + Cfg.label(1));
        }
        return r.toArray(new String[0]);
    }

    private void item(GuiGraphics g, int mx, int my, int iy, String text, boolean active) {
        if (active) flat(g, x + 6, iy, SIDE - 12, 15, 0xFF1C2A3A);
        else if (in(mx, my, x + 6, iy, SIDE - 12, 15)) flat(g, x + 6, iy, SIDE - 12, 15, 0x18FFFFFF);
        text(g, text, x + 12, iy + 4, active ? Cfg.accent() : 0xFFD5DADD);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (open != null && in(mx, my, px(), y + 33, 145, h - 38)) {
            if (my < y + 56) { open = null; return true; }
            int i = (int) ((my - y - 74) / 22);
            String[] rows = rows();
            if (my >= y + 74 && i < rows.length) {
                if (i == 0) flip(open);
                else if (i == 1) binding = open.name;
                else if (i == 2) star(open.name);
                else if (rows[i].startsWith("Kąt")) Cfg.cycle(15, 1);
                else Cfg.cycle(rows[i].startsWith("Rozmiar") ? 3 : 1, 1);
            }
            return true;
        }
        for (int i = 0; i < CATS.length; i++)
            if (in(mx, my, x + 6, y + 34 + i * 17, SIDE - 12, 15)) { cat = i; scroll = target = 0; open = null; return true; }
        if (in(mx, my, x + 6, y + 182, SIDE - 12, 15)) { minecraft.setScreen(new LookScreen(this)); return true; }
        if (in(mx, my, x + 6, y + 199, SIDE - 12, 15)) { minecraft.setScreen(new HudEditScreen()); return true; }
        List<Mod> list = shown();
        int gx = x + SIDE + 6, cw = cardW();
        if (my >= y + 33 && my < y + h - 5) for (int i = 0; i < list.size(); i++) {
            Mod m = list.get(i);
            int cx = gx + i % cols() * (cw + 4), cy = y + 33 + i / cols() * (CH + 4) - (int) scroll;
            if (!in(mx, my, cx, cy, cw, CH)) continue;
            if (e.button() == 1) open = m;
            else if (my >= cy + 17 && mx >= cx + cw - 17) star(m.name);
            else if (my >= cy + 17 && mx >= cx + cw - 50) binding = m.name;
            else flip(m);
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

    private static void star(String name) {
        if (!Binds.fav.remove(name)) Binds.fav.add(name);
        Binds.save();
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
        if (query.length() < 16) query += e.codepointAsString();
        scroll = target = 0;
        return true;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (binding != null) {
            if (e.key() == 256) Binds.keys.remove(binding); else Binds.keys.put(binding, e.key());
            binding = null;
            Binds.save();
            return true;
        }
        if (e.key() == 259 && !query.isEmpty()) { query = query.substring(0, query.length() - 1); return true; }
        return super.keyPressed(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int max = Math.max(0, (shown().size() + cols() - 1) / cols() * (CH + 4) - (h - 38));
        target = Math.max(0, Math.min(max, target - sy * (CH + 4)));
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
