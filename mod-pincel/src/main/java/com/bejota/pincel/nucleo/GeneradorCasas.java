package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Genera una casa medieval a partir de su planta: uno o varios rectángulos ("pinceladas"), cada uno
 * con sus pisos. No depende de Minecraft, así sirve igual en el servidor y en la vista previa del cliente.
 *
 * Reglas (VoxelDreamer y guías de construcción medieval):
 * - el tejado manda: dos aguas 1:1 a lo largo del lado largo de cada rectángulo, con vuelo de un bloque
 *   y el borde (alero y vuelo de los hastiales) en madera; los rectángulos que se cruzan forman limahoyas;
 * - el material del tejado mezcla 2 o 3 variantes para que no se vea plano;
 * - postes de tronco en las esquinas y cada 4-5 bloques; una ventana centrada en cada tramo;
 * - planta baja de piedra o tablas sobre un zócalo de piedra, pisos altos de entramado claro;
 * - ménsulas bajo el alero junto a cada poste, contraventanas o jardineras, puerta con tejadillo y faroles;
 * - hastiales de entramado con ventana, buhardillas en los faldones largos, chimenea y pináculos.
 */
public final class GeneradorCasas {
    public static final int ALTO_PISO = 5;
    public static final int MAX_PISOS = 4;
    public static final int MIN_LADO = 5, MAX_LADO = 33;

    /** Direcciones: 0 norte (-z), 1 este (+x), 2 sur (+z), 3 oeste (-x). */
    public static final String[] DIR = {"north", "east", "south", "west"};
    public static final int[] DX = {0, 1, 0, -1};
    public static final int[] DZ = {-1, 0, 1, 0};

    public static long clave(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    public static int cx(long clave) {
        return (int) (clave >> 32);
    }

    public static int cz(long clave) {
        return (int) clave;
    }

    /** Mezclas de tejado: {base de escalera/losa, bloque entero, peso}. */
    public enum Tejado {
        AZAR("Al azar", new String[][]{}),
        PIZARRA("Pizarra", new String[][]{{"deepslate_tile", "deepslate_tiles", "6"}, {"deepslate_brick", "deepslate_bricks", "3"}, {"cobbled_deepslate", "cobbled_deepslate", "1"}}),
        COBRE("Cobre verde", new String[][]{{"waxed_oxidized_cut_copper", "waxed_oxidized_cut_copper", "5"}, {"waxed_weathered_cut_copper", "waxed_weathered_cut_copper", "4"}, {"waxed_exposed_cut_copper", "waxed_exposed_cut_copper", "1"}}),
        TEJA("Teja", new String[][]{{"brick", "bricks", "7"}, {"mud_brick", "mud_bricks", "2"}, {"polished_granite", "polished_granite", "1"}}),
        PINO("Pino", new String[][]{{"spruce", "spruce_planks", "8"}, {"dark_oak", "dark_oak_planks", "2"}}),
        ROBLE("Roble oscuro", new String[][]{{"dark_oak", "dark_oak_planks", "8"}, {"spruce", "spruce_planks", "2"}}),
        NARANJA("Naranja", new String[][]{{"acacia", "acacia_planks", "7"}, {"smooth_red_sandstone", "smooth_red_sandstone", "3"}}),
        BAMBU("Bambú", new String[][]{{"bamboo_mosaic", "bamboo_mosaic", "7"}, {"bamboo", "bamboo_planks", "3"}}),
        PIEDRA("Piedra", new String[][]{{"stone_brick", "stone_bricks", "6"}, {"cobblestone", "cobblestone", "2"}, {"mossy_stone_brick", "mossy_stone_bricks", "2"}}),
        AZUL("Azul", new String[][]{{"warped", "warped_planks", "6"}, {"dark_prismarine", "dark_prismarine", "4"}});

        public final String nombre;
        final String[][] mezcla;

        Tejado(String nombre, String[][] mezcla) {
            this.nombre = nombre;
            this.mezcla = mezcla;
        }

        /** Material principal (para el icono del menú), o null en «Al azar». */
        public String principal() {
            return mezcla.length == 0 ? null : mezcla[0][0];
        }

        /** Variante del tejado en esta columna (manchas suaves, no bloque a bloque). */
        String[] variante(int x, int z, long semilla) {
            int total = 0;
            for (String[] m : mezcla) total += Integer.parseInt(m[2]);
            double r = Ruido.suave(x, z, 3, semilla) * 0.7 + Ruido.azar(x, z, semilla + 5) * 0.3;
            int v = (int) Math.min(total - 1, r * total);
            for (String[] m : mezcla) {
                v -= Integer.parseInt(m[2]);
                if (v < 0) return m;
            }
            return mezcla[0];
        }
    }

    /** Formas de tejado: cambian la silueta de verdad, no solo el material. */
    public enum FormaTejado { DOS_AGUAS, CUATRO_AGUAS, MEDIA_CADERA, MANSARDA, CONO }

    /** Tipos de edificio: cambian paredes, ventanas y los objetos de alrededor. */
    public enum TipoEdificio {
        AZAR("Al azar", "Cada edificio sale de un tipo distinto"),
        CASA("Casa", "Vivienda con entramado, contraventanas y jardineras"),
        TABERNA("Taberna", "Planta baja de piedra, ventanales y barriles junto a la puerta"),
        HERRERIA("Herrería", "Muros de piedra, chimenea grande y yunque, fragua y afiladora fuera"),
        GRANERO("Granero", "Todo de tablas, pocas ventanas y fardos de heno"),
        TORRE("Torre", "Toda de piedra, con ventanas estrechas de reja"),
        CAPILLA("Capilla", "Piedra clara con vidrieras altas y campana"),
        MERCADO("Puesto de mercado", "Planta baja abierta con mostradores, barriles y toldos"),
        BANCO("Banco", "Casa de la moneda de piedra: mostrador para depositar y retirar Engrasacoins, cámara con oro y rejas");

        /** Oficio del NPC que va en cada tipo (para programarlos luego). */
        public String oficio() {
            return switch (this) {
                case BANCO -> "banquero";
                case TABERNA -> "tabernero";
                case HERRERIA -> "herrero";
                case GRANERO -> "granjero";
                case TORRE -> "guardia";
                case CAPILLA -> "sacerdote";
                case MERCADO -> "comerciante";
                default -> "aldeano";
            };
        }

        public final String nombre, descripcion;

        TipoEdificio(String nombre, String descripcion) {
            this.nombre = nombre;
            this.descripcion = descripcion;
        }
    }

    /** Un rectángulo de la planta (coordenadas de bloque, ambos extremos incluidos) con sus pisos. */
    public record Rect(int x0, int z0, int x1, int z1, int pisos) {
        public static Rect de(int ax, int az, int bx, int bz, int pisos) {
            return new Rect(Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz),
                    Math.max(1, Math.min(MAX_PISOS, pisos)));
        }

        public int ancho() {
            return x1 - x0 + 1;
        }

        public int largo() {
            return z1 - z0 + 1;
        }

        /** Cumbrera a lo largo de x (el lado largo). */
        public boolean cumbreraX() {
            return ancho() >= largo();
        }

        public boolean contiene(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }

        /** Se toca o se pisa con otro (comparten al menos un borde). */
        public boolean toca(Rect o) {
            return x0 <= o.x1 + 1 && o.x0 <= x1 + 1 && z0 <= o.z1 + 1 && o.z0 <= z1 + 1
                    && !((x0 == o.x1 + 1 || o.x0 == x1 + 1) && (z0 == o.z1 + 1 || o.z0 == z1 + 1)); // no solo en diagonal
        }
    }

    /** Cumbrera a lo largo de x: el lado largo; si es cuadrado, según hacia dónde esté girada la casa. */
    static boolean cumbreraX(Rect r, Plano p) {
        if (r.ancho() != r.largo()) return r.ancho() > r.largo();
        return p.puerta == 0 || p.puerta == 2;
    }

    /** Planta de una casa. */
    public static final class Plano {
        public final List<Rect> rects = new ArrayList<>();
        /** Porches (tarima con barandilla) y marquesinas (tejado sobre postes), en coordenadas de bloque. */
        public final List<Rect> porches = new ArrayList<>(), marquesinas = new ArrayList<>();
        public int base;
        public int puerta = 2;
        public long semilla = 1;
        public Tejado tejado = Tejado.AZAR;
        public TipoEdificio tipo = TipoEdificio.AZAR;

        public Plano copia() {
            Plano p = new Plano();
            p.rects.addAll(rects);
            p.porches.addAll(porches);
            p.marquesinas.addAll(marquesinas);
            p.base = base;
            p.puerta = puerta;
            p.semilla = semilla;
            p.tejado = tejado;
            p.tipo = tipo;
            return p;
        }
    }

    public static final class Resultado {
        public final List<Bloque> bloques = new ArrayList<>();
        /** Columnas que llevan cimientos (rellenar hacia abajo hasta el suelo). */
        public final List<int[]> cimientos = new ArrayList<>();
        /** Lo que va alrededor según el tipo (huerto del granero, leñera de la herrería...). y = la del terreno en su centro. */
        public final List<Entorno> entorno = new ArrayList<>();
        /** Puerta elegida: {x, z, dirección}, o null. */
        public int[] puerta;
        /** Sitios donde van los NPC (de pie en (x, y, z), mirando a 'mira'). */
        public final List<Npc> npcs = new ArrayList<>();
    }

    /** Sitio de un NPC: oficio, posición de los pies y hacia dónde mira (0 norte, 1 este, 2 sur, 3 oeste). */
    public record Npc(String oficio, int x, int y, int z, int mira) {
    }

    /** Una pieza del entorno: centro (x, z), giro y semilla. */
    public record Entorno(Piezas.Pieza pieza, int x, int z, int giro, long semilla) {
        /** Rectángulo que ocupa en el mundo {x0, z0, x1, z1}. */
        public int[] huella() {
            int[] e = Piezas.extension(pieza);
            boolean impar = Math.floorMod(giro, 2) == 1;
            int hx = impar ? e[1] : e[0], hz = impar ? e[0] : e[1];
            return new int[]{x - hx, z - hz, x + hx, z + hz};
        }
    }

    // ------------------------------------------------------------------------------------------------
    /** Todo lo que varía de una casa a otra, elegido con su semilla. */
    static final class Estilo {
        String poste, viga, madera, panel, bajo, zocalo;
        Tejado tejado;
        TipoEdificio tipo;
        FormaTejado forma = FormaTejado.DOS_AGUAS;
        boolean voladizo, chimeneaExterior, balcon, puertaLateral, ritmoAlterno, octogono, torreon, hiedra;
        boolean contraventanas, flores, pinaculos, buhardillas, ventanaDoble;

        static final String[][] MADERAS = {
                {"minecraft:dark_oak_log", "minecraft:stripped_dark_oak_log", "dark_oak"},
                {"minecraft:spruce_log", "minecraft:stripped_spruce_log", "spruce"},
                {"minecraft:dark_oak_log", "minecraft:stripped_spruce_log", "spruce"},
                {"minecraft:spruce_log", "minecraft:stripped_dark_oak_log", "dark_oak"},
                {"minecraft:oak_log", "minecraft:stripped_oak_log", "spruce"},
        };
        static final String[] PANELES = {"minecraft:white_terracotta", "minecraft:white_terracotta", "minecraft:calcite",
                "minecraft:smooth_sandstone", "minecraft:birch_planks", "minecraft:mushroom_stem", "minecraft:white_concrete"};
        static final String[] BAJOS = {"piedra", "adoquin", "andesita", "tablas", "tablas", "toba"};

        static Estilo de(long semilla, Tejado elegido, TipoEdificio tipoElegido) {
            Random r = new Random(semilla ^ 0x2545F4914F6CDD1DL);
            Estilo e = new Estilo();
            String[] m = MADERAS[r.nextInt(MADERAS.length)];
            e.poste = m[0];
            e.viga = m[1];
            e.madera = m[2];
            e.panel = PANELES[r.nextInt(PANELES.length)];
            e.bajo = BAJOS[r.nextInt(BAJOS.length)];
            e.zocalo = r.nextBoolean() ? "minecraft:stone_bricks" : "minecraft:cobblestone";
            Tejado[] ts = Tejado.values();
            Tejado azar = ts[1 + r.nextInt(ts.length - 1)];
            e.tejado = elegido == null || elegido == Tejado.AZAR ? azar : elegido;
            e.contraventanas = r.nextInt(100) < 60;
            e.flores = r.nextInt(100) < 65;
            e.pinaculos = r.nextInt(100) < 70;
            e.buhardillas = r.nextInt(100) < 60;
            e.ventanaDoble = r.nextBoolean();
            // tipo de edificio (al azar: sobre todo casas)
            TipoEdificio t = tipoElegido;
            if (t == null || t == TipoEdificio.AZAR) {
                int q = r.nextInt(100);
                t = q < 40 ? TipoEdificio.CASA : q < 52 ? TipoEdificio.TABERNA : q < 62 ? TipoEdificio.HERRERIA : q < 74 ? TipoEdificio.GRANERO
                        : q < 84 ? TipoEdificio.TORRE : q < 92 ? TipoEdificio.CAPILLA : TipoEdificio.MERCADO;
            }
            e.tipo = t;
            switch (t) {
                case TABERNA -> { e.bajo = r.nextBoolean() ? "piedra" : "adoquin"; e.ventanaDoble = true; }
                case HERRERIA -> { e.bajo = r.nextBoolean() ? "adoquin" : "andesita"; e.flores = false; }
                case GRANERO -> { e.bajo = "tablas"; e.panel = e.tablas(); e.flores = false; e.contraventanas = r.nextBoolean(); e.buhardillas = false; }
                case TORRE -> {
                    e.bajo = r.nextBoolean() ? "piedra" : "toba";
                    e.panel = null; e.poste = e.bajo.equals("toba") ? "minecraft:tuff_bricks" : "minecraft:stone_bricks";
                    e.flores = false; e.contraventanas = false; e.buhardillas = false;
                    if (elegido == null || elegido == Tejado.AZAR) e.tejado = r.nextBoolean() ? Tejado.PIZARRA : Tejado.PIEDRA;
                }
                case CAPILLA -> {
                    e.bajo = "andesita"; e.panel = null; e.poste = "minecraft:polished_andesite";
                    e.flores = false; e.contraventanas = false; e.buhardillas = false;
                }
                case MERCADO -> { e.buhardillas = false; }
                case BANCO -> {
                    e.bajo = "piedra"; e.panel = null; e.poste = "minecraft:chiseled_stone_bricks";
                    e.flores = false; e.contraventanas = false; e.buhardillas = false;
                    if (elegido == null || elegido == Tejado.AZAR) e.tejado = r.nextBoolean() ? Tejado.PIZARRA : Tejado.AZUL;
                }
                default -> { }
            }
            // silueta y fachada: lo que de verdad hace que dos casas no se parezcan
            int q = r.nextInt(100);
            e.forma = switch (t) {
                case TORRE -> FormaTejado.CONO;
                case BANCO -> FormaTejado.CUATRO_AGUAS;
                case CAPILLA -> q < 80 ? FormaTejado.DOS_AGUAS : FormaTejado.MEDIA_CADERA;
                case GRANERO -> q < 60 ? FormaTejado.MANSARDA : FormaTejado.DOS_AGUAS;
                case TABERNA -> q < 40 ? FormaTejado.CUATRO_AGUAS : q < 75 ? FormaTejado.DOS_AGUAS : FormaTejado.MEDIA_CADERA;
                case MERCADO -> q < 50 ? FormaTejado.CUATRO_AGUAS : FormaTejado.DOS_AGUAS;
                case HERRERIA -> q < 60 ? FormaTejado.DOS_AGUAS : FormaTejado.MEDIA_CADERA;
                default -> q < 40 ? FormaTejado.DOS_AGUAS : q < 65 ? FormaTejado.CUATRO_AGUAS : q < 88 ? FormaTejado.MEDIA_CADERA : FormaTejado.MANSARDA;
            };
            e.voladizo = switch (t) { case CASA -> r.nextInt(100) < 50; case TABERNA -> r.nextInt(100) < 65; case MERCADO -> r.nextInt(100) < 30; default -> false; };
            e.chimeneaExterior = switch (t) { case CASA -> r.nextInt(100) < 35; case TABERNA -> r.nextInt(100) < 50; case HERRERIA -> r.nextInt(100) < 75; default -> false; };
            e.balcon = (t == TipoEdificio.CASA || t == TipoEdificio.TABERNA) && r.nextInt(100) < 40;
            e.puertaLateral = r.nextInt(100) < 35;
            e.ritmoAlterno = t != TipoEdificio.CAPILLA && r.nextInt(100) < 30;
            e.octogono = t == TipoEdificio.TORRE && r.nextInt(100) < 75;
            e.hiedra = r.nextInt(100) < 45;
            e.torreon = switch (t) { case CASA -> r.nextInt(100) < 30; case TABERNA -> r.nextInt(100) < 45; case CAPILLA -> true; case MERCADO -> r.nextInt(100) < 25; case BANCO -> r.nextInt(100) < 50; default -> false; };
            if (e.forma != FormaTejado.DOS_AGUAS && e.forma != FormaTejado.MEDIA_CADERA) e.buhardillas = e.buhardillas && e.forma == FormaTejado.MANSARDA;
            return e;
        }

        /** ¿Los postes son troncos? (en la torre y la capilla son de piedra) */
        boolean posteTronco() {
            return poste.endsWith("_log");
        }

        /** Panel de los pisos altos (en la torre y la capilla, la misma piedra de abajo). */
        String panel(int x, int y, int z) {
            return panel != null ? panel : paredBaja(x, y, z);
        }

        String posteY() {
            return posteTronco() ? poste + "[axis=y]" : poste;
        }

        /** Viga tumbada a lo largo de un muro que mira hacia d. */
        String viga(int d) {
            if (!posteTronco()) return poste;
            return viga + "[axis=" + (DX[d] != 0 ? "z" : "x") + "]";
        }

        String tablas() {
            return "minecraft:" + madera + "_planks";
        }

        String esc(int dir, boolean arriba) {
            return "minecraft:" + madera + "_stairs[facing=" + DIR[dir] + ",half=" + (arriba ? "top" : "bottom") + ",shape=straight,waterlogged=false]";
        }

        String losa() {
            return "minecraft:" + madera + "_slab[type=bottom,waterlogged=false]";
        }

        String valla() {
            return "minecraft:" + madera + "_fence";
        }

        String trampilla(int dir, boolean abierta, boolean arriba) {
            return "minecraft:" + madera + "_trapdoor[facing=" + DIR[dir] + ",half=" + (arriba ? "top" : "bottom") + ",open=" + abierta + ",powered=false,waterlogged=false]";
        }

        String puerta(int dir, boolean arriba, boolean derecha) {
            return "minecraft:" + madera + "_door[facing=" + DIR[dir] + ",half=" + (arriba ? "upper" : "lower") + ",hinge=" + (derecha ? "right" : "left") + ",open=false,powered=false]";
        }

        /** Pared de la planta baja. */
        String paredBaja(int x, int y, int z) {
            double h = Ruido.azar(x * 3 + y, z, y * 7L);
            return switch (bajo) {
                case "adoquin" -> h < 0.15 ? "minecraft:mossy_cobblestone" : h < 0.3 ? "minecraft:andesite" : "minecraft:cobblestone";
                case "andesita" -> h < 0.45 ? "minecraft:andesite" : h < 0.75 ? "minecraft:polished_andesite" : "minecraft:stone";
                case "tablas" -> tablas();
                case "toba" -> h < 0.3 ? "minecraft:tuff_bricks" : h < 0.45 ? "minecraft:tuff" : "minecraft:polished_tuff";
                default -> h < 0.18 ? "minecraft:cracked_stone_bricks" : h < 0.3 ? "minecraft:mossy_stone_bricks" : "minecraft:stone_bricks";
            };
        }

        String zocalo(int x, int z) {
            double h = Ruido.azar(x, z, 99);
            if (zocalo.contains("cobble")) return h < 0.25 ? "minecraft:mossy_cobblestone" : "minecraft:cobblestone";
            return h < 0.2 ? "minecraft:mossy_stone_bricks" : h < 0.35 ? "minecraft:cracked_stone_bricks" : "minecraft:stone_bricks";
        }
    }

    // ------------------------------------------------------------------------------------------------
    /** Lienzo: bloques por posición, el último que se pone gana. */
    private static final class Lienzo {
        final Map<Long, String> m = new LinkedHashMap<>();

        static long k(int x, int y, int z) {
            return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | ((y + 2048) & 0xFFF);
        }

        void pon(int x, int y, int z, String s) {
            m.put(k(x, y, z), s);
        }

        String ver(int x, int y, int z) {
            return m.get(k(x, y, z));
        }

        void quita(int x, int y, int z) {
            m.remove(k(x, y, z));
        }

        void volcar(List<Bloque> out) {
            for (Map.Entry<Long, String> e : m.entrySet()) {
                long v = e.getKey();
                int x = (int) (v >> 38);
                x = (x << 6) >> 6;
                int z = (int) ((v >> 12) & 0x3FFFFFF);
                z = (z << 6) >> 6;
                int y = (int) (v & 0xFFF) - 2048;
                out.add(new Bloque(x, y, z, e.getValue()));
            }
        }
    }

    /** Datos calculados de la planta. */
    private static final class Mapa {
        final Plano p;
        final int minX, minZ, w, d;
        final int[] pisos;           // pisos de cada columna (0 = fuera)
        final int[] techo;           // altura del primer bloque de tejado sobre los muros
        final int[] tejadoPropio;    // altura del tejado sobre la columna (muros), MIN si no hay
        final int[] alero;           // altura del alero/vuelo de algún rectángulo, MIN si no hay
        final int[] miraPropio, miraAlero; // dirección de la escalera (hacia la cumbrera), -1 = cumbrera
        final int[] rectPropio;
        static final int NADA = Integer.MIN_VALUE;

        /** Columnas bajo un piso volado (en la planta baja quedan fuera; arriba, dentro). */
        final boolean[] volado;

        Mapa(Plano p) {
            this(p, null);
        }

        Mapa(Plano p, Estilo est) {
            this.p = p;
            int ax = Integer.MAX_VALUE, az = Integer.MAX_VALUE, bx = Integer.MIN_VALUE, bz = Integer.MIN_VALUE;
            for (Rect r : p.rects) {
                ax = Math.min(ax, r.x0); az = Math.min(az, r.z0);
                bx = Math.max(bx, r.x1); bz = Math.max(bz, r.z1);
            }
            minX = ax - 4; minZ = az - 4;
            w = bx - ax + 9; d = bz - az + 9;
            pisos = new int[w * d];
            techo = new int[w * d];
            tejadoPropio = new int[w * d];
            alero = new int[w * d];
            miraPropio = new int[w * d];
            miraAlero = new int[w * d];
            rectPropio = new int[w * d];
            volado = new boolean[w * d];
            FormaTejado forma = est == null ? FormaTejado.DOS_AGUAS : est.forma;
            java.util.Arrays.fill(tejadoPropio, NADA);
            java.util.Arrays.fill(alero, NADA);
            java.util.Arrays.fill(rectPropio, -1);
            // torre octogonal: sin las esquinas
            java.util.Set<Long> recorte = new java.util.HashSet<>();
            if (est != null && est.octogono) {
                for (Rect r : p.rects) {
                    if (r.ancho() < 5 || r.largo() < 5) continue;
                    int[][] esq = {{r.x0, r.z0, 1, 1}, {r.x1, r.z0, -1, 1}, {r.x0, r.z1, 1, -1}, {r.x1, r.z1, -1, -1}};
                    for (int[] c : esq) {
                        recorte.add(clave(c[0], c[1]));
                        recorte.add(clave(c[0] + c[2], c[1]));
                        recorte.add(clave(c[0], c[1] + c[3]));
                    }
                }
            }
            for (int i = 0; i < p.rects.size(); i++) {
                Rect r = p.rects.get(i);
                int top = p.base + r.pisos * ALTO_PISO;
                boolean enX = cumbreraX(r, p);
                int mediaAncho = ((enX ? r.largo() : r.ancho()) + 1) / 2;
                for (int x = r.x0 - 1; x <= r.x1 + 1; x++) {
                    for (int z = r.z0 - 1; z <= r.z1 + 1; z++) {
                        int idx = idx(x, z);
                        boolean dentro = r.contiene(x, z) && !recorte.contains(clave(x, z));
                        // distancia al alero (a lo ancho) y a los extremos (a lo largo)
                        int dc, da, mira;
                        if (enX) {
                            int a = z - (r.z0 - 1), b = (r.z1 + 1) - z;
                            dc = Math.min(a, b);
                            mira = a < b ? 2 : a > b ? 0 : -1;
                            da = Math.min(x - (r.x0 - 1), (r.x1 + 1) - x);
                        } else {
                            int a = x - (r.x0 - 1), b = (r.x1 + 1) - x;
                            dc = Math.min(a, b);
                            mira = a < b ? 1 : a > b ? 3 : -1;
                            da = Math.min(z - (r.z0 - 1), (r.z1 + 1) - z);
                        }
                        int dist = switch (forma) {
                            case CUATRO_AGUAS -> Math.min(dc, da);
                            case MEDIA_CADERA -> Math.min(dc, da + Math.max(1, mediaAncho - 2));
                            case MANSARDA -> dc <= 2 ? dc * 2 : 4 + (dc - 2) / 2;
                            case CONO -> Math.min(dc, da) * 2;
                            default -> dc;
                        };
                        int h = top - 1 + dist;
                        if (dentro) {
                            if (r.pisos > pisos[idx]) { pisos[idx] = r.pisos; techo[idx] = top; }
                            if (h > tejadoPropio[idx]) { tejadoPropio[idx] = h; miraPropio[idx] = mira; rectPropio[idx] = i; }
                        } else if (h > alero[idx]) {
                            alero[idx] = h;
                            miraAlero[idx] = mira;
                        }
                    }
                }
            }
            // pisos volados: en los lados largos, la planta baja va un bloque hacia dentro
            if (est != null && est.voladizo) {
                for (Rect r : p.rects) {
                    if (r.pisos < 2 || r.ancho() < 5 || r.largo() < 5) continue;
                    boolean enX = cumbreraX(r, p);
                    for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
                        boolean borde = enX ? (z == r.z0 || z == r.z1) : (x == r.x0 || x == r.x1);
                        if (!borde) continue;
                        int ox = enX ? x : (x == r.x0 ? x - 1 : x + 1), oz = enX ? (z == r.z0 ? z - 1 : z + 1) : z;
                        if (f(ox, oz) == 0 && f(x, z) >= 2) volado[idx(x, z)] = true;
                    }
                }
            }
        }

        boolean volado(int x, int z) {
            return en(x, z) && volado[idx(x, z)];
        }

        /** Pisos de la columna vistos desde el piso k (en la planta baja, lo volado cuenta como fuera). */
        int fk(int x, int z, int k) {
            return k == 0 && volado(x, z) ? 0 : f(x, z);
        }

        int idx(int x, int z) {
            return (x - minX) * d + (z - minZ);
        }

        boolean en(int x, int z) {
            return x >= minX && z >= minZ && x < minX + w && z < minZ + d;
        }

        int f(int x, int z) {
            return en(x, z) ? pisos[idx(x, z)] : 0;
        }

        int top(int x, int z) {
            return en(x, z) ? techo[idx(x, z)] : NADA;
        }

        int propio(int x, int z) {
            return en(x, z) ? tejadoPropio[idx(x, z)] : NADA;
        }

        int alero(int x, int z) {
            return en(x, z) ? alero[idx(x, z)] : NADA;
        }

        /** Altura del tejado más alto que hay sobre la columna (propio o alero). */
        int cubierta(int x, int z) {
            if (!en(x, z)) return NADA;
            int i = idx(x, z);
            return Math.max(f(x, z) > 0 ? tejadoPropio[i] : NADA, alero[i]);
        }

        /** Esquina hacia dentro (en L): no da afuera por ningún lado, pero sí por una diagonal. */
        boolean concavo(int x, int z, int k) {
            if (fk(x, z, k) <= k) return false;
            for (int dd = 0; dd < 4; dd++) if (frente(x, z, k, dd)) return false;
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) if (fk(x + a, z + b, k) <= k) return true;
            return false;
        }

        /** ¿La columna es muro de la cara d en el piso k? (da afuera por d, o es la esquina en L de esa cara). */
        boolean lado(int x, int z, int k, int dd) {
            if (frente(x, z, k, dd)) return true;
            if (!concavo(x, z, k)) return false;
            int lx = DZ[dd] != 0 ? 1 : 0, lz = DX[dd] != 0 ? 1 : 0;
            for (int s = -1; s <= 1; s += 2) if (fk(x + DX[dd] + lx * s, z + DZ[dd] + lz * s, k) <= k) return true;
            return false;
        }

        boolean frente(int x, int z, int k, int dd) {
            return fk(x, z, k) > k && fk(x + DX[dd], z + DZ[dd], k) <= k;
        }
    }

    /** Un tramo recto de muro: columnas a lo largo de la cara dd en el piso k. */
    private record Tramo(int dd, int k, int linea, int a, int b, int[] postes) {
        int x(int t) {
            return DZ[dd] != 0 ? t : linea;
        }

        int z(int t) {
            return DZ[dd] != 0 ? linea : t;
        }
    }

    private static List<Tramo> tramos(Mapa m, int k) {
        List<Tramo> out = new ArrayList<>();
        for (int dd = 0; dd < 4; dd++) {
            boolean horizontal = DZ[dd] != 0; // el muro corre a lo largo de x
            Map<Integer, List<Integer>> lineas = new HashMap<>();
            for (int x = m.minX; x < m.minX + m.w; x++) {
                for (int z = m.minZ; z < m.minZ + m.d; z++) {
                    if (!m.lado(x, z, k, dd)) continue;
                    lineas.computeIfAbsent(horizontal ? z : x, q -> new ArrayList<>()).add(horizontal ? x : z);
                }
            }
            for (Map.Entry<Integer, List<Integer>> e : lineas.entrySet()) {
                List<Integer> ts = e.getValue();
                ts.sort(Integer::compare);
                int ini = ts.get(0), prev = ini;
                for (int i = 1; i <= ts.size(); i++) {
                    if (i < ts.size() && ts.get(i) == prev + 1) { prev = ts.get(i); continue; }
                    int len = prev - ini + 1;
                    int n = Math.max(1, (int) Math.ceil((len - 1) / 5.0));
                    int[] postes = new int[n + 1];
                    for (int j = 0; j <= n; j++) postes[j] = ini + (int) Math.round(j * (len - 1) / (double) n);
                    out.add(new Tramo(dd, k, e.getKey(), ini, prev, postes));
                    if (i < ts.size()) { ini = ts.get(i); prev = ini; }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------
    public static Resultado generar(Plano p) {
        Resultado res = new Resultado();
        Estilo e = Estilo.de(p.semilla, p.tejado, p.tipo);
        if (p.rects.isEmpty()) {
            Lienzo L = new Lienzo();
            porches(null, e, L, p, res);
            L.volcar(res.bloques);
            return res;
        }
        Mapa m = new Mapa(p, e);
        Lienzo L = new Lienzo();
        int maxPisos = 0;
        for (Rect r : p.rects) maxPisos = Math.max(maxPisos, r.pisos);

        // postes por piso (y los tramos para ventanas)
        List<List<Tramo>> porPiso = new ArrayList<>();
        Set<Long> postes = new HashSet<>();
        for (int k = 0; k < maxPisos; k++) {
            List<Tramo> ts = tramos(m, k);
            porPiso.add(ts);
            for (Tramo t : ts) for (int q : t.postes) postes.add(Lienzo.k(t.x(q), k, t.z(q)));
        }

        // 1) suelos, muros y vigas
        for (int x = m.minX; x < m.minX + m.w; x++) {
            for (int z = m.minZ; z < m.minZ + m.d; z++) {
                int F = m.f(x, z);
                if (F == 0) continue;
                res.cimientos.add(new int[]{x, z});
                for (int k = 0; k < F; k++) {
                    int y0 = p.base + k * ALTO_PISO;
                    if (k == 0 && m.volado(x, z)) {
                        // bajo el piso volado: hueco abierto (el piso de arriba hace de techo)
                        for (int dy = 1; dy < ALTO_PISO; dy++) L.pon(x, y0 + dy, z, "minecraft:air");
                        continue;
                    }
                    int cara = -1;
                    for (int dd = 0; dd < 4; dd++) if (m.lado(x, z, k, dd)) { cara = cara < 0 ? dd : cara; }
                    if (cara < 0) {
                        L.pon(x, y0, z, e.tablas());
                        for (int dy = 1; dy < ALTO_PISO; dy++) L.pon(x, y0 + dy, z, "minecraft:air");
                        continue;
                    }
                    boolean poste = postes.contains(Lienzo.k(x, k, z));
                    int caras = 0;
                    for (int dd = 0; dd < 4; dd++) if (m.frente(x, z, k, dd)) caras++;
                    if (caras >= 2 || caras == 0) poste = true; // esquinas (hacia fuera o en L)
                    if (k == 0) L.pon(x, y0, z, poste ? e.zocalo : e.zocalo(x, z));
                    else L.pon(x, y0, z, poste ? e.posteY() : e.viga(cara));
                    for (int dy = 1; dy < ALTO_PISO; dy++) {
                        String s;
                        if (poste) s = e.posteY();
                        else if (k == 0 && e.tipo == TipoEdificio.MERCADO) {
                            // puesto abierto: mostrador bajo y hueco hasta la viga
                            s = dy == 1 ? (Ruido.azar(x, z, 17) < 0.5 ? "minecraft:barrel[facing=up,open=false]" : e.esc(cara, true))
                                    : dy == ALTO_PISO - 1 ? e.viga(cara) : "minecraft:air";
                        }
                        else if (k == 0) s = e.paredBaja(x, y0 + dy, z);
                        else s = e.panel(x, y0 + dy, z);
                        L.pon(x, y0 + dy, z, s);
                    }
                }
            }
        }

        // 2) tejado, desván y hastiales
        tejado(m, e, L, porPiso);

        // 3) ventanas, contraventanas, jardineras y ménsulas
        int[] puerta = elegirPuerta(m, porPiso.get(0), e.puertaLateral);
        for (List<Tramo> ts : porPiso) for (Tramo t : ts) ventanas(m, e, L, t, puerta);

        // 4) puerta
        if (puerta != null && e.tipo != TipoEdificio.MERCADO) puerta(m, e, L, puerta, res);
        if (puerta != null) objetos(m, e, L, puerta, res);

        // 5) escalera de mano, faroles, chimenea, buhardillas
        escalera(m, e, L, puerta);
        interior(m, e, L, puerta, res);
        if (res.npcs.isEmpty()) npcCentro(m, e, L, res);
        for (Rect r : p.rects) {
            int cx = (r.x0 + r.x1) / 2, cz = (r.z0 + r.z1) / 2;
            for (int k = 0; k < r.pisos; k++) {
                int y = p.base + k * ALTO_PISO + ALTO_PISO - 1;
                if ("minecraft:air".equals(L.ver(cx, y, cz))) L.pon(cx, y, cz, "minecraft:lantern[hanging=true,waterlogged=false]");
            }
        }
        if (e.buhardillas) buhardillas(m, e, L);
        if (e.chimeneaExterior) chimeneaExterior(m, e, L, puerta, res);
        else chimenea(m, e, L, puerta);
        if (e.torreon) torreon(m, e, L, puerta, res);
        porches(m, e, L, p, res);
        if (e.hiedra) hiedra(m, L);
        res.puerta = puerta == null ? null : new int[]{puerta[0], puerta[1], puerta[2]};
        entorno(m, e, puerta, res);

        L.volcar(res.bloques);
        return res;
    }

    private static void tejado(Mapa m, Estilo e, Lienzo L, List<List<Tramo>> porPiso) {
        Plano p = m.p;
        boolean dosAguas = e.forma == FormaTejado.DOS_AGUAS;
        for (int x = m.minX; x < m.minX + m.w; x++) {
            for (int z = m.minZ; z < m.minZ + m.d; z++) {
                int i = m.idx(x, z);
                int F = m.f(x, z);
                int h0 = m.cubierta(x, z);
                if (h0 == Mapa.NADA) continue;
                // escalera mirando hacia el vecino más alto (sirve para cualquier forma de tejado)
                int miraGen = -1, mejor = h0;
                int minVecino = Integer.MAX_VALUE;
                for (int dd = 0; dd < 4; dd++) {
                    int hv = m.cubierta(x + DX[dd], z + DZ[dd]);
                    if (hv == Mapa.NADA) hv = h0 - 1;
                    if (hv > mejor) { mejor = hv; miraGen = dd; }
                    minVecino = Math.min(minVecino, hv);
                }
                if (F > 0) {
                    int top = m.techo[i], h = m.tejadoPropio[i];
                    // desván / hastial bajo el tejado
                    boolean muro = false;
                    int cara = -1;
                    for (int dd = 0; dd < 4; dd++) if (m.lado(x, z, F - 1, dd)) { muro = true; if (cara < 0) cara = dd; }
                    for (int y = top; y < h; y++) {
                        String s;
                        if (!muro) s = y == top ? e.tablas() : "minecraft:air";
                        else s = hastial(porPiso.get(F - 1), e, x, z, cara, top, h, y);
                        L.pon(x, y, z, s);
                    }
                    String[] v = e.tejado.variante(x, z, p.semilla);
                    int mira = dosAguas ? m.miraPropio[i] : (h == h0 ? miraGen : -1);
                    L.pon(x, h, z, mira < 0 ? "minecraft:" + v[1] : escalera(v[0], mira));
                    // tejado empinado (mansarda, cono): rellenar el escalón hasta el vecino más bajo
                    if (h == h0) for (int y = Math.max(minVecino + 1, top); y < h; y++) L.pon(x, y, z, "minecraft:" + v[1]);
                    // pináculo en la punta de los tejados a cuatro aguas y conos
                    if (!dosAguas && mira < 0 && h == h0 && minVecino < h && e.pinaculos) L.pon(x, h + 1, z, e.valla());
                }
                int a = m.alero[i];
                if (a != Mapa.NADA && (F == 0 || a > m.tejadoPropio[i])) {
                    int mira = dosAguas ? m.miraAlero[i] : (a == h0 ? miraGen : -1);
                    L.pon(x, a, z, mira < 0 ? e.tablas() : e.esc(mira, false));
                    if (F == 0 && a == h0) for (int y = minVecino + 1; y < a; y++) L.pon(x, y, z, e.tablas());
                    if (dosAguas && mira < 0 && F == 0 && e.pinaculos) L.pon(x, a + 1, z, e.valla());
                }
            }
        }
    }

    private static String escalera(String base, int mira) {
        return "minecraft:" + base + "_stairs[facing=" + DIR[mira] + ",half=bottom,shape=straight,waterlogged=false]";
    }

    /** Bloque del hastial (triángulo de entramado bajo el tejado) en la columna de muro. */
    private static String hastial(List<Tramo> tramos, Estilo e, int x, int z, int cara, int top, int h, int y) {
        int along = DZ[cara] != 0 ? x : z, linea = DZ[cara] != 0 ? z : x;
        Tramo t = null;
        for (Tramo q : tramos) if (q.dd == cara && q.linea == linea && along >= q.a && along <= q.b) t = q;
        if (t == null) return e.panel(x, y, z);
        for (int q : t.postes) if (q == along) return e.posteY();
        if (y == top) return e.viga(cara);
        int centro = (t.a + t.b) / 2;
        int dist = Math.abs(along - centro);
        if (dist == 0 && y > top && y < h - 1 && h - top >= 3) return "minecraft:glass_pane";
        if (e.ventanaDoble && dist == 1 && y == top + 1 && h - top >= 4) return e.tipo == TipoEdificio.CAPILLA ? "minecraft:yellow_stained_glass_pane" : "minecraft:glass_pane";
        if (dist == 0 && e.tipo == TipoEdificio.CAPILLA && y > top && y < h - 1 && h - top >= 3) return "minecraft:light_blue_stained_glass_pane";
        return e.panel(x, y, z);
    }

    /** Ventanas en cada tramo entre postes, con sus adornos por fuera. */
    private static void ventanas(Mapa m, Estilo e, Lienzo L, Tramo t, int[] puerta) {
        int y0 = m.p.base + t.k * ALTO_PISO;
        int dd = t.dd;
        for (int j = 0; j + 1 < t.postes.length; j++) {
            int a = t.postes[j], b = t.postes[j + 1];
            int ancho = b - a - 1;
            if (ancho < 1) continue;
            int vw = ancho % 2 == 0 ? 2 : (ancho >= 5 ? 3 : 1);
            if (e.tipo == TipoEdificio.TORRE) vw = 1;
            if (e.tipo == TipoEdificio.CAPILLA) vw = Math.min(vw, 2);
            if (e.tipo == TipoEdificio.MERCADO && t.k == 0) continue;
            if (e.tipo == TipoEdificio.GRANERO && (t.k > 0 || j % 2 == 1)) continue;
            int ini = a + 1 + (ancho - vw) / 2;
            // la puerta ocupa su tramo
            if (puerta != null && t.k == 0 && dd == puerta[2]) {
                int pa = DZ[dd] != 0 ? puerta[0] : puerta[1];
                int linea = DZ[dd] != 0 ? puerta[1] : puerta[0];
                if (linea == t.linea && pa >= a && pa <= b) continue;
            }
            boolean ok = true;
            for (int q = ini; q < ini + vw; q++) {
                int x = t.x(q), z = t.z(q);
                if (!m.frente(x, z, t.k, dd)) { ok = false; break; }
                int ox = x + DX[dd], oz = z + DZ[dd];
                int cub = m.cubierta(ox, oz);
                // delante no puede haber un tejado vecino que tape la ventana
                if (m.fk(ox, oz, t.k) > 0 && cub >= y0 + 1) ok = false;
                if (m.fk(ox, oz, t.k) == 0 && cub != Mapa.NADA && cub >= y0 + 1 && cub <= y0 + 3) ok = false;
            }
            if (!ok) continue;
            boolean afuera = true;
            for (int q = ini - 1; q <= ini + vw; q++) if (m.fk(t.x(q) + DX[dd], t.z(q) + DZ[dd], t.k) > 0) afuera = false;
            // balcón en el primer piso, en el tramo central de la fachada de la puerta
            int central = (t.postes.length - 1) / 2;
            if (e.balcon && t.k == 1 && puerta != null && dd == puerta[2] && j == central && afuera && balcon(m, e, L, t, a, b)) continue;
            // ritmo alterno: un tramo sí y otro no (dejando al menos una ventana por muro)
            if (e.ritmoAlterno && t.postes.length > 2 && j % 2 == 1) continue;
            String vidrio = switch (e.tipo) {
                case TORRE, BANCO -> "minecraft:iron_bars";
                case CAPILLA -> "minecraft:light_blue_stained_glass_pane";
                default -> "minecraft:glass_pane";
            };
            for (int q = ini; q < ini + vw; q++) {
                int x = t.x(q), z = t.z(q);
                if (e.tipo == TipoEdificio.CAPILLA) L.pon(x, y0 + 1, z, "minecraft:yellow_stained_glass_pane"); // vidriera alta
                L.pon(x, y0 + 2, z, vidrio);
                L.pon(x, y0 + 3, z, e.tipo == TipoEdificio.GRANERO ? e.paredBaja(x, y0 + 3, z) : vidrio);
                if (!afuera || e.tipo == TipoEdificio.CAPILLA || e.tipo == TipoEdificio.TORRE) continue;
                int ox = x + DX[dd], oz = z + DZ[dd];
                L.pon(ox, y0 + 1, oz, e.flores ? "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]" : e.esc((dd + 2) % 4, true));
            }
            if (afuera && e.contraventanas && e.tipo != TipoEdificio.GRANERO) {
                for (int q : new int[]{ini - 1, ini + vw}) {
                    int ox = t.x(q) + DX[dd], oz = t.z(q) + DZ[dd];
                    L.pon(ox, y0 + 2, oz, e.trampilla(dd, true, false));
                    L.pon(ox, y0 + 3, oz, e.trampilla(dd, true, false));
                }
            }
        }
        // ménsulas: bajo el alero (último piso) y en la línea de cada piso alto, junto a los postes
        for (int q : t.postes) {
            int x = t.x(q), z = t.z(q);
            int ox = x + DX[dd], oz = z + DZ[dd];
            if (m.fk(ox, oz, t.k) > 0 || !m.frente(x, z, t.k, dd)) continue;
            int top = m.top(x, z);
            boolean ultimo = top == y0 + ALTO_PISO;
            if (ultimo && m.alero(ox, oz) == top - 1) L.pon(ox, top - 2, oz, e.esc((dd + 2) % 4, true));
            if (t.k > 0) L.pon(ox, y0, oz, e.esc((dd + 2) % 4, true));
            // bajo el piso volado: jabalcón que lo sostiene
            if (t.k == 0 && m.volado(ox, oz)) L.pon(ox, y0 + ALTO_PISO - 1, oz, e.esc((dd + 2) % 4, true));
        }
    }

    /** Balcón de madera de un bloque de fondo en el tramo (a, b): tarima, barandilla, puerta y jabalcones. */
    private static boolean balcon(Mapa m, Estilo e, Lienzo L, Tramo t, int a, int b) {
        int dd = t.dd, y0 = m.p.base + t.k * ALTO_PISO;
        for (int q = a; q <= b; q++) {
            int ox = t.x(q) + DX[dd], oz = t.z(q) + DZ[dd];
            if (m.f(ox, oz) > 0 || m.cubierta(ox, oz) != Mapa.NADA && m.cubierta(ox, oz) <= y0 + 2 && m.cubierta(ox, oz) >= y0) return false;
        }
        int centro = (a + b) / 2;
        for (int q = a; q <= b; q++) {
            int ox = t.x(q) + DX[dd], oz = t.z(q) + DZ[dd];
            L.pon(ox, y0, oz, e.tablas());
            boolean extremo = q == a || q == b;
            L.pon(ox, y0 + 1, oz, extremo ? e.posteY() : (e.flores && q % 3 == 0 ? "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]" : e.valla()));
            if (extremo) L.pon(ox, y0 + 2, oz, "minecraft:lantern[hanging=false,waterlogged=false]");
            L.pon(ox, y0 - 1, oz, e.esc((dd + 2) % 4, true));
        }
        int px = t.x(centro), pz = t.z(centro);
        L.pon(px, y0 + 1, pz, e.puerta(dd, false, false));
        L.pon(px, y0 + 2, pz, e.puerta(dd, true, false));
        return true;
    }

    /** Puerta: {x, z, dirección, ancho}. En la cara pedida; si no hay, en la más larga. */
    private static int[] elegirPuerta(Mapa m, List<Tramo> bajos, boolean lateral) {
        Tramo mejor = null;
        int mejorScore = Integer.MIN_VALUE;
        Rect r0 = m.p.rects.get(0);
        for (Tramo t : bajos) {
            if (t.postes.length < 2) continue;
            int score = (t.b - t.a) + (t.dd == m.p.puerta ? 1000 : 0);
            int cx = t.x((t.a + t.b) / 2), cz = t.z((t.a + t.b) / 2);
            if (r0.contiene(cx, cz)) score += 100;
            if (score > mejorScore) { mejorScore = score; mejor = t; }
        }
        if (mejor == null) return null;
        // el tramo entre postes más cercano al centro del muro, que dé afuera
        int centro = (mejor.a + mejor.b) / 2;
        int[] best = null;
        int bestD = Integer.MAX_VALUE;
        for (int j = 0; j + 1 < mejor.postes.length; j++) {
            int a = mejor.postes[j], b = mejor.postes[j + 1];
            int ancho = b - a - 1;
            if (ancho < 1) continue;
            int pw = ancho >= 4 && ancho % 2 == 0 ? 2 : 1;
            int ini = a + 1 + (ancho - pw) / 2;
            boolean ok = true;
            for (int q = ini; q < ini + pw; q++) {
                if (!m.frente(mejor.x(q), mejor.z(q), 0, mejor.dd)) ok = false;
                if (m.fk(mejor.x(q) + DX[mejor.dd], mejor.z(q) + DZ[mejor.dd], 0) > 0) ok = false;
            }
            if (!ok) continue;
            int dist = Math.abs(ini - centro);
            if (lateral) dist = Math.min(Math.abs(ini - mejor.a), Math.abs(ini - mejor.b)); // puerta hacia un extremo
            if (dist < bestD) { bestD = dist; best = new int[]{mejor.x(ini), mejor.z(ini), mejor.dd, pw}; }
        }
        return best;
    }

    private static void puerta(Mapa m, Estilo e, Lienzo L, int[] pu, Resultado res) {
        int x = pu[0], z = pu[1], dd = pu[2], pw = pu[3];
        int base = m.p.base;
        int ax = DZ[dd] != 0 ? 1 : 0, az = DX[dd] != 0 ? 1 : 0; // a lo largo del muro
        // orden de las hojas para que una doble puerta abra hacia fuera de forma simétrica
        for (int i = 0; i < pw; i++) {
            int px = x + ax * i, pz = z + az * i;
            boolean derecha = pw == 2 && ((i == 1) ^ (dd == 0 || dd == 1));
            L.pon(px, base + 1, pz, e.puerta(dd, false, derecha));
            L.pon(px, base + 2, pz, e.puerta(dd, true, derecha));
            L.pon(px, base + 3, pz, e.viga(dd)); // dintel
            int sx = px + DX[dd], sz = pz + DZ[dd];
            L.pon(sx, base, sz, "minecraft:stone_brick_stairs[facing=" + DIR[(dd + 2) % 4] + ",half=bottom,shape=straight,waterlogged=false]");
            res.cimientos.add(new int[]{sx, sz});
        }
        // tejadillo de losas sobre la puerta, con faroles colgados en los lados
        for (int i = -1; i <= pw; i++) {
            int sx = x + ax * i + DX[dd], sz = z + az * i + DZ[dd];
            if (m.fk(sx, sz, 0) > 0) continue;
            L.pon(sx, base + 4, sz, e.losa());
            if (i == -1 || i == pw) L.pon(sx, base + 3, sz, "minecraft:lantern[hanging=true,waterlogged=false]");
        }
        // cartel colgante de la tienda, saliendo del muro junto a la puerta (como en las aldeas acogedoras)
        String nombre = nombreTienda(e.tipo, m.p.semilla);
        if (nombre != null) {
            int sx = x + ax * (pw + 1) + DX[dd], sz = z + az * (pw + 1) + DZ[dd];
            if (m.fk(sx, sz, 0) == 0 && m.fk(x + ax * (pw + 1), z + az * (pw + 1), 0) > 0)
                L.pon(sx, base + 3, sz, "minecraft:" + e.madera + "_wall_hanging_sign[facing=" + DIR[(dd + 1) % 4] + ",waterlogged=false]|texto=" + nombre + "|detras=" + nombre);
        }
    }

    /** Nombre del cartel de cada negocio (null si no lleva). Cuatro líneas separadas por "/". */
    static String nombreTienda(TipoEdificio t, long semilla) {
        int q = (int) Math.floorMod(semilla >> 7, 4L);
        return switch (t) {
            case TABERNA -> new String[]{"La Taberna/del/Barril Feliz", "Taberna/La Jarra/de Oro", "Taberna/del Ciervo/Dormido", "La Posada/de la/Luna"}[q];
            case BANCO -> "/Banco/Engrasacoins";
            case HERRERIA -> new String[]{"/Herrería", "Herrería/Yunque/y Fuego", "/Herrería/del Martillo", "/La Fragua"}[q];
            case MERCADO -> new String[]{"/Mercado", "Mercado/de la/Plaza", "/Puesto/de Frutas", "/Mercado/del Granjero"}[q];
            case GRANERO -> "/Granero";
            default -> null;
        };
    }

    /** Objetos de cada tipo de edificio junto a la fachada de la puerta. */
    private static void objetos(Mapa m, Estilo e, Lienzo L, int[] pu, Resultado res) {
        int x = pu[0], z = pu[1], dd = pu[2], pw = pu[3];
        int ax = DZ[dd] != 0 ? 1 : 0, az = DX[dd] != 0 ? 1 : 0;
        int y = m.p.base + 1;
        String fuera = DIR[dd];
        String[] lista = switch (e.tipo) {
            case TABERNA -> new String[]{"minecraft:barrel[facing=up,open=false]", "minecraft:barrel[facing=up,open=false]", e.esc((dd + 1) % 4, false), "minecraft:barrel[facing=" + fuera + ",open=false]"};
            case HERRERIA -> new String[]{"minecraft:anvil[facing=" + DIR[(dd + 1) % 4] + "]", "minecraft:blast_furnace[facing=" + fuera + ",lit=false]",
                    "minecraft:grindstone[face=floor,facing=" + fuera + "]", "minecraft:smithing_table", "minecraft:water_cauldron[level=3]"};
            case GRANERO -> new String[]{"minecraft:hay_block[axis=y]", "minecraft:hay_block[axis=x]", "minecraft:composter[level=0]", "minecraft:hay_block[axis=y]"};
            case CAPILLA -> new String[]{"minecraft:bell[attachment=floor,facing=" + DIR[(dd + 1) % 4] + ",powered=false]", "minecraft:potted_white_tulip"};
            case BANCO -> new String[]{"minecraft:chiseled_stone_bricks", "minecraft:chiseled_stone_bricks", "minecraft:potted_azalea_bush", "minecraft:potted_azalea_bush"};
            case MERCADO -> new String[]{"minecraft:barrel[facing=up,open=false]", "minecraft:hay_block[axis=y]", "minecraft:pumpkin", "minecraft:melon",
                    "minecraft:barrel[facing=up,open=false]", "minecraft:white_wool"};
            default -> new String[0];
        };
        // a los dos lados de la puerta, pegados a la fachada por fuera (saltando la columna junto a la puerta)
        int puestos = 0;
        for (int dist = 2; dist < 12 && puestos < lista.length; dist++) {
            for (int lado : new int[]{-1, 1}) {
                if (puestos >= lista.length) break;
                int i = lado < 0 ? -dist : pw - 1 + dist;
                int wx = x + ax * i, wz = z + az * i;
                int ox = wx + DX[dd], oz = wz + DZ[dd];
                if (!m.frente(wx, wz, 0, dd) || m.fk(ox, oz, 0) > 0) continue;
                if (L.ver(ox, y, oz) != null && !L.ver(ox, y, oz).endsWith("air")) continue;
                L.pon(ox, y, oz, lista[puestos++]);
                res.cimientos.add(new int[]{ox, oz});
                if (L.ver(ox, m.p.base, oz) == null) L.pon(ox, m.p.base, oz, e.zocalo(ox, oz));
            }
        }
        // toldos del mercado: lana encima de los mostradores
        if (e.tipo == TipoEdificio.MERCADO) {
            String[] colores = {"white", "yellow", "light_blue", "lime"};
            String color = colores[(int) Math.floorMod(m.p.semilla, 4L)];
            for (int dist = -12; dist < 12 + pw; dist++) {
                int wx = x + ax * dist, wz = z + az * dist;
                int ox = wx + DX[dd], oz = wz + DZ[dd];
                if (!m.frente(wx, wz, 0, dd) || m.fk(ox, oz, 0) > 0) continue;
                L.pon(ox, m.p.base + ALTO_PISO - 1, oz, "minecraft:" + color + "_carpet");
                L.pon(ox, m.p.base + ALTO_PISO - 2, oz, e.trampilla((dd + 2) % 4, false, true));
            }
        }
    }

    /** Escalera de mano pegada a un muro exterior, para subir a los pisos altos. */
    private static void escalera(Mapa m, Estilo e, Lienzo L, int[] puerta) {
        for (Rect r : m.p.rects) {
            if (r.pisos < 2) continue;
            int[] lados = puerta != null ? new int[]{(puerta[2] + 1) % 4, (puerta[2] + 3) % 4, (puerta[2] + 2) % 4} : new int[]{0, 1, 2, 3};
            for (int s : lados) {
                // columna junto al muro s, centrada en ese muro
                int cx = (r.x0 + r.x1) / 2, cz = (r.z0 + r.z1) / 2;
                int wx = s == 1 ? r.x1 : s == 3 ? r.x0 : cx, wz = s == 2 ? r.z1 : s == 0 ? r.z0 : cz;
                if (m.f(wx + DX[s], wz + DZ[s]) != 0) continue;     // el muro tiene que dar afuera en todos los pisos
                int lx = wx - DX[s], lz = wz - DZ[s];
                // no delante de una ventana: un bloque al lado del centro
                lx += DZ[s] != 0 ? 1 : 0;
                lz += DX[s] != 0 ? 1 : 0;
                wx += DZ[s] != 0 ? 1 : 0;
                wz += DX[s] != 0 ? 1 : 0;
                if (!r.contiene(lx, lz) || m.f(lx, lz) < r.pisos) continue;
                int mira = (s + 2) % 4;
                for (int y = m.p.base + 1; y <= m.p.base + (r.pisos - 1) * ALTO_PISO; y++) {
                    L.pon(lx, y, lz, "minecraft:ladder[facing=" + DIR[mira] + ",waterlogged=false]");
                    // detrás, muro macizo (sin ventana)
                    String tras = L.ver(wx, y, wz);
                    if (tras != null && (tras.contains("glass") || tras.contains("air") || tras.contains("bars"))) L.pon(wx, y, wz, e.panel(wx, y, wz));
                }
                return;
            }
        }
    }

    /**
     * Muebles según el tipo: camas y bloques de oficio pegados a los muros, para que los aldeanos
     * se muden (cama + bloque de trabajo) y la casa no esté vacía por dentro.
     */
    /** Si no hubo bloque de oficio: el NPC en el centro de la planta baja, mirando a la puerta. */
    private static void npcCentro(Mapa m, Estilo e, Lienzo L, Resultado res) {
        Rect r = m.p.rects.get(0);
        int y = m.p.base + 1;
        int cx = (r.x0 + r.x1) / 2, cz = (r.z0 + r.z1) / 2;
        for (int a = 0; a <= 2; a++) for (int b = 0; b <= 2; b++) for (int sa : new int[]{1, -1}) for (int sb : new int[]{1, -1}) {
            int x = cx + a * sa, z = cz + b * sb;
            if (!r.contiene(x, z)) continue;
            String v = L.ver(x, y, z), v2 = L.ver(x, y + 1, z);
            boolean libre = (v == null || v.endsWith(":air") || v.contains("carpet")) && (v2 == null || v2.endsWith(":air"));
            if (!libre) continue;
            res.npcs.add(new Npc(e.tipo.oficio(), x, y, z, m.p.puerta));
            return;
        }
    }

    private static void interior(Mapa m, Estilo e, Lienzo L, int[] puerta, Resultado res) {
        Plano p = m.p;
        String[] colores = {"white", "light_gray", "brown", "blue", "green", "cyan", "yellow"};
        String color = colores[(int) Math.floorMod(p.semilla, colores.length)];
        int maxPisos = 0;
        for (Rect r : p.rects) maxPisos = Math.max(maxPisos, r.pisos);
        int pdx = 0, pdz = 0;
        if (puerta != null) { pdx = puerta[0] - DX[puerta[2]]; pdz = puerta[1] - DZ[puerta[2]]; }
        for (int k = 0; k < maxPisos; k++) {
            int y = p.base + k * ALTO_PISO + 1;
            boolean ultimo = k == maxPisos - 1;
            // huecos libres junto a un muro, con el muro en la dirección w
            List<int[]> libres = new ArrayList<>();
            for (int x = m.minX; x < m.minX + m.w; x++) for (int z = m.minZ; z < m.minZ + m.d; z++) {
                if (m.fk(x, z, k) <= k) continue;
                boolean muro = false;
                for (int dd = 0; dd < 4; dd++) if (m.lado(x, z, k, dd)) muro = true;
                if (muro || !"minecraft:air".equals(L.ver(x, y, z)) || !"minecraft:air".equals(L.ver(x, y + 1, z))) continue;
                if (k == 0 && puerta != null && Math.abs(x - pdx) + Math.abs(z - pdz) <= 2) continue;
                boolean escala = false;
                for (int dd = 0; dd < 4; dd++) { String v = L.ver(x + DX[dd], y, z + DZ[dd]); if (v != null && v.contains("ladder")) escala = true; }
                String bajo = L.ver(x, y - 1, z);
                if (escala || bajo == null || bajo.contains("ladder")) continue;
                for (int dd = 0; dd < 4; dd++) {
                    int nx = x + DX[dd], nz = z + DZ[dd];
                    boolean esMuro = false;
                    for (int d2 = 0; d2 < 4; d2++) if (m.lado(nx, nz, k, d2)) esMuro = true;
                    if (esMuro && m.fk(nx, nz, k) > k) { libres.add(new int[]{x, z, dd}); break; }
                }
            }
            if (libres.isEmpty()) continue;
            java.util.Random r = new java.util.Random(p.semilla * 31 + k);
            java.util.Collections.shuffle(libres, r);
            // qué va en este piso
            List<String> cosas = new ArrayList<>();
            int camas = 0;
            switch (e.tipo) {
                case HERRERIA -> { if (k == 0) cosas.addAll(List.of("smithing_table", "blast_furnace", "anvil", "grindstone", "chest", "barrel")); else { camas = 1; cosas.addAll(List.of("chest", "barrel")); } }
                case TABERNA -> { if (k == 0) cosas.addAll(List.of("barrel", "barrel", "brewing_stand", "smoker", "cauldron", "barrel", "mesa", "mesa")); else { camas = 3; cosas.addAll(List.of("chest", "candle")); } }
                case GRANERO -> { cosas.addAll(List.of("composter", "hay", "hay", "hay", "barrel", "hay", "chest")); if (ultimo) camas = 1; }
                case CAPILLA -> { cosas.addAll(List.of("brewing_stand", "lectern", "candle", "candle", "candle", "banco", "banco", "banco", "banco")); if (ultimo && k > 0) camas = 1; }
                case TORRE -> { cosas.addAll(k == 0 ? List.of("fletching_table", "chest", "barrel", "grindstone") : List.of("cartography_table", "chest", "candle")); if (ultimo) camas = 1; }
                case BANCO -> {
                    if (k == 0) cosas.addAll(List.of("mostrador", "mostrador", "mostrador", "gold_block", "chest", "chest", "iron_block", "lectern", "barrel", "gold_block"));
                    else { camas = 1; cosas.addAll(List.of("chest", "chest", "bookshelf", "lectern", "gold_block", "candle")); }
                }
                case MERCADO -> { if (k > 0) { camas = 1; cosas.addAll(List.of("cartography_table", "loom", "barrel", "chest")); } }
                default -> {
                    if (k == 0) cosas.addAll(List.of("crafting_table", "furnace", "barrel", "chest", "mesa", "maceta", "bookshelf", "decorated_pot", "smoker", "maceta2", "bookshelf"));
                    else cosas.addAll(List.of("chest", "bookshelf", "lectern", "maceta", "loom", "decorated_pot", "maceta2", "bookshelf"));
                    camas = (k > 0 || maxPisos == 1) ? 1 + r.nextInt(2) : 0;
                }
            }
            Set<Long> usados = new HashSet<>();
            // camas primero (necesitan dos huecos)
            for (int[] c : libres) {
                if (camas == 0) break;
                int w = c[2], fx = c[0] - DX[w], fz = c[1] - DZ[w];
                if (usados.contains(clave(c[0], c[1])) || usados.contains(clave(fx, fz))) continue;
                if (m.fk(fx, fz, k) <= k || !"minecraft:air".equals(L.ver(fx, y, fz))) continue;
                boolean muroPie = false;
                for (int dd = 0; dd < 4; dd++) if (m.lado(fx, fz, k, dd)) muroPie = true;
                String bajo = L.ver(fx, y - 1, fz);
                if (muroPie || bajo == null || bajo.contains("ladder")) continue;
                L.pon(c[0], y, c[1], "minecraft:" + color + "_bed[facing=" + DIR[w] + ",occupied=false,part=head]");
                L.pon(fx, y, fz, "minecraft:" + color + "_bed[facing=" + DIR[w] + ",occupied=false,part=foot]");
                usados.add(clave(c[0], c[1]));
                usados.add(clave(fx, fz));
                // mesita al lado
                int sx = c[0] + DZ[w], sz = c[1] + DX[w];
                if ("minecraft:air".equals(L.ver(sx, y, sz)) && m.fk(sx, sz, k) > k && !usados.contains(clave(sx, sz))) {
                    boolean muroLado = false;
                    for (int dd = 0; dd < 4; dd++) if (m.lado(sx, sz, k, dd)) muroLado = true;
                    if (!muroLado) { L.pon(sx, y, sz, "minecraft:barrel[facing=up,open=false]"); L.pon(sx, y + 1, sz, "minecraft:candle[candles=1,lit=false,waterlogged=false]"); usados.add(clave(sx, sz)); }
                }
                camas--;
            }
            String clave = switch (e.tipo) {
                case BANCO -> "mostrador"; case TABERNA -> "brewing_stand"; case HERRERIA -> "smithing_table"; case GRANERO -> "composter";
                case TORRE -> k == 0 ? "fletching_table" : "-"; case CAPILLA -> "lectern"; case MERCADO -> "-";
                default -> "crafting_table";
            };
            int i = 0;
            for (int[] c : libres) {
                if (i >= cosas.size()) break;
                if (usados.contains(clave(c[0], c[1]))) continue;
                String fuera = DIR[(c[2] + 2) % 4];
                String cosa = cosas.get(i++);
                String s = switch (cosa) {
                    case "furnace", "smoker", "blast_furnace" -> "minecraft:" + cosa + "[facing=" + fuera + ",lit=false]";
                    case "chest" -> "minecraft:chest[facing=" + fuera + ",type=single,waterlogged=false]";
                    case "barrel" -> "minecraft:barrel[facing=up,open=false]";
                    case "lectern" -> "minecraft:lectern[facing=" + fuera + ",has_book=false,powered=false]";
                    case "anvil" -> "minecraft:anvil[facing=" + DIR[(c[2] + 1) % 4] + "]";
                    case "grindstone" -> "minecraft:grindstone[face=floor,facing=" + fuera + "]";
                    case "loom" -> "minecraft:loom[facing=" + fuera + "]";
                    case "brewing_stand" -> "minecraft:brewing_stand[has_bottle_0=false,has_bottle_1=false,has_bottle_2=false]";
                    case "composter" -> "minecraft:composter[level=0]";
                    case "hay" -> "minecraft:hay_block[axis=y]";
                    case "candle" -> "minecraft:candle[candles=3,lit=false,waterlogged=false]";
                    case "maceta" -> new String[]{"minecraft:potted_fern", "minecraft:potted_azalea_bush", "minecraft:potted_dandelion", "minecraft:potted_oxeye_daisy"}[r.nextInt(4)];
                    case "maceta2" -> new String[]{"minecraft:potted_flowering_azalea_bush", "minecraft:potted_cornflower", "minecraft:potted_lily_of_the_valley", "minecraft:potted_spruce_sapling"}[r.nextInt(4)];
                    case "banco" -> e.esc(c[2], false);
                    case "mesa" -> e.valla();
                    case "mostrador" -> "engrasacoins:banco[facing=" + fuera + "]";
                    default -> "minecraft:" + cosa;
                };
                L.pon(c[0], y, c[1], s);
                if (cosa.equals(clave) && res.npcs.isEmpty()) {
                    // el NPC se pone delante de su bloque de oficio, mirándolo
                    int nx = c[0] - DX[c[2]], nz = c[1] - DZ[c[2]];
                    res.npcs.add(new Npc(e.tipo.oficio(), nx, y, nz, c[2]));
                    usados.add(clave(nx, nz));
                }
                if (cosa.equals("mesa")) L.pon(c[0], y + 1, c[1], "minecraft:" + e.madera + "_pressure_plate[powered=false]");
                if (cosa.equals("hay") && r.nextBoolean()) L.pon(c[0], y + 1, c[1], "minecraft:hay_block[axis=y]");
                if (cosa.equals("candle") && e.tipo == TipoEdificio.CAPILLA) L.pon(c[0], y, c[1], "minecraft:candle[candles=4,lit=false,waterlogged=false]");
                usados.add(clave(c[0], c[1]));
            }
            // alfombra en el centro de cada rectángulo
            for (Rect q : p.rects) {
                if (q.pisos <= k) continue;
                int cx = (q.x0 + q.x1) / 2, cz = (q.z0 + q.z1) / 2;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    int x = cx + a, z = cz + b;
                    if (q.ancho() < 5 && a != 0 || q.largo() < 5 && b != 0) continue;
                    if (usados.contains(clave(x, z)) || !"minecraft:air".equals(L.ver(x, y, z))) continue;
                    String bajo = L.ver(x, y - 1, z);
                    if (bajo == null || bajo.contains("ladder")) continue;
                    String[] segundos = {"white", "light_gray", "brown", "yellow"};
                    L.pon(x, y, z, "minecraft:" + ((a + b) % 2 == 0 ? color : segundos[(int) Math.floorMod(p.semilla >> 3, 4L)]) + "_carpet");
                }
            }
        }
    }

    /** Buhardillas en los faldones largos que dan afuera. */
    private static void buhardillas(Mapa m, Estilo e, Lienzo L) {
        String esc = null;
        for (Rect r : m.p.rects) {
            int top = m.p.base + r.pisos * ALTO_PISO;
            boolean enX = cumbreraX(r, m.p);
            int largo = enX ? r.ancho() : r.largo();
            int fondo = enX ? r.largo() : r.ancho();
            if (largo < 7 || fondo < 5) continue;
            int[] lados = enX ? new int[]{0, 2} : new int[]{1, 3};
            for (int s : lados) {
                int c = enX ? (r.x0 + r.x1) / 2 : (r.z0 + r.z1) / 2;
                int wl = s == 0 ? r.z0 : s == 2 ? r.z1 : s == 1 ? r.x1 : r.x0; // línea del muro
                boolean ok = true;
                for (int q = c - 1; q <= c + 1 && ok; q++) {
                    for (int prof = -1; prof <= 2; prof++) {
                        int x = enX ? q : wl - DX[s] * prof, z = enX ? wl - DZ[s] * prof : q;
                        if (prof < 0) { if (m.f(x, z) != 0) ok = false; continue; }
                        int i = m.idx(x, z);
                        if (m.f(x, z) != r.pisos || m.rectPropio[i] < 0 || m.p.rects.get(m.rectPropio[i]) != r) ok = false;
                    }
                }
                if (!ok) continue;
                int xf = enX ? c : wl - DX[s] * 2, zf = enX ? wl - DZ[s] * 2 : c;
                if (m.propio(xf, zf) < top + 2) continue;
                String[] v = e.tejado.variante(c, wl, m.p.semilla);
                esc = "minecraft:" + v[0] + "_stairs";
                int haciaMas = enX ? 1 : 2; // dirección en que crece q
                for (int prof = -1; prof <= 1; prof++) {
                    for (int lado = -1; lado <= 1; lado++) {
                        int q = c + lado;
                        int x = enX ? q : wl - DX[s] * prof, z = enX ? wl - DZ[s] * prof : q;
                        if (lado == 0) {
                            if (prof >= 0) {
                                L.pon(x, top, z, prof == 0 ? "minecraft:glass_pane" : "minecraft:air");
                                L.pon(x, top + 1, z, prof == 0 ? "minecraft:glass_pane" : "minecraft:air");
                            }
                            L.pon(x, top + 2, z, "minecraft:" + v[1]);
                        } else {
                            if (prof == 0) {
                                L.pon(x, top, z, e.posteY());
                                L.pon(x, top + 1, z, e.posteY());
                            } else if (prof == 1) {
                                L.pon(x, top, z, e.panel(x, top, z));
                            }
                            int mira = lado < 0 ? haciaMas : (haciaMas + 2) % 4;
                            L.pon(x, top + 2, z, (prof < 0 ? "minecraft:" + e.madera + "_stairs" : esc) + "[facing=" + DIR[mira] + ",half=bottom,shape=straight,waterlogged=false]");
                        }
                    }
                }
            }
        }
    }

    /** Porches: tarima de tablas con barandilla, postes con farol y una entrada. Marquesinas: tejado plano sobre cuatro postes. */
    private static void porches(Mapa m, Estilo e, Lienzo L, Plano p, Resultado res) {
        Set<Long> tarima = new HashSet<>();
        for (Rect r : p.porches) for (int x = r.x0(); x <= r.x1(); x++) for (int z = r.z0(); z <= r.z1(); z++) tarima.add(clave(x, z));
        java.util.function.BiPredicate<Integer, Integer> casa = (x, z) -> m != null && m.f(x, z) > 0;
        for (Rect r : p.porches) {
            int y = p.base;
            // entrada: en el lado que da afuera más lejos de la casa
            int entrada = -1;
            for (int dd : new int[]{p.puerta, (p.puerta + 1) % 4, (p.puerta + 3) % 4, (p.puerta + 2) % 4}) {
                int cx = (r.x0() + r.x1()) / 2, cz = (r.z0() + r.z1()) / 2;
                int bx = dd == 1 ? r.x1() + 1 : dd == 3 ? r.x0() - 1 : cx, bz = dd == 2 ? r.z1() + 1 : dd == 0 ? r.z0() - 1 : cz;
                if (!casa.test(bx, bz) && !tarima.contains(clave(bx, bz))) { entrada = dd; break; }
            }
            for (int x = r.x0(); x <= r.x1(); x++) {
                for (int z = r.z0(); z <= r.z1(); z++) {
                    if (casa.test(x, z)) continue;
                    L.pon(x, y, z, e.tablas());
                    res.cimientos.add(new int[]{x, z});
                    for (int dy = 1; dy <= 3; dy++) if (L.ver(x, y + dy, z) == null) L.pon(x, y + dy, z, "minecraft:air");
                    boolean borde = false, esquina = false;
                    int nb = 0;
                    for (int dd = 0; dd < 4; dd++) {
                        int ox = x + DX[dd], oz = z + DZ[dd];
                        if (!casa.test(ox, oz) && !tarima.contains(clave(ox, oz))) {
                            int cx = (r.x0() + r.x1()) / 2, cz = (r.z0() + r.z1()) / 2;
                            boolean hueco = dd == entrada && Math.abs((DZ[dd] != 0 ? x - cx : z - cz)) <= 1;
                            if (!hueco) borde = true;
                            nb++;
                        }
                    }
                    esquina = nb >= 2;
                    if (esquina) {
                        L.pon(x, y + 1, z, e.posteY());
                        L.pon(x, y + 2, z, e.valla());
                        L.pon(x, y + 3, z, "minecraft:lantern[hanging=false,waterlogged=false]");
                    } else if (borde) {
                        L.pon(x, y + 1, z, Ruido.azar(x, z, p.semilla) < 0.2 && e.flores
                                ? "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]" : e.valla());
                    }
                }
            }
        }
        for (Rect r : p.marquesinas) {
            int y = p.base;
            for (int x = r.x0(); x <= r.x1(); x++) {
                for (int z = r.z0(); z <= r.z1(); z++) {
                    if (casa.test(x, z)) continue;
                    boolean esquina = (x == r.x0() + 1 || x == r.x1() - 1) && (z == r.z0() + 1 || z == r.z1() - 1);
                    if (esquina) {
                        for (int dy = 1; dy <= 4; dy++) L.pon(x, y + dy, z, e.posteY());
                        res.cimientos.add(new int[]{x, z});
                        L.pon(x, y, z, e.zocalo(x, z));
                    }
                    boolean borde = x == r.x0() || x == r.x1() || z == r.z0() || z == r.z1();
                    L.pon(x, y + 5, z, borde ? e.losa().replace("type=bottom", "type=top") : e.tablas());
                }
            }
            L.pon((r.x0() + r.x1()) / 2, y + 4, (r.z0() + r.z1()) / 2, "minecraft:lantern[hanging=true,waterlogged=false]");
        }
    }

    /**
     * Torreón de piedra en una esquina (campanario en la capilla): sube por encima del alero,
     * con ventanas en cada piso y tejado de aguja. Es lo que quita el aire de "aldea normal".
     */
    private static void torreon(Mapa m, Estilo e, Lienzo L, int[] puerta, Resultado res) {
        Rect r = null;
        for (Rect q : m.p.rects) if (q.ancho() >= 5 && q.largo() >= 5 && (r == null || q.pisos > r.pisos || q.pisos == r.pisos && q.ancho() * q.largo() > r.ancho() * r.largo())) r = q;
        if (r == null) return;
        boolean capilla = e.tipo == TipoEdificio.CAPILLA;
        if (!capilla && r.pisos < 2) return;
        // esquina: en la capilla, junto a la fachada de la puerta; si no, la más alejada de la puerta
        int[][] esquinas = {{r.x0, r.z0, -1, -1}, {r.x1, r.z0, 1, -1}, {r.x1, r.z1, 1, 1}, {r.x0, r.z1, -1, 1}};
        int[] mejor = null;
        int mejorD = capilla ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        for (int[] c : esquinas) {
            int tx = c[0] + c[2], tz = c[1] + c[3];
            if (m.f(tx, tz) > 0 || m.f(c[0] + c[2] * 2, c[1] + c[3] * 2) > 0 || m.f(c[0] + c[2], c[1]) > 0 || m.f(c[0], c[1] + c[3]) > 0) continue;
            int d = puerta == null ? 0 : Math.abs(c[0] - puerta[0]) + Math.abs(c[1] - puerta[1]);
            if (capilla ? d < mejorD : d > mejorD) { mejorD = d; mejor = c; }
        }
        if (mejor == null) return;
        int cx = mejor[0] + mejor[2], cz = mejor[1] + mejor[3]; // centro del torreón, en diagonal fuera de la esquina
        int base = m.p.base;
        int alto = r.pisos * ALTO_PISO + (capilla ? 7 : 3);
        int cima = base + alto;
        String piedra = e.zocalo;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int x = cx + a, z = cz + b;
            res.cimientos.add(new int[]{x, z});
            boolean centro = a == 0 && b == 0;
            for (int y = base; y <= cima; y++) {
                String s;
                if (centro) s = y == base ? e.tablas() : (y % ALTO_PISO == base % ALTO_PISO ? e.tablas() : "minecraft:air");
                else {
                    boolean esquina = a != 0 && b != 0;
                    double q = Ruido.azar(x * 3 + y, z, 21);
                    s = esquina ? (q < 0.3 ? "minecraft:mossy_stone_bricks" : "minecraft:stone_bricks") : (q < 0.2 ? "minecraft:cracked_stone_bricks" : piedra);
                    // ventanas estrechas en el centro de cada cara, a media altura de cada piso
                    int dy = Math.floorMod(y - base, ALTO_PISO);
                    if (!esquina && dy == 2 && y > base + 1) s = capilla ? "minecraft:light_blue_stained_glass_pane" : "minecraft:glass_pane";
                    if (!esquina && capilla && y >= cima - 3 && y <= cima - 1) s = "minecraft:air"; // arcos del campanario
                }
                L.pon(x, y, z, s);
            }
        }
        if (capilla) L.pon(cx, cima - 2, cz, "minecraft:bell[attachment=ceiling,facing=north,powered=false]");
        // cornisa y aguja
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            if (Math.abs(a) < 2 && Math.abs(b) < 2) continue;
            int dd = Math.abs(a) == 2 && Math.abs(b) != 2 ? (a < 0 ? 3 : 1) : (b < 0 ? 0 : 2);
            if (Math.abs(a) == 2 && Math.abs(b) == 2) continue;
            L.pon(cx + a, cima, cz + b, "minecraft:stone_brick_stairs[facing=" + DIR[(dd + 2) % 4] + ",half=top,shape=straight,waterlogged=false]");
        }
        String[] v = e.tejado.variante(cx, cz, m.p.semilla);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) { L.pon(cx, cima + 1, cz, "minecraft:" + v[1]); continue; }
            int dd = Math.abs(a) >= Math.abs(b) ? (a < 0 ? 3 : 1) : (b < 0 ? 0 : 2);
            if (a != 0 && b != 0) { L.pon(cx + a, cima + 1, cz + b, "minecraft:" + v[1].replace("_stairs", "")); continue; }
            L.pon(cx + a, cima + 1, cz + b, escalera(v[0], (dd + 2) % 4));
        }
        L.pon(cx, cima + 2, cz, escalera(v[0], 0));
        L.pon(cx, cima + 2, cz, "minecraft:" + v[1]);
        L.pon(cx, cima + 3, cz, e.valla());
        L.pon(cx, cima + 4, cz, capilla ? "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]" : "minecraft:lantern[hanging=false,waterlogged=false]");
    }

    /** Hiedra que trepa por algunos tramos de muro (en manchas, no bloques sueltos). */
    private static void hiedra(Mapa m, Lienzo L) {
        Plano p = m.p;
        for (int x = m.minX - 1; x <= m.minX + m.w; x++) for (int z = m.minZ - 1; z <= m.minZ + m.d; z++) {
            if (m.f(x, z) > 0) continue;
            for (int dd = 0; dd < 4; dd++) {
                int wx = x + DX[dd], wz = z + DZ[dd];
                if (m.f(wx, wz) == 0) continue;
                if (Ruido.suave(x * 2 + dd, z * 2, 3, p.semilla + 404) < 0.66) continue;
                int alto = 2 + (int) (Ruido.azar(x, z, p.semilla + 9) * 7);
                for (int y = p.base + 1; y <= p.base + alto; y++) {
                    String muro = L.ver(wx, y, wz);
                    String aqui = L.ver(x, y, z);
                    if (muro == null || aqui != null && !aqui.endsWith(":air")) break;
                    if (muro.contains("glass") || muro.contains("door") || muro.contains("air") || muro.contains("bars") || muro.contains("stairs") || muro.contains("trapdoor") || muro.contains("slab")) break;
                    L.pon(x, y, z, "minecraft:vine[east=" + (dd == 1) + ",north=" + (dd == 0) + ",south=" + (dd == 2) + ",up=false,west=" + (dd == 3) + "]");
                }
                break;
            }
        }
    }

    /**
     * Alrededor de cada edificio, lo que le da sentido: el granero con su sembradío y espantapájaros, la herrería
     * con leña, la taberna con terraza, la capilla con cementerio, el mercado con puestos y la casa con huerto o jardín.
     */
    private static void entorno(Mapa m, Estilo e, int[] puerta, Resultado res) {
        if (m.p.rects.isEmpty()) return;
        java.util.Random r = new java.util.Random(m.p.semilla * 7919 + 13);
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (Rect q : m.p.rects) { x0 = Math.min(x0, q.x0); z0 = Math.min(z0, q.z0); x1 = Math.max(x1, q.x1); z1 = Math.max(z1, q.z1); }
        for (int[] c : res.cimientos) { x0 = Math.min(x0, c[0]); z0 = Math.min(z0, c[1]); x1 = Math.max(x1, c[0]); z1 = Math.max(z1, c[1]); }
        int pd = puerta == null ? 2 : puerta[2];
        List<Piezas.Pieza> frente = new ArrayList<>(), lado = new ArrayList<>();
        switch (e.tipo) {
            case GRANERO -> { lado.addAll(List.of(Piezas.Pieza.HUERTO, Piezas.Pieza.HUERTO, Piezas.Pieza.ESPANTAPAJAROS, Piezas.Pieza.CORRAL)); frente.add(Piezas.Pieza.CARRETA); }
            case HERRERIA -> { lado.addAll(List.of(Piezas.Pieza.LENA, Piezas.Pieza.CARRETA)); frente.add(Piezas.Pieza.FAROLA); }
            case TABERNA -> { frente.addAll(List.of(Piezas.Pieza.MESA, Piezas.Pieza.MESA, Piezas.Pieza.FAROLA)); lado.addAll(List.of(Piezas.Pieza.CARRETA, Piezas.Pieza.LENA)); }
            case CAPILLA -> { lado.addAll(List.of(Piezas.Pieza.CEMENTERIO, Piezas.Pieza.ARBOL)); frente.addAll(List.of(Piezas.Pieza.MACIZO, Piezas.Pieza.FAROLA, Piezas.Pieza.BANCO)); }
            case MERCADO -> { frente.addAll(List.of(Piezas.Pieza.PUESTO, Piezas.Pieza.PUESTO, Piezas.Pieza.CARRETA)); lado.add(Piezas.Pieza.FAROLA); }
            case TORRE -> { frente.add(Piezas.Pieza.FAROLA); lado.addAll(List.of(Piezas.Pieza.LENA, Piezas.Pieza.ARBOL)); }
            case BANCO -> { frente.addAll(List.of(Piezas.Pieza.FAROLA, Piezas.Pieza.MACIZO, Piezas.Pieza.FAROLA)); lado.addAll(List.of(Piezas.Pieza.BANCO, Piezas.Pieza.ARBOL)); }
            default -> {
                frente.add(r.nextBoolean() ? Piezas.Pieza.MACIZO : Piezas.Pieza.FAROLA);
                Piezas.Pieza[] op = {Piezas.Pieza.HUERTO, Piezas.Pieza.LENA, Piezas.Pieza.ARBOL, Piezas.Pieza.BANCO, Piezas.Pieza.POZO, Piezas.Pieza.ARBOL};
                lado.add(op[r.nextInt(op.length)]);
                if (r.nextBoolean()) lado.add(op[r.nextInt(op.length)]);
            }
        }
        List<int[]> ocupado = new ArrayList<>();
        ocupado.add(new int[]{x0 - 1, z0 - 1, x1 + 1, z1 + 1});
        // delante de la puerta queda libre un pasillo
        if (puerta != null) {
            int fx = puerta[0] + DX[pd] * 3, fz = puerta[1] + DZ[pd] * 3;
            ocupado.add(new int[]{Math.min(puerta[0], fx) - 1, Math.min(puerta[1], fz) - 1, Math.max(puerta[0], fx) + 1, Math.max(puerta[1], fz) + 1});
        }
        int[] bb = {x0, z0, x1, z1};
        for (Piezas.Pieza pz : frente) colocar(pz, new int[]{pd}, bb, ocupado, puerta, r, res);
        for (Piezas.Pieza pz : lado) colocar(pz, new int[]{(pd + 1) % 4, (pd + 3) % 4, (pd + 2) % 4}, bb, ocupado, puerta, r, res);
    }

    private static void colocar(Piezas.Pieza pz, int[] lados, int[] bb, List<int[]> ocupado, int[] puerta, java.util.Random r, Resultado res) {
        int[] ext = Piezas.extension(pz);
        for (int s : lados) {
            // a lo largo del muro s, empezando cerca de la puerta (o del centro) y alejándose
            boolean enX = DZ[s] != 0;                    // el muro corre a lo largo de x
            int lo = enX ? bb[0] : bb[1], hi = enX ? bb[2] : bb[3];
            int linea = s == 0 ? bb[1] : s == 1 ? bb[2] : s == 2 ? bb[3] : bb[0];
            int fondo = ext[1] + 2 + (pz == Piezas.Pieza.FAROLA ? -1 : 0);
            int centroLinea = linea + (DX[s] + DZ[s]) * fondo;
            int ini = puerta != null && lados.length == 1 ? (enX ? puerta[0] : puerta[1]) : (lo + hi) / 2;
            int giro = pz == Piezas.Pieza.HUERTO || pz == Piezas.Pieza.CORRAL ? s : s;
            for (int paso = 0; paso <= (hi - lo) / 2 + 6; paso++) {
                for (int signo : new int[]{1, -1}) {
                    int t = ini + signo * paso + (signo > 0 ? ext[0] + 2 : -(ext[0] + 2)) * (lados.length == 1 ? 1 : 0);
                    int x = enX ? t : centroLinea, z = enX ? centroLinea : t;
                    Entorno en = new Entorno(pz, x, z, giro, r.nextLong());
                    int[] h = en.huella();
                    int[] hm = {h[0] - 1, h[1] - 1, h[2] + 1, h[3] + 1};
                    boolean libre = true;
                    for (int[] o : ocupado) if (hm[0] <= o[2] && hm[2] >= o[0] && hm[1] <= o[3] && hm[3] >= o[1]) { libre = false; break; }
                    if (!libre) continue;
                    ocupado.add(h);
                    res.entorno.add(en);
                    return;
                }
            }
        }
    }

    /** Chimenea de piedra adosada por fuera a un muro de los extremos, con base más ancha. */
    private static void chimeneaExterior(Mapa m, Estilo e, Lienzo L, int[] puerta, Resultado res) {
        Rect r = m.p.rects.get(0);
        for (Rect q : m.p.rects) if (q.pisos > r.pisos) r = q;
        boolean enX = cumbreraX(r, m.p);
        int[] lados = enX ? new int[]{3, 1} : new int[]{0, 2};
        for (int lado : lados) {
            if (puerta != null && puerta[2] == lado) continue;
            int cx = (r.x0 + r.x1) / 2, cz = (r.z0 + r.z1) / 2;
            int wx = lado == 1 ? r.x1 : lado == 3 ? r.x0 : cx, wz = lado == 2 ? r.z1 : lado == 0 ? r.z0 : cz;
            int x = wx + DX[lado], z = wz + DZ[lado];
            if (m.f(x, z) > 0) continue;
            int cima = Math.max(m.propio(wx - DX[lado] * ((enX ? r.ancho() : r.largo()) / 2), wz - DZ[lado] * ((enX ? r.ancho() : r.largo()) / 2)), m.p.base + r.pisos * ALTO_PISO) + 2;
            int ax = DZ[lado] != 0 ? 1 : 0, az = DX[lado] != 0 ? 1 : 0;
            for (int y = m.p.base; y <= cima; y++) {
                L.pon(x, y, z, Ruido.azar(x, y, 11) < 0.25 ? "minecraft:mossy_cobblestone" : y % 3 == 0 ? "minecraft:stone_bricks" : "minecraft:cobblestone");
                // base ancha (3 bloques) en los dos primeros pisos, con remate de escalones
                if (y < m.p.base + ALTO_PISO + 2) {
                    for (int s = -1; s <= 1; s += 2) L.pon(x + ax * s, y, z + az * s, "minecraft:cobblestone");
                } else if (y == m.p.base + ALTO_PISO + 2) {
                    for (int s = -1; s <= 1; s += 2) L.pon(x + ax * s, y, z + az * s, "minecraft:cobblestone_stairs[facing=" + DIR[s < 0 ? (az != 0 ? 2 : 1) : (az != 0 ? 0 : 3)] + ",half=bottom,shape=straight,waterlogged=false]");
                }
            }
            res.cimientos.add(new int[]{x, z});
            for (int s = -1; s <= 1; s += 2) res.cimientos.add(new int[]{x + ax * s, z + az * s});
            L.pon(x, cima + 1, z, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
            // hogar por dentro
            L.pon(wx - DX[lado], m.p.base + 1, wz - DZ[lado], "minecraft:furnace[facing=" + DIR[(lado + 2) % 4] + ",lit=false]");
            return;
        }
        chimenea(m, e, L, puerta);
    }

    private static void chimenea(Mapa m, Estilo e, Lienzo L, int[] puerta) {
        Rect mejor = null;
        for (Rect r : m.p.rects) if (mejor == null || r.pisos > mejor.pisos || (r.pisos == mejor.pisos && r.ancho() * r.largo() > mejor.ancho() * mejor.largo())) mejor = r;
        Rect r = mejor;
        boolean enX = cumbreraX(r, m.p);
        Random rnd = new Random(m.p.semilla * 7 + 3);
        boolean finalLado = rnd.nextBoolean();
        int x, z;
        if (enX) { x = finalLado ? r.x1 - 1 : r.x0 + 1; z = (r.z0 + r.z1) / 2 + (r.largo() % 2 == 0 ? 0 : 0); }
        else { z = finalLado ? r.z1 - 1 : r.z0 + 1; x = (r.x0 + r.x1) / 2; }
        if (puerta != null && Math.abs(puerta[0] - x) + Math.abs(puerta[1] - z) <= 1) return;
        int top = m.p.base + r.pisos * ALTO_PISO;
        int h = m.propio(x, z);
        if (h == Mapa.NADA) return;
        int alto = Math.max(h, top + 2) + 2;
        for (int y = m.p.base + 1; y <= alto; y++) {
            String s = y < top ? "minecraft:bricks" : (Ruido.azar(x, y, 3) < 0.2 ? "minecraft:cracked_stone_bricks" : "minecraft:stone_bricks");
            L.pon(x, y, z, s);
        }
        L.pon(x, alto + 1, z, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        int haciaDentro = enX ? (finalLado ? 3 : 1) : (finalLado ? 0 : 2);
        L.pon(x, m.p.base + 1, z, "minecraft:furnace[facing=" + DIR[haciaDentro] + ",lit=false]");
    }
}
