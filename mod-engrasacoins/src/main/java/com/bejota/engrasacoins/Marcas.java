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

    record Marca(String nombre, double x, double y, double z, boolean sinAltura) {}

    private static List<Marca> lista = List.of();
    private static int espera;
    private static final Matrix4f PROY = new Matrix4f(), VISTA = new Matrix4f();
    private static Vec3 cam = Vec3.ZERO;
    private static boolean listo;

    // colores: azul lavanda como la referencia (sin rojo)
    private static final int BORDE = 0xFF9FB2FF, SOMBRA = 0x99101830, CENTRO = 0xFFC9D4FF;

    /** Guarda la cámara de este cuadro para pasar las marcas del mundo a la pantalla. */
    public static void capturar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        PROY.set(e.getProjectionMatrix());
        VISTA.set(e.getModelViewMatrix());
        cam = e.getCamera().getPosition();
        listo = true;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { lista = List.of(); listo = false; return; }
        if (--espera > 0) return;
        espera = 40; // cada 2 segundos
        try { lista = leer(mc); } catch (Exception ex) { lista = List.of(); }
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
                if (!fn.startsWith("mw") || !fn.endsWith(".txt")) continue;
                for (String linea : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    if (!linea.startsWith("waypoint:")) continue;
                    String[] p = linea.split(":");
                    if (p.length < 8 || Boolean.parseBoolean(p[7])) continue; // desactivado
                    String nombre = p[1].replace("§§", ":");
                    if (nombre.startsWith("gui.xaero")) nombre = I18n.get(nombre);
                    boolean sinY = p[4].equals("~");
                    double y = sinY ? 0 : Double.parseDouble(p[4]);
                    out.add(new Marca(nombre, Integer.parseInt(p[3]) + 0.5, y + 1.0, Integer.parseInt(p[5]) + 0.5, sinY));
                }
            }
        }
        return out;
    }

    public static void dibujar(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (!listo || mc.level == null || mc.player == null || mc.options.hideGui || lista.isEmpty()) return;
        int ancho = g.guiWidth(), alto = g.guiHeight();
        float cx = ancho / 2f, cy = alto / 2f;
        Marca mirada = null;
        float mx = 0, my = 0, mejor = 14f * 14f;
        for (Marca m : lista) {
            double wy = m.sinAltura() ? mc.player.getY() + 1.5 : m.y();
            Vector4f v = new Vector4f((float) (m.x() - cam.x), (float) (wy - cam.y), (float) (m.z() - cam.z), 1f);
            VISTA.transform(v);
            PROY.transform(v);
            if (v.w <= 0.05f) continue; // detrás de la cámara
            float sx = (v.x / v.w * 0.5f + 0.5f) * ancho;
            float sy = (1f - (v.y / v.w * 0.5f + 0.5f)) * alto;
            if (sx < -10 || sy < -10 || sx > ancho + 10 || sy > alto + 10) continue;
            rombo(g, Math.round(sx), Math.round(sy));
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

    /** Rombo de contorno con un rombo macizo dentro, al estilo de la referencia. */
    private static void rombo(GuiGraphics g, int x, int y) {
        final int R = 6; // medio ancho del rombo exterior
        for (int dy = -R - 1; dy <= R + 1; dy++) { // sombra para que se vea sobre cualquier fondo
            int w = R + 1 - Math.abs(dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, SOMBRA);
        }
        for (int dy = -R; dy <= R; dy++) {
            int w = R - Math.abs(dy);
            g.fill(x - w, y + dy, x - w + 1, y + dy + 1, BORDE);
            g.fill(x + w, y + dy, x + w + 1, y + dy + 1, BORDE);
        }
        final int r = 2; // rombo de dentro
        for (int dy = -r; dy <= r; dy++) {
            int w = r - Math.abs(dy);
            g.fill(x - w, y + dy, x + w + 1, y + dy + 1, CENTRO);
        }
    }
}
