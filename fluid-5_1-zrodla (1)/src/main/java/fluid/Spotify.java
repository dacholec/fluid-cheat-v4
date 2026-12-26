package fluid;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Windows: jeden stały proces PowerShell, więc przyciski reagują od razu. */
public class Spotify {
    private static final LinkedBlockingQueue<Integer> KEYS = new LinkedBlockingQueue<>();
    private static volatile String song = "";
    private static volatile boolean playing;
    private static boolean started;
    private static final String SCRIPT = """
        [Console]::OutputEncoding=[Text.Encoding]::UTF8
        $k=Add-Type -PassThru -Name K -Namespace W -MemberDefinition '[DllImport("user32.dll")] public static extern void keybd_event(byte a,byte b,int c,int d);'
        while(($l=[Console]::In.ReadLine()) -ne $null){
          if($l -eq 'q'){ $t=(Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object MainWindowTitle | Select-Object -First 1).MainWindowTitle; [Console]::Out.WriteLine("T:$t") }
          else { $k::keybd_event([byte]$l,0,0,0); $k::keybd_event([byte]$l,0,2,0) }
        }
        """;

    private static void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(() -> {
            try {
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-EncodedCommand",
                    Base64.getEncoder().encodeToString(SCRIPT.getBytes(StandardCharsets.UTF_16LE))).redirectError(ProcessBuilder.Redirect.DISCARD).start();
                var out = new PrintWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8), true);
                var in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
                while (p.isAlive()) {
                    Integer key = KEYS.poll(700, TimeUnit.MILLISECONDS);
                    if (key != null) { out.println(key); Thread.sleep(150); }
                    if (!(Minecraft.getInstance().screen instanceof FluidTitle)) continue;
                    out.println("q");
                    String line = in.readLine();
                    if (line == null) break;
                    int at = line.indexOf("T:");
                    if (at < 0) continue;
                    String s = line.substring(at + 2).trim();
                    // przy pauzie okno nazywa się "Spotify ..." - zostaje ostatni utwór
                    playing = s.contains(" - ");
                    if (playing) song = s;
                    else if (s.isEmpty()) song = "";
                }
            } catch (Exception ignored) {}
        });
        t.setDaemon(true);
        t.start();
    }

    private static void line(GuiGraphics g, String s, int x, int y, int w, int color) {
        int over = Math.max(0, Txt.width(s) - w);
        int move = over == 0 ? 0 : (int) Math.max(0, Math.min(over, System.currentTimeMillis() / 40 % (over + 80) - 40));
        g.enableScissor(x, y - 3, x + w, y + 11);
        Txt.draw(g, s, x - move, y, color);
        g.disableScissor();
    }

    private static void triangle(GuiGraphics g, int x, int y, int dir, int color) {
        for (int i = 0; i < 5; i++) g.fill(x + i * dir, y + i, x + i * dir + 1, y + 9 - i, color);
    }

    private static boolean over(int x, int y, int i, double mx, double my) {
        return mx >= x + 89 + (i - 1) * 40 && mx < x + 131 + (i - 1) * 40 && my >= y + 54 && my < y + 74;
    }

    static void card(GuiGraphics g, int x, int y, int mx, int my) {
        start();
        String s = song;
        int cut = s.indexOf(" - ");
        MenuScreen.round(g, x, y, 220, 78, 0xB00E1620);
        MenuScreen.flat(g, x + 8, y + 8, 44, 44, Cfg.tint(0x40));
        for (int i = 0; i < 5; i++) {
            int bar = playing ? 6 + (int) (Math.abs(Math.sin(System.currentTimeMillis() / (170.0 + i * 41) + i)) * 20) : 4;
            MenuScreen.flat(g, x + 15 + i * 6, y + 30 - bar / 2, 4, bar, Cfg.accent());
        }
        line(g, s.isEmpty() ? "Nic nie gra" : s.substring(cut + 3), x + 60, y + 11, 150, 0xFFFFFFFF);
        line(g, s.isEmpty() ? "Włącz Spotify" : s.substring(0, cut) + (playing ? "" : "  •  pauza"), x + 60, y + 24, 150, 0xFF8B9AAF);
        g.fill(x + 10, y + 53, x + 210, y + 54, 0x18FFFFFF);
        for (int i = 0; i < 3; i++) {
            boolean o = over(x, y, i, mx, my);
            if (o || i == 1) MenuScreen.round(g, x + 100 + (i - 1) * 40, y + 55, 20, 20, o ? Cfg.tint(0x90) : 0x30FFFFFF);
        }
        int c = 0xFFFFFFFF, ty = y + 60, mid = x + 110;
        g.fill(mid - 44, ty, mid - 42, ty + 9, c);
        triangle(g, mid - 36, ty, -1, c);
        if (playing) { g.fill(mid - 4, ty, mid - 1, ty + 9, c); g.fill(mid + 1, ty, mid + 4, ty + 9, c); }
        else triangle(g, mid - 2, ty, 1, c);
        triangle(g, mid + 36, ty, 1, c);
        g.fill(mid + 42, ty, mid + 44, ty + 9, c);
    }

    static boolean click(int x, int y, double mx, double my) {
        int[] keys = {0xB1, 0xB3, 0xB0};
        for (int i = 0; i < 3; i++)
            if (over(x, y, i, mx, my)) {
                KEYS.add(keys[i]);
                if (i == 1) playing = !playing;
                return true;
            }
        return false;
    }
}
