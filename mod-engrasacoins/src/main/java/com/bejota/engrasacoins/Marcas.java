package com.bejota.engrasacoins;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Waypoints de Xaero's Minimap dibujados a nuestro estilo: un rombo pequeño con otro rombo dentro (como en la
 * referencia) y el nombre con la distancia solo cuando lo miras. Lee las marcas de los archivos que guarda Xaero
 * (xaero/minimap/<mundo>/<dimensión>/mw*.txt); los waypoints del propio Xaero en el mundo se apagan en su config.
 */
public final class Marcas {
    private Marcas() {}

    record Marca(String nombre, double x, double y, double z, boolean sinAltura, int color, String clave) {}

    private static List<Marca> lista = List.of();
    /** Waypoints de las aldeas que manda el servidor (dorados, "Villa Engrasa" en la punta de la fuente). */
    static volatile List<Red.MarcaAldea> aldeas = List.of();
    private static final int DORADO = 0xFFFFC83D;
    private static int espera;
    private static final Matrix4f PROY = new Matrix4f(), VISTA = new Matrix4f();
    private static Vec3 cam = Vec3.ZERO;
    private static boolean listo;

    private static final int SOMBRA = 0xAA0C0A18;
    /** Colores de Xaero (0-15) pasados a tonos de "ping" como en el video: morados, azules, rosas, cian... (sin rojo). */
    private static final int[] PALETA = {
            0xFFB070FF, 0xFF5577FF, 0xFF44DD99, 0xFF33CCDD, 0xFFDD55CC, 0xFF9955EE, 0xFFFFCC55, 0xFFD0D0E8,
            0xFF8888AA, 0xFF7799FF, 0xFF77FF99, 0xFF66EEFF, 0xFFFF77DD, 0xFFDD77FF, 0xFFFFEE77, 0xFFFFFFFF};
    /** Cuándo apareció cada marca (para que "haga ping" al crearla). */
    private static final java.util.Map<String, Long> VISTA_EN = new java.util.HashMap<>();
    private static boolean primeraLectura = true;

    /** Guarda la cámara de este cuadro para pasar las marcas del mundo a la pantalla. */
    public static void capturar(RenderLevelStageEvent e) {
        // cualquier etapa sirve: la cámara es la misma en todo el cuadro (con Sodium algunas etapas no llegan)
        PROY.set(e.getProjectionMatrix());
        VISTA.set(e.getModelViewMatrix());
        cam = e.getCamera().getPosition();
        listo = true;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { lista = List.of(); listo = false; primeraLectura = true; VISTA_EN.clear(); return; }
        if (--espera > 0) return;
        espera = 40; // cada 2 segundos
        try { lista = leer(mc); } catch (Exception ex) { lista = List.of(); }
        long ahora = System.currentTimeMillis();
        for (Marca m : lista) VISTA_EN.putIfAbsent(m.clave(), primeraLectura ? 0L : ahora);
        primeraLectura = false;
    }

    private static String carpetaDim(Minecraft mc) {
        var d = mc.level.dimension();
        if (d == Level.OVERWORLD) return "dim%0";
        if (d == Level.NETHER) return "dim%-1";
        if (d == Level.END) return "dim%1";
        ResourceLocation l = d.location();
        return "dim%" + l.getNamespace() + "$" + l.getPath().replace('/', '%');
    }

    private static List<Marca> leer(Minecraft mc) throws IOException {
        Path base = mc.gameDirectory.toPath().resolve("xaero").resolve("minimap");
        if (!Files.isDirectory(base)) return List.of();
        String dim = carpetaDim(mc);
        List<String> nombres = new ArrayList<>();
        if (mc.getSingleplayerServer() != null) {
            Path raiz = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            if (raiz.getFileName() != null) nombres.add(raiz.getFileName().toString());
        } else if (mc.getCurrentServer() != null) {
            String ip = mc.getCurrentServer().ip;
            nombres.add("Multiplayer_" + ip);
            nombres.add("Multiplayer_" + ip.replace(':', '_'));
            nombres.add("Multiplayer_" + ip.split(":")[0]);
        }
        Path carpeta = null;
        for (String n : nombres) {
            Path p = base.resolve(n).resolve(dim);
            if (Files.isDirectory(p)) { carpeta = p; break; }
        }
        if (carpeta == null) {
            // si no coincide el nombre, la carpeta de mundo usada más recientemente
            long mejor = -1;
            try (Stream<Path> s = Files.list(base)) {
                for (Path w : (Iterable<Path>) s::iterator) {
                    Path p = w.resolve(dim);
                    if (!Files.isDirectory(p)) continue;
                    long t = Files.getLastModifiedTime(p).toMillis();
                    if (t > mejor) { mejor = t; carpeta = p; }
                }
            }
        }
        if (carpeta == null) return List.of();
        List<Marca> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(carpeta)) {
            for (Path f : (Iterable<Path>) s::iterator) {
                String fn = f.getFileName().toString();
                if (!fn.endsWith(".txt") || fn.equals("config.txt")) continue; // mw$default_1.txt (servidor) o waypoints.txt (un jugador, versiones nuevas)
                for (String linea : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (!linea.startsWith("waypoint:")) continue;
                    String[] p = linea.split(":");
                    if (p.length < 8 || Boolean.parseBoolean(p[7])) continue; // desactivado
                    String nombre = p[1].replace("§§", ":");
                    if (nombre.startsWith("gui.xaero")) nombre = I18n.get(nombre);
                    boolean sinY = p[4].equals("~");
                    double y = sinY ? 0 : Double.parseDouble(p[4]);
                    int color = PALETA[Math.floorMod(p[6].isEmpty() ? 0 : Integer.parseInt(p[6]), 16)];
                    out.add(new Marca(nombre, Integer.parseInt(p[3]) + 0.5, y + 1.0, Integer.parseInt(p[5]) + 0.5, sinY, color,
                            p[1] + "@" + p[3] + "," + p[4] + "," + p[5]));
                }
            }
        }
        return out;
    }

    /** Las del mapa y las de las aldeas en esta dimensión. */
    static List<Marca> todas() {
        Minecraft mc = Minecraft.getInstance();
        List<Marca> todas = new ArrayList<>(lista);
        if (mc.level == null) return todas;
        String dimActual = mc.level.dimension().location().toString();
        for (Red.MarcaAldea a : aldeas)
            if (a.dim().equals(dimActual)) todas.add(new Marca(a.nombre(), a.x() + 0.5, a.y() + 0.5, a.z() + 0.5, false, DORADO, "aldea@" + a.x() + "," + a.z()));
        return todas;
    }

    public static void dibujar(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (!listo || mc.level == null || mc.player == null || mc.options.hideGui) return;
        List<Marca> todas = todas();
        if (todas.isEmpty()) return;
        int ancho = g.guiWidth(), alto = g.guiHeight();
        float cx = ancho / 2f, cy = alto / 2f;
        Marca mirada = null;
        float mx = 0, my = 0, mejor = 14f * 14f;
        for (Marca m : todas) {
            double wy = m.sinAltura() ? mc.player.getY() + 1.5 : m.y();
            Vector4f v = new Vector4f((float) (m.x() - cam.x), (float) (wy - cam.y), (float) (m.z() - cam.z), 1f);
            VISTA.transform(v);
            PROY.transform(v);
            if (v.w <= 0.05f) continue; // detrás de la cámara
            float sx = (v.x / v.w * 0.5f + 0.5f) * ancho;
            float sy = (1f - (v.y / v.w * 0.5f + 0.5f)) * alto;
            if (sx < -10 || sy < -10 || sx > ancho + 10 || sy > alto + 10) continue;
            rombo(g, Math.round(sx), Math.round(sy), m.color(), VISTA_EN.getOrDefault(m.clave(), 0L));
            float d2 = (sx - cx) * (sx - cx) + (sy - cy) * (sy - cy);
            if (d2 < mejor) { mejor = d2; mirada = m; mx = sx; my = sy; }
        }
        if (mirada != null) {
            double dist = Math.sqrt(mc.player.distanceToSqr(mirada.x(), mirada.sinAltura() ? mc.player.getY() : mirada.y(), mirada.z()));
            String t1 = mirada.nombre();
            String t2 = Math.round(dist) + " m";
            var f = mc.font;
            int x = Math.round(mx), y = Math.round(my) + 9;
            int w = Math.max(f.width(t1), f.width(t2)) + 6;
            g.fill(x - w / 2, y, x + w / 2 + 1, y + 21, 0x88000000);
            g.drawString(f, t1, x - f.width(t1) / 2, y + 2, 0xFFFFFFFF, false);
            g.drawString(f, t2, x - f.width(t2) / 2, y + 11, 0xFFB8C4E8, false);
        }
    }

    /**
     * Como los pings del video: rombo de contorno con un rombo macizo dentro, del color de la marca, y una onda
     * en forma de rombo que sale y se apaga (cada 2,5 s; rápido varias veces al crear la marca).
     */
    private static void rombo(GuiGraphics g, int x, int y, int color, long creada) {
        final int R = 5; // medio ancho del rombo
        long ahora = System.currentTimeMillis();
        // onda
        boolean nueva = creada > 0 && ahora - creada < 3000;
        float periodo = nueva ? 600f : 2500f;
        float t = ((ahora - (nueva ? creada : 0)) % (long) periodo) / periodo;
        if (nueva || t < 0.5f) {
            float k = nueva ? t : t * 2f;
            int r = R + 1 + Math.round(k * 8);
            int a = Math.round((1f - k) * 200);
            if (a > 8) contorno(g, x, y, r, (a << 24) | (color & 0xFFFFFF));
        }
        for (int dy = -R - 1; dy <= R + 1; dy++) { // sombra oscura para que se lea sobre cualquier fondo
            int w = R + 1 - Math.abs(dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, SOMBRA);
        }
        contorno(g, x, y, R, color);
        final int r = 2; // rombo de dentro
        for (int dy = -r; dy <= r; dy++) {
            int w = r - Math.abs(dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, color);
        }
    }

    private static void contorno(GuiGraphics g, int x, int y, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = r - Math.abs(dy);
            g.fill(x - w, y + dy, x - w + 1, y + dy + 1, color);
            if (w > 0) g.fill(x + w, y + dy, x + w + 1, y + dy + 1, color);
        }
    }
}
