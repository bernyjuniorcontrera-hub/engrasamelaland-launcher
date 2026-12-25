package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Piezas de aldea para la herramienta Decorar: pozo, fuente, farola, banco, carreta, huerto, corral,
 * leñera, espantapájaros, puesto de mercado y árbol. Se dibujan mirando al norte y se giran con R.
 * dy = 0 es la primera capa de aire encima del suelo.
 */
public final class Piezas {
    private Piezas() {}

    public enum Pieza {
        POZO("Pozo", "Pozo de piedra con tejadillo"),
        FUENTE("Fuente", "Pila de piedra con agua para la plaza"),
        FAROLA("Farola", "Poste con farol colgado"),
        BANCO("Banco", "Banco de madera"),
        CARRETA("Carreta", "Carreta con paja"),
        HUERTO("Huerto", "Bancal con trigo, zanahorias y patatas"),
        CORRAL("Corral", "Cerca con puerta, paja y abrevadero"),
        LENA("Leñera", "Troncos apilados bajo un tejadillo"),
        ESPANTAPAJAROS("Espantapájaros", "Para el huerto"),
        PUESTO("Puesto", "Puesto de mercado con toldo"),
        ARBOL("Árbol", "Árbol pequeño de hojas fijas"),
        CEMENTERIO("Cementerio", "Lápidas, velas y verja junto a la capilla"),
        MACIZO("Macizo", "Arriate de flores con borde de madera"),
        MESA("Mesa", "Mesa con sillas y sombrilla para la terraza"),
        MOLINO("Molino", "Molino de viento de piedra con aspas"),
        MUELLE("Muelle", "Embarcadero de madera hacia el agua (clic en la orilla, mirando al agua)"),
        TENDEDERO("Tendedero", "Ropa tendida entre dos postes"),
        ARBOL_GRANDE("Árbol grande", "Árbol de copa ancha y colorida (cerezo, azalea o roble) para plazas y cruces"),
        FLORES("Flores", "Macizo silvestre de flores altas y bajas, como en las aldeas acogedoras"),
        MANTA("Manta de picnic", "Manta a cuadros con cesta y velas"),
        CAMPO("Campo de trigo", "Bancal grande de trigo con acequia y bordes"),
        ESTANQUE("Estanque", "Charca con nenúfares, juncos y orilla de arena");

        public final String nombre, descripcion;

        Pieza(String nombre, String descripcion) {
            this.nombre = nombre;
            this.descripcion = descripcion;
        }
    }

    private static final String[] MADERAS = {"spruce", "dark_oak", "oak"};
    private static final String[] TOLDOS = {"white", "yellow", "blue", "cyan", "lime", "brown", "light_blue"};

    /** Bloques de la pieza en el mundo: x, z del centro; y = primera capa de aire; giro 0..3 (0 = el frente mira al norte). */
    public static List<Bloque> generar(Pieza pieza, int x, int y, int z, int giro, long semilla) {
        Random r = new Random(semilla ^ 0x51A7E5L);
        String mad = MADERAS[r.nextInt(MADERAS.length)];
        List<int[]> pos = new ArrayList<>();
        List<String> est = new ArrayList<>();
        Dibujo d = (lx, dy, lz, s) -> { pos.add(new int[]{lx, dy, lz}); est.add(s); };
        String tabla = "minecraft:" + mad + "_planks";
        String valla = "minecraft:" + mad + "_fence";
        String losa = "minecraft:" + mad + "_slab[type=bottom,waterlogged=false]";
        String losaArriba = "minecraft:" + mad + "_slab[type=top,waterlogged=false]";
        String tronco = "minecraft:" + mad + "_log[axis={AY}]";
        switch (pieza) {
            case POZO -> {
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) {
                        for (int dy = -3; dy <= 0; dy++) d.pon(a, dy, b, "minecraft:water[level=0]");
                        continue;
                    }
                    d.pon(a, -1, b, "minecraft:cobblestone");
                    d.pon(a, 0, b, Math.abs(a) + Math.abs(b) == 2 ? "minecraft:mossy_stone_bricks" : "minecraft:stone_bricks");
                    if (Math.abs(a) + Math.abs(b) == 2) { d.pon(a, 1, b, valla); d.pon(a, 2, b, valla); }
                    else { d.pon(a, 1, b, "minecraft:air"); d.pon(a, 2, b, "minecraft:air"); }
                    d.pon(a, 3, b, losa);
                }
                d.pon(0, 1, 0, "minecraft:air");
                d.pon(0, 2, 0, "minecraft:chain[axis=y,waterlogged=false]");
                d.pon(0, 3, 0, tabla);
                d.pon(0, 4, 0, losa);
                d.pon(0, 1, -2, "minecraft:cauldron");
            }
            case FUENTE -> {
                for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                    boolean borde = Math.abs(a) == 2 || Math.abs(b) == 2;
                    d.pon(a, -1, b, "minecraft:stone_bricks");
                    if (borde) {
                        boolean esquina = Math.abs(a) == 2 && Math.abs(b) == 2;
                        d.pon(a, 0, b, esquina ? "minecraft:chiseled_stone_bricks" : "minecraft:stone_brick_stairs[facing=" + "{F" + (b == -2 ? 2 : b == 2 ? 0 : a == -2 ? 1 : 3) + "},half=top,shape=straight,waterlogged=false]");
                        if (esquina) d.pon(a, 1, b, "minecraft:lantern[hanging=false,waterlogged=false]");
                    } else if (a == 0 && b == 0) {
                        d.pon(a, 0, b, "minecraft:stone_bricks");
                        d.pon(a, 1, b, "minecraft:stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
                        d.pon(a, 2, b, "minecraft:chiseled_stone_bricks");
                        d.pon(a, 3, b, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]");
                    } else {
                        d.pon(a, 0, b, "minecraft:water[level=0]");
                    }
                }
            }
            case FAROLA -> {
                d.pon(0, 0, 0, "minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
                for (int dy = 1; dy <= 3; dy++) d.pon(0, dy, 0, valla);
                d.pon(0, 3, -1, valla);
                d.pon(0, 2, -1, "minecraft:lantern[hanging=true,waterlogged=false]");
            }
            case BANCO -> {
                for (int a = -1; a <= 1; a++) d.pon(a, 0, 0, "minecraft:" + mad + "_stairs[facing={F2},half=bottom,shape=straight,waterlogged=false]");
                d.pon(-2, 0, 0, "minecraft:" + mad + "_trapdoor[facing={F3},half=bottom,open=true,powered=false,waterlogged=false]");
                d.pon(2, 0, 0, "minecraft:" + mad + "_trapdoor[facing={F1},half=bottom,open=true,powered=false,waterlogged=false]");
                if (r.nextBoolean()) d.pon(2, 0, 1, "minecraft:potted_azalea_bush");
            }
            case CARRETA -> {
                for (int a = 0; a <= 1; a++) for (int b = -1; b <= 1; b++) d.pon(a, 1, b, losaArriba);
                for (int b : new int[]{-1, 1}) {
                    d.pon(-1, 0, b, "minecraft:" + mad + "_trapdoor[facing={F3},half=bottom,open=true,powered=false,waterlogged=false]");
                    d.pon(2, 0, b, "minecraft:" + mad + "_trapdoor[facing={F1},half=bottom,open=true,powered=false,waterlogged=false]");
                }
                d.pon(0, 2, 0, "minecraft:hay_block[axis=y]");
                d.pon(1, 2, 1, "minecraft:hay_block[axis={AX}]");
                d.pon(1, 2, -1, "minecraft:barrel[facing=up,open=false]");
                d.pon(0, 1, -2, valla);
                d.pon(1, 1, -2, valla);
            }
            case HUERTO -> {
                String[] cultivos = {"minecraft:wheat[age=%d]", "minecraft:carrots[age=%d]", "minecraft:potatoes[age=%d]", "minecraft:beetroots[age=%d]"};
                for (int a = -3; a <= 3; a++) for (int b = -2; b <= 2; b++) {
                    boolean borde = Math.abs(a) == 3 || Math.abs(b) == 2;
                    if (borde) {
                        d.pon(a, -1, b, "minecraft:stripped_" + mad + "_log[axis=" + (Math.abs(b) == 2 ? "{AX}" : "{AZ}") + "]");
                        d.pon(a, 0, b, "minecraft:air");
                    } else if (b == 0) {
                        d.pon(a, -1, b, "minecraft:water[level=0]");
                        d.pon(a, 0, b, a == 0 ? "minecraft:" + mad + "_trapdoor[facing={F0},half=bottom,open=false,powered=false,waterlogged=false]" : "minecraft:air");
                    } else {
                        d.pon(a, -1, b, "minecraft:farmland[moisture=7]");
                        String c = cultivos[Math.floorMod(a + 3 * b + (int) semilla, cultivos.length)];
                        int edad = c.contains("beetroots") ? r.nextInt(4) : 3 + r.nextInt(5);
                        d.pon(a, 0, b, String.format(c, edad));
                    }
                }
                d.pon(-3, 0, -2, "minecraft:composter[level=0]");
                d.pon(3, 0, 2, valla);
                d.pon(3, 1, 2, "minecraft:carved_pumpkin[facing={F0}]");
            }
            case CORRAL -> {
                for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
                    boolean borde = Math.abs(a) == 3 || Math.abs(b) == 3;
                    if (!borde) { d.pon(a, 0, b, "minecraft:air"); continue; }
                    if (a == 0 && b == -3) d.pon(a, 0, b, "minecraft:" + mad + "_fence_gate[facing={F0},in_wall=false,open=false,powered=false]");
                    else d.pon(a, 0, b, valla);
                }
                d.pon(-3, 1, -3, "minecraft:lantern[hanging=false,waterlogged=false]");
                d.pon(2, 0, 2, "minecraft:hay_block[axis=y]");
                d.pon(1, 0, 2, "minecraft:hay_block[axis={AX}]");
                d.pon(2, 1, 2, "minecraft:hay_block[axis=y]");
                d.pon(-2, 0, 2, "minecraft:water_cauldron[level=3]");
                d.pon(-1, 0, 2, "minecraft:water_cauldron[level=3]");
            }
            case LENA -> {
                for (int a = -1; a <= 1; a++) for (int dy = 0; dy <= 1; dy++) d.pon(a, dy, 0, "minecraft:" + mad + "_log[axis={AZ}]");
                d.pon(-1, 2, 0, "minecraft:" + mad + "_log[axis={AZ}]");
                d.pon(-2, 0, 0, valla); d.pon(-2, 1, 0, valla);
                d.pon(2, 0, 0, valla); d.pon(2, 1, 0, valla);
                for (int a = -2; a <= 2; a++) for (int b = -1; b <= 1; b++) d.pon(a, 2, b, a == -1 && b == 0 ? "minecraft:" + mad + "_log[axis={AZ}]" : losa);
                d.pon(2, 0, -2, tronco);
            }
            case ESPANTAPAJAROS -> {
                d.pon(0, 0, 0, valla);
                d.pon(0, 1, 0, "minecraft:hay_block[axis=y]");
                d.pon(-1, 1, 0, valla);
                d.pon(1, 1, 0, valla);
                d.pon(0, 2, 0, "minecraft:carved_pumpkin[facing={F0}]");
            }
            case PUESTO -> {
                String lana = "minecraft:" + TOLDOS[r.nextInt(TOLDOS.length)] + "_wool";
                String lana2 = "minecraft:white_wool";
                for (int a = -1; a <= 1; a++) {
                    d.pon(a, 0, 0, a == 0 ? "minecraft:barrel[facing=up,open=false]" : "minecraft:" + mad + "_stairs[facing={F2},half=top,shape=straight,waterlogged=false]");
                    d.pon(a, 0, 1, "minecraft:air");
                }
                d.pon(-1, 1, 0, "minecraft:potted_oxeye_daisy");
                d.pon(1, 1, 0, "minecraft:melon");
                for (int a : new int[]{-2, 2}) for (int b : new int[]{0, 2}) for (int dy = 0; dy <= 2; dy++) d.pon(a, dy, b, valla);
                for (int a = -2; a <= 2; a++) for (int b = -1; b <= 2; b++) d.pon(a, 3, b, Math.floorMod(a, 2) == 0 ? lana : lana2);
                for (int a = -2; a <= 2; a++) d.pon(a, 2, -1, "minecraft:" + mad + "_trapdoor[facing={F2},half=top,open=false,powered=false,waterlogged=false]");
                d.pon(0, 0, 2, "minecraft:chest[facing={F0},type=single,waterlogged=false]");
            }
            case ARBOL -> {
                String[] especies = {"oak", "birch", "spruce", "cherry", "dark_oak"};
                String esp = especies[r.nextInt(especies.length)];
                int alto = 3 + r.nextInt(3);
                for (int dy = 0; dy < alto; dy++) d.pon(0, dy, 0, "minecraft:" + esp + "_log[axis=y]");
                String hoja = "minecraft:" + esp + "_leaves[distance=1,persistent=true,waterlogged=false]";
                if (esp.equals("spruce")) {
                    for (int dy = 1; dy <= alto + 1; dy++) {
                        int rad = Math.max(0, (alto + 1 - dy) / 2 + (dy % 2 == 0 ? 1 : 0));
                        for (int a = -rad; a <= rad; a++) for (int b = -rad; b <= rad; b++)
                            if ((a != 0 || b != 0 || dy >= alto) && Math.abs(a) + Math.abs(b) <= rad + 1) d.pon(a, dy, b, hoja);
                    }
                } else {
                    for (int dy = alto - 2; dy <= alto + 1; dy++) {
                        int rad = dy >= alto ? 1 : 2;
                        for (int a = -rad; a <= rad; a++) for (int b = -rad; b <= rad; b++) {
                            if (a == 0 && b == 0 && dy < alto) continue;
                            if (Math.abs(a) == rad && Math.abs(b) == rad && (rad == 1 ? dy == alto + 1 : r.nextBoolean())) continue;
                            d.pon(a, dy, b, hoja);
                        }
                    }
                }
            }
        }
        if (pieza == Pieza.CEMENTERIO) {
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
                boolean borde = Math.abs(a) == 3 || Math.abs(b) == 3;
                d.pon(a, -1, b, borde || b == 0 ? "minecraft:gravel" : "minecraft:podzol[snowy=false]");
                if (borde) d.pon(a, 0, b, a == 0 && b == -3 ? "minecraft:air" : "minecraft:iron_bars[east=false,north=false,south=false,waterlogged=false,west=false]");
                else d.pon(a, 0, b, "minecraft:air");
            }
            for (int a = -2; a <= 2; a += 2) for (int b : new int[]{-2, 2}) {
                d.pon(a, 0, b, r.nextBoolean() ? "minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]" : "minecraft:stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
                d.pon(a, 1, b, r.nextInt(3) == 0 ? "minecraft:candle[candles=2,lit=false,waterlogged=false]" : "minecraft:stone_button[face=floor,facing=north,powered=false]");
                d.pon(a, 0, b + (b < 0 ? 1 : -1), "minecraft:coarse_dirt");
            }
            d.pon(0, 0, 3, "minecraft:mossy_stone_bricks");
            d.pon(0, 1, 3, "minecraft:stone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
            d.pon(0, 2, 3, "minecraft:lantern[hanging=false,waterlogged=false]");
        } else if (pieza == Pieza.MACIZO) {
            String[] flores = {"minecraft:poppy", "minecraft:oxeye_daisy", "minecraft:cornflower", "minecraft:allium", "minecraft:azure_bluet", "minecraft:lily_of_the_valley", "minecraft:pink_tulip", "minecraft:dandelion"};
            for (int a = -2; a <= 2; a++) {
                d.pon(a, -1, 0, "minecraft:rooted_dirt");
                d.pon(a, 0, 0, flores[r.nextInt(flores.length)]);
                d.pon(a, 0, -1, "minecraft:" + mad + "_trapdoor[facing={F2},half=bottom,open=true,powered=false,waterlogged=false]");
            }
            d.pon(-3, 0, 0, "minecraft:" + mad + "_trapdoor[facing={F1},half=bottom,open=true,powered=false,waterlogged=false]");
            d.pon(3, 0, 0, "minecraft:" + mad + "_trapdoor[facing={F3},half=bottom,open=true,powered=false,waterlogged=false]");
        } else if (pieza == Pieza.MESA) {
            d.pon(0, 0, 0, valla);
            d.pon(0, 1, 0, "minecraft:" + mad + "_pressure_plate[powered=false]");
            d.pon(-1, 0, 0, "minecraft:" + mad + "_stairs[facing={F3},half=bottom,shape=straight,waterlogged=false]");
            d.pon(1, 0, 0, "minecraft:" + mad + "_stairs[facing={F1},half=bottom,shape=straight,waterlogged=false]");
            // sombrilla
            String lana = "minecraft:" + TOLDOS[r.nextInt(TOLDOS.length)] + "_carpet";
            d.pon(0, 2, 0, valla);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) d.pon(a, 3, b, a == 0 && b == 0 ? "minecraft:" + mad + "_slab[type=bottom,waterlogged=false]" : lana);
            d.pon(0, 1, 1, "minecraft:air");
        }
        if (pieza == Pieza.MOLINO) {
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                if (Math.abs(a) == 2 && Math.abs(b) == 2) continue;
                boolean borde = Math.abs(a) == 2 || Math.abs(b) == 2;
                d.pon(a, -1, b, "minecraft:cobblestone");
                for (int dy = 0; dy <= 8; dy++) {
                    String st;
                    if (!borde) st = dy == 0 || dy == 4 ? tabla : "minecraft:air";
                    else {
                        double q = Ruido.azar(a * 5 + dy, b, semilla);
                        st = q < 0.2 ? "minecraft:mossy_cobblestone" : q < 0.35 ? "minecraft:stone" : dy < 2 ? "minecraft:cobblestone" : (q < 0.7 ? "minecraft:stone_bricks" : "minecraft:cobblestone");
                        if ((dy == 2 || dy == 6) && (a == 0 || b == 0) && !(b == -2 && a == 0 && dy == 6)) st = "minecraft:glass_pane";
                    }
                    d.pon(a, dy, b, st);
                }
            }
            d.pon(0, 0, -2, "minecraft:" + mad + "_door[facing={F2},half=lower,hinge=left,open=false,powered=false]");
            d.pon(0, 1, -2, "minecraft:" + mad + "_door[facing={F2},half=upper,hinge=left,open=false,powered=false]");
                        for (int dy = 1; dy <= 7; dy++) d.pon(0, dy, 1, "minecraft:ladder[facing={F0},waterlogged=false]");
            // tejado cónico
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) {
                int m = Math.max(Math.abs(a), Math.abs(b));
                if (m == 3 && Math.abs(a) == 3 && Math.abs(b) == 3) continue;
                if (m == 3) d.pon(a, 9, b, "minecraft:" + mad + "_slab[type=bottom,waterlogged=false]");
                else if (m == 2) d.pon(a, 9, b, tabla);
                if (m <= 2 && m >= 1) d.pon(a, 10, b, m == 2 ? "minecraft:" + mad + "_slab[type=bottom,waterlogged=false]" : tabla);
                if (m <= 1) d.pon(a, 11, b, m == 1 ? "minecraft:" + mad + "_slab[type=bottom,waterlogged=false]" : tabla);
            }
            d.pon(0, 12, 0, valla);
            // eje y aspas delante (al norte)
            d.pon(0, 7, -3, "minecraft:" + mad + "_log[axis={AZ}]");
            d.pon(0, 7, -4, "minecraft:" + mad + "_log[axis={AZ}]");
            for (int k = 1; k <= 5; k++) {
                d.pon(k, 7, -4, valla);
                d.pon(-k, 7, -4, valla);
                d.pon(0, 7 + k, -4, valla);
                if (7 - k > 0) d.pon(0, 7 - k, -4, valla);
                if (k >= 2) {
                    d.pon(k, 8, -4, "minecraft:white_wool");
                    d.pon(-k, 6, -4, "minecraft:white_wool");
                    d.pon(-1, 7 + k, -4, "minecraft:white_wool");
                    if (7 - k > 0) d.pon(1, 7 - k, -4, "minecraft:white_wool");
                }
            }
            d.pon(2, 0, -3, "minecraft:hay_block[axis=y]");
            d.pon(-2, 0, -3, "minecraft:barrel[facing=up,open=false]");
        } else if (pieza == Pieza.MUELLE) {
            for (int b = 0; b >= -9; b--) for (int a = -1; a <= 1; a++) {
                d.pon(a, -1, b, tabla);
                d.pon(a, 0, b, "minecraft:air");
                if (Math.abs(a) == 1 && b % 3 == 0) for (int dy = -2; dy >= -5; dy--) d.pon(a, dy, b, "minecraft:" + mad + "_log[axis=y]");
            }
            for (int b = -2; b >= -9; b--) { d.pon(-2, 0, b, valla); d.pon(2, 0, b, valla); }
            for (int a = -2; a <= 2; a++) d.pon(a, 0, -10, valla);
            d.pon(-2, 1, -9, "minecraft:lantern[hanging=false,waterlogged=false]");
            d.pon(2, 1, -9, "minecraft:lantern[hanging=false,waterlogged=false]");
            d.pon(1, 0, -8, "minecraft:barrel[facing=up,open=false]");
            d.pon(-1, 0, -1, "minecraft:barrel[facing=up,open=false]");
        } else if (pieza == Pieza.TENDEDERO) {
            for (int dy = 0; dy <= 2; dy++) { d.pon(-3, dy, 0, valla); d.pon(3, dy, 0, valla); }
            for (int a = -2; a <= 2; a++) d.pon(a, 2, 0, "minecraft:chain[axis={AX},waterlogged=false]");
            String[] ropa = {"white", "light_blue", "yellow", "white", "brown", "lime", "light_gray"};
            for (int a = -2; a <= 2; a++) if (r.nextInt(4) != 0) d.pon(a, 1, 0, "minecraft:" + ropa[r.nextInt(ropa.length)] + "_wool");
            d.pon(-3, 0, 1, "minecraft:barrel[facing=up,open=false]");
        }
        if (pieza == Pieza.ARBOL_GRANDE) {
            String[][] especies = {{"cherry_log", "cherry_leaves"}, {"cherry_log", "cherry_leaves"}, {"oak_log", "flowering_azalea_leaves"}, {"oak_log", "oak_leaves"}, {"birch_log", "azalea_leaves"}};
            String[] es = especies[r.nextInt(especies.length)];
            int alto = 5 + r.nextInt(2);
            for (int dy = 0; dy < alto; dy++) d.pon(0, dy, 0, "minecraft:" + es[0] + "[axis=y]");
            // ramas
            for (int k = 0; k < 4; k++) if (r.nextBoolean()) d.pon(DXd(k), alto - 2, DZd(k), "minecraft:" + es[0] + "[axis=" + (k % 2 == 0 ? "z" : "x") + "]");
            String hoja = "minecraft:" + es[1] + "[distance=1,persistent=true,waterlogged=false]";
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) for (int dy = alto - 3; dy <= alto + 2; dy++) {
                double nx = a / 4.2, nz = b / 4.2, ny = (dy - alto) / 2.6;
                double dd = nx * nx + nz * nz + ny * ny;
                if (dd > 1 || (a == 0 && b == 0 && dy < alto)) continue;
                if (dd > 0.75 && Ruido.azar(a * 7 + dy, b, semilla) < 0.35) continue; // borde irregular
                d.pon(a, dy, b, hoja);
            }
            if (es[1].equals("cherry_leaves")) for (int k = 0; k < 14; k++) {
                int a = r.nextInt(9) - 4, b = r.nextInt(9) - 4;
                if (Math.abs(a) + Math.abs(b) > 1) d.pon(a, 0, b, "minecraft:pink_petals[facing=north,flower_amount=" + (1 + r.nextInt(4)) + "]");
            }
        } else if (pieza == Pieza.FLORES) {
            String[] bajas = {"minecraft:poppy", "minecraft:oxeye_daisy", "minecraft:cornflower", "minecraft:allium", "minecraft:azure_bluet", "minecraft:pink_tulip", "minecraft:white_tulip", "minecraft:dandelion", "minecraft:lily_of_the_valley", "minecraft:short_grass", "minecraft:short_grass"};
            String[] altas = {"minecraft:lilac", "minecraft:rose_bush", "minecraft:peony", "minecraft:sunflower"};
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                if (a * a + b * b > 5 || r.nextInt(100) < 18) continue;
                int q = r.nextInt(100);
                if (q < 22) {
                    String alta = altas[r.nextInt(altas.length)];
                    d.pon(a, 0, b, alta + "[half=lower]");
                    d.pon(a, 1, b, alta + "[half=upper]");
                } else if (q < 30) d.pon(a, 0, b, "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]");
                else d.pon(a, 0, b, bajas[r.nextInt(bajas.length)]);
            }
        } else if (pieza == Pieza.MANTA) {
            String[] c2 = {"light_blue", "yellow", "lime", "cyan"};
            String otro = c2[r.nextInt(c2.length)];
            for (int a = -2; a <= 2; a++) for (int b = -1; b <= 1; b++) d.pon(a, 0, b, "minecraft:" + ((a + b) % 2 == 0 ? "white" : otro) + "_carpet");
            d.pon(1, 1, 0, "minecraft:decorated_pot");
            d.pon(-1, 1, 0, "minecraft:candle[candles=3,lit=false,waterlogged=false]");
            d.pon(1, 0, 0, "minecraft:white_carpet");
        } else if (pieza == Pieza.CAMPO) {
            for (int a = -5; a <= 5; a++) for (int b = -3; b <= 3; b++) {
                boolean borde = Math.abs(a) == 5 || Math.abs(b) == 3;
                if (borde) {
                    d.pon(a, -1, b, r.nextInt(4) == 0 ? "minecraft:coarse_dirt" : "minecraft:dirt_path");
                    d.pon(a, 0, b, "minecraft:air");
                } else if (b == 0) {
                    d.pon(a, -1, b, "minecraft:water[level=0]");
                    d.pon(a, 0, b, "minecraft:air");
                } else {
                    d.pon(a, -1, b, "minecraft:farmland[moisture=7]");
                    d.pon(a, 0, b, (r.nextInt(12) == 0 ? "minecraft:carrots[age=" : "minecraft:wheat[age=") + (5 + r.nextInt(3)) + "]");
                }
            }
            d.pon(-5, 0, -3, "minecraft:hay_block[axis=y]");
            d.pon(5, 0, 3, "minecraft:composter[level=0]");
        } else if (pieza == Pieza.ESTANQUE) {
            for (int a = -6; a <= 6; a++) for (int b = -4; b <= 4; b++) {
                double e = (a * a) / 30.0 + (b * b) / 13.0;
                if (e > 1.25) continue;
                if (e <= 0.75) {
                    d.pon(a, -1, b, "minecraft:water[level=0]");
                    d.pon(a, -2, b, e < 0.4 ? "minecraft:water[level=0]" : "minecraft:clay");
                    if (e < 0.4) d.pon(a, -3, b, "minecraft:clay");
                    d.pon(a, 0, b, r.nextInt(9) == 0 ? "minecraft:lily_pad" : "minecraft:air");
                } else {
                    d.pon(a, -1, b, r.nextInt(3) == 0 ? "minecraft:sand" : r.nextInt(2) == 0 ? "minecraft:mud" : "minecraft:grass_block[snowy=false]");
                    int q = r.nextInt(10);
                    d.pon(a, 0, b, q == 0 ? "minecraft:sugar_cane[age=0]" : q == 1 ? "minecraft:tall_grass[half=lower]" : q == 2 ? "minecraft:blue_orchid" : "minecraft:air");
                    if (q == 0) d.pon(a, 1, b, "minecraft:sugar_cane[age=0]");
                    if (q == 1) d.pon(a, 1, b, "minecraft:tall_grass[half=upper]");
                }
            }
        }
        List<Bloque> out = new ArrayList<>(pos.size());
        for (int i = 0; i < pos.size(); i++) {
            int[] p = pos.get(i);
            int rx = p[0], rz = p[2];
            for (int g = 0; g < Math.floorMod(giro, 4); g++) { int t = rx; rx = -rz; rz = t; }
            out.add(new Bloque(x + rx, y + p[1], z + rz, girar(est.get(i), giro)));
        }
        return out;
    }

    /** Huella (radio) de la pieza, para el contorno en la vista previa. */
    public static int radio(Pieza p) {
        return switch (p) {
            case FAROLA, ESPANTAPAJAROS -> 1;
            case POZO, BANCO, CARRETA, LENA -> 2;
            case FUENTE, PUESTO, ARBOL -> 2;
            case HUERTO, CORRAL, CEMENTERIO, MACIZO -> 3;
            case MESA -> 1;
            case MOLINO -> 5;
            case MUELLE -> 4;
            case TENDEDERO -> 3;
            case ARBOL_GRANDE -> 4;
            case FLORES, MANTA -> 2;
            case CAMPO -> 5;
            case ESTANQUE -> 6;
        };
    }

    /** Media huella {a lo ancho (x local), a lo hondo (z local)} de la pieza sin girar. */
    public static int[] extension(Pieza p) {
        return switch (p) {
            case POZO -> new int[]{1, 2};
            case FUENTE, CARRETA, LENA, PUESTO, ARBOL -> new int[]{2, 2};
            case FAROLA -> new int[]{0, 1};
            case BANCO -> new int[]{2, 1};
            case HUERTO -> new int[]{3, 2};
            case CORRAL, CEMENTERIO -> new int[]{3, 3};
            case ESPANTAPAJAROS -> new int[]{1, 0};
            case MACIZO -> new int[]{3, 1};
            case MESA -> new int[]{1, 1};
            case MOLINO -> new int[]{5, 4};
            case MUELLE -> new int[]{2, 5};
            case TENDEDERO -> new int[]{3, 1};
            case ARBOL_GRANDE -> new int[]{4, 4};
            case FLORES -> new int[]{2, 2};
            case MANTA -> new int[]{2, 1};
            case CAMPO -> new int[]{5, 3};
            case ESTANQUE -> new int[]{6, 4};
        };
    }

    private static int DXd(int k) { return k == 1 ? 1 : k == 3 ? -1 : 0; }

    private static int DZd(int k) { return k == 0 ? -1 : k == 2 ? 1 : 0; }

    private static String girar(String s, int giro) {
        int g = Math.floorMod(giro, 4);
        for (int f = 0; f < 4; f++) s = s.replace("{F" + f + "}", "@" + GeneradorCasas.DIR[(f + g) % 4] + "@");
        s = s.replace("@", "");
        boolean impar = g % 2 == 1;
        s = s.replace("{AX}", impar ? "z" : "x").replace("{AZ}", impar ? "x" : "z").replace("{AY}", "y");
        return s;
    }

    @FunctionalInterface
    private interface Dibujo {
        void pon(int lx, int dy, int lz, String s);
    }
}
