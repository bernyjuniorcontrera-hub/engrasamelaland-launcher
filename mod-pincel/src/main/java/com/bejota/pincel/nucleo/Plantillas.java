package com.bejota.pincel.nucleo;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Construcciones reales (modelos de GrabCraft convertidos a bloques de 1.21): casas, edificios, plaza,
 * campo y árboles. Cada una se coloca tal cual, girada en pasos de 90°.
 */
public final class Plantillas {
    private Plantillas() {}

    public static final String[] DIRS = {"north", "east", "south", "west"};

    public static final class Plantilla {
        public final String slug, nombre, categoria, rol;
        public final int ancho, largo, alto, frente; // frente: 0 norte, 1 este, 2 sur, 3 oeste
        final String[] paleta;
        final int[] bloques; // x,y,z,i repetido; y=0 es el nivel del suelo

        Plantilla(String slug, String nombre, String categoria, String rol, int ancho, int largo, int alto, int frente, String[] paleta, int[] bloques) {
            this.slug = slug; this.nombre = nombre; this.categoria = categoria; this.rol = rol;
            this.ancho = ancho; this.largo = largo; this.alto = alto; this.frente = frente;
            this.paleta = paleta; this.bloques = bloques;
        }

        /** Ancho (x) y largo (z) una vez girada. */
        public int anchoGirado(int giro) { return (giro & 1) == 0 ? ancho : largo; }
        public int largoGirado(int giro) { return (giro & 1) == 0 ? largo : ancho; }
        public int numBloques() { return bloques.length / 4; }
    }

    private static List<Plantilla> todas;
    private static Map<String, Plantilla> porSlug;

    public static synchronized List<Plantilla> todas() {
        if (todas == null) cargar();
        return todas;
    }

    public static Plantilla de(String slug) {
        todas();
        return porSlug.get(slug);
    }

    public static List<Plantilla> conRol(String rol) {
        List<Plantilla> r = new ArrayList<>();
        for (Plantilla p : todas()) if (p.rol.equals(rol)) r.add(p);
        return r;
    }

    public static List<Plantilla> deCategoria(String cat) {
        List<Plantilla> r = new ArrayList<>();
        for (Plantilla p : todas()) if (p.categoria.equals(cat)) r.add(p);
        return r;
    }

    private static void cargar() {
        List<Plantilla> l = new ArrayList<>();
        Map<String, Plantilla> m = new LinkedHashMap<>();
        try {
            for (String slug : leer("indice.txt")) {
                if (slug.isBlank()) continue;
                Plantilla p = leerPlantilla(slug.trim());
                if (p != null) { l.add(p); m.put(p.slug, p); }
            }
        } catch (Exception e) {
            throw new RuntimeException("No pude leer las plantillas", e);
        }
        todas = Collections.unmodifiableList(l);
        porSlug = m;
    }

    private static List<String> leer(String archivo) throws Exception {
        InputStream in = Plantillas.class.getResourceAsStream("/data/pincelmedieval/plantillas/" + archivo);
        if (in == null) throw new IllegalStateException("falta " + archivo);
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String s;
            while ((s = r.readLine()) != null) out.add(s);
        }
        return out;
    }

    private static Plantilla leerPlantilla(String slug) throws Exception {
        List<String> ls = leer(slug + ".txt");
        String[] h = ls.get(0).split("\t");
        List<String> pal = new ArrayList<>();
        int i = 1;
        while (i < ls.size() && ls.get(i).startsWith("P\t")) pal.add(ls.get(i++).substring(2));
        int[] bl = new int[(ls.size() - i) * 4];
        int k = 0;
        for (; i < ls.size(); i++) {
            String s = ls.get(i).trim();
            if (s.isEmpty()) continue;
            String[] q = s.split(" ");
            for (int j = 0; j < 4; j++) bl[k++] = Integer.parseInt(q[j]);
        }
        int[] blo = java.util.Arrays.copyOf(bl, k);
        int frente = java.util.Arrays.asList(DIRS).indexOf(h[7]);
        return new Plantilla(h[0], h[1], h[2], h[3], Integer.parseInt(h[4]), Integer.parseInt(h[5]), Integer.parseInt(h[6]), Math.max(0, frente), pal.toArray(new String[0]), blo);
    }

    /** Giro (pasos de 90° a la derecha) para que el frente de la plantilla mire hacia 'haciaDonde' (0 N, 1 E, 2 S, 3 O). */
    public static int giroPara(Plantilla p, int haciaDonde) {
        return Math.floorMod(haciaDonde - p.frente, 4);
    }

    /**
     * Los bloques de la plantilla girada, con la esquina noroeste en (x0, z0) y el nivel del suelo en y.
     * y=0 de la plantilla queda en 'y' (sustituye la capa de suelo); lo de arriba, encima.
     */
    public static List<Bloque> generar(Plantilla p, int x0, int y, int z0, int giro) {
        giro = Math.floorMod(giro, 4);
        String[] pal = new String[p.paleta.length];
        for (int i = 0; i < pal.length; i++) pal[i] = girarEstado(p.paleta[i], giro);
        List<Bloque> out = new ArrayList<>(p.numBloques());
        for (int k = 0; k < p.bloques.length; k += 4) {
            int x = p.bloques[k], yy = p.bloques[k + 1], z = p.bloques[k + 2];
            int rx, rz;
            switch (giro) {
                case 1 -> { rx = p.largo - 1 - z; rz = x; }
                case 2 -> { rx = p.ancho - 1 - x; rz = p.largo - 1 - z; }
                case 3 -> { rx = z; rz = p.ancho - 1 - x; }
                default -> { rx = x; rz = z; }
            }
            out.add(new Bloque(x0 + rx, y + yy, z0 + rz, pal[p.bloques[k + 3]]));
        }
        return out;
    }

    private static final Pattern FACING = Pattern.compile("facing=(north|east|south|west)");
    private static final Pattern AXIS = Pattern.compile("axis=([xz])");
    private static final Pattern LADO = Pattern.compile("\\b(north|east|south|west)=(\\w+)");
    private static final Pattern ROT = Pattern.compile("rotation=(\\d+)");

    /** Gira un estado de bloque: facing, axis, rotation de carteles y lados de enredaderas, vallas y paneles. */
    public static String girarEstado(String s, int giro) {
        if (giro == 0 || s.indexOf('[') < 0) return s;
        Matcher m = FACING.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) m.appendReplacement(sb, "facing=" + DIRS[(idx(m.group(1)) + giro) % 4]);
        m.appendTail(sb);
        s = sb.toString();
        if ((giro & 1) == 1) {
            m = AXIS.matcher(s);
            sb = new StringBuilder();
            while (m.find()) m.appendReplacement(sb, "axis=" + (m.group(1).equals("x") ? "z" : "x"));
            m.appendTail(sb);
            s = sb.toString();
        }
        m = ROT.matcher(s);
        sb = new StringBuilder();
        while (m.find()) m.appendReplacement(sb, "rotation=" + ((Integer.parseInt(m.group(1)) + giro * 4) % 16));
        m.appendTail(sb);
        s = sb.toString();
        // lados (enredaderas, vallas, paneles, muros): north=..., east=... se rotan juntos
        if (s.contains("north=") && s.contains("east=") && s.contains("south=") && s.contains("west=")) {
            m = LADO.matcher(s);
            sb = new StringBuilder();
            while (m.find()) m.appendReplacement(sb, DIRS[(idx(m.group(1)) + giro) % 4] + "=" + m.group(2));
            m.appendTail(sb);
            s = sb.toString();
        }
        return s;
    }

    private static int idx(String d) {
        for (int i = 0; i < 4; i++) if (DIRS[i].equals(d)) return i;
        return 0;
    }
}
