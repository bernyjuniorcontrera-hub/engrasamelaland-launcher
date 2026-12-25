package com.bejota.pincel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Maqueta 3D que gira en el menú: cómo se verá una herramienta, un tejado o un camino antes de elegirlo. */
final class Maqueta {
    private Maqueta() {}

    /** Una muestra: su clave (para no generarla otra vez) y cómo generar sus bloques. */
    record Muestra(String clave, String titulo, Supplier<List<Bloque>> bloques) {
    }

    private record Pieza(BlockPos pos, BlockState estado) {
    }

    private static final Map<String, List<Pieza>> CACHE = new HashMap<>();
    private static final Map<String, float[]> MEDIDAS = new HashMap<>();

    // ------------------------------------------------------------------------------- muestras
    private static List<Bloque> casa(Map<Long, int[]> casillas, GeneradorCasas.Tejado t, long semilla) {
        return casa(casillas, t, semilla, ClientePincel.edificio);
    }

    private static List<Bloque> casa(Map<Long, int[]> casillas, GeneradorCasas.Tejado t, long semilla, GeneradorCasas.TipoEdificio tipo) {
        List<Bloque> b = new ArrayList<>(GeneradorCasas.generar(Casillas.plano(casillas, 0, 2, semilla, t, tipo)).bloques);
        suelo(b, -3, -3, 2 * Casillas.LADO + 3, Casillas.LADO + 5);
        return b;
    }

    private static Map<Long, int[]> casillas(int[]... cs) {
        Map<Long, int[]> m = new LinkedHashMap<>();
        for (int[] c : cs) m.put(GeneradorCasas.clave(c[0], c[1]), new int[]{c[2], c[3]});
        return m;
    }

    private static void suelo(List<Bloque> b, int x0, int z0, int x1, int z1) {
        java.util.Set<Long> ocupado = new java.util.HashSet<>();
        for (Bloque q : b) if (q.y() <= 0 && !q.estado().endsWith("air")) ocupado.add(GeneradorCasas.clave(q.x(), q.z()));
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!ocupado.contains(GeneradorCasas.clave(x, z))) b.add(new Bloque(x, 0, z, "minecraft:grass_block[snowy=false]"));
        }
    }

    static Muestra tejado(GeneradorCasas.Tejado t) {
        long semilla = t == GeneradorCasas.Tejado.AZAR ? (Util.getMillis() / 2500) : 4242 + t.ordinal();
        return new Muestra("casa:" + t + ":" + ClientePincel.edificio + ":" + semilla, "Tejado: " + t.nombre,
                () -> casa(casillas(new int[]{0, 0, 2, 0}, new int[]{1, 0, 1, 0}), t, semilla));
    }

    static Muestra edificio(GeneradorCasas.TipoEdificio tipo) {
        long semilla = tipo == GeneradorCasas.TipoEdificio.AZAR ? (Util.getMillis() / 2500) : 4300 + tipo.ordinal();
        GeneradorCasas.Tejado t = ClientePincel.tejado;
        return new Muestra("edificio:" + tipo + ":" + t + ":" + semilla, tipo.nombre,
                () -> casa(casillas(new int[]{0, 0, 2, 0}, new int[]{1, 0, 1, 0}), t, semilla, tipo));
    }

    static Muestra camino(GeneradorCaminos.Estilo e) {
        long semilla = e == GeneradorCaminos.Estilo.AZAR ? (Util.getMillis() / 2500) : 99;
        return new Muestra("camino:" + e + ":" + semilla, "Camino: " + e.nombre, () -> {
            List<Bloque> b = new ArrayList<>();
            GeneradorCaminos.Resultado r = GeneradorCaminos.generar(List.of(new int[]{0, 2}, new int[]{7, 6}, new int[]{14, 3}, new int[]{20, 7}),
                    e, (x, z) -> 0, semilla);
            for (GeneradorCaminos.Columna c : r.columnas) {
                b.add(new Bloque(c.x(), 0, c.z(), c.estado()));
                if (c.losa() != null) b.add(new Bloque(c.x(), 1, c.z(), c.losa()));
            }
            for (GeneradorCaminos.Adorno a : r.adornos) b.add(new Bloque(a.x(), a.y(), a.z(), a.estado()));
            suelo(b, -3, -3, 23, 12);
            return b;
        });
    }

    static Muestra pieza(com.bejota.pincel.nucleo.Piezas.Pieza p) {
        return new Muestra("pieza:" + p, p.nombre, () -> {
            List<Bloque> b = new ArrayList<>(com.bejota.pincel.nucleo.Piezas.generar(p, 0, 1, 0, 0, 31));
            b.removeIf(q -> q.y() <= 0 && !q.estado().contains("water") && !q.estado().contains("farmland"));
            int r = com.bejota.pincel.nucleo.Piezas.radio(p) + 1;
            suelo(b, -r, -r, r, r);
            return b;
        });
    }

    static Muestra trazado(com.bejota.pincel.nucleo.Trazados.Estilo e) {
        return new Muestra("trazado:" + e, e.nombre, () -> {
            List<Bloque> b = new ArrayList<>(com.bejota.pincel.nucleo.Trazados.generar(List.of(new int[]{0, 0}, new int[]{14, 0}, new int[]{20, 8}), e, (x, z) -> 0, 3));
            b.removeIf(q -> q.y() <= 0);
            suelo(b, -3, -3, 23, 11);
            return b;
        });
    }

    static Muestra aldea(com.bejota.pincel.nucleo.PlanAldea.Tamano t) {
        return new Muestra("aldea:" + t, "Aldea " + t.nombre.toLowerCase(), () -> {
            // plano llano: cajas de cada edificio a escala, con la plaza
            com.bejota.pincel.nucleo.PlanAldea.Plan pl = com.bejota.pincel.nucleo.PlanAldea.planificar(0, 0, t, 7, new com.bejota.pincel.nucleo.PlanAldea.Mundo() {
                public int alto(int x, int z) { return 0; }
                public boolean agua(int x, int z) { return false; }
                public boolean ocupada(int mx, int mz) { return false; }
            });
            List<Bloque> b = new ArrayList<>();
            for (com.bejota.pincel.nucleo.PlanAldea.Edificio e : pl.edificios()) {
                for (Map.Entry<Long, int[]> c : e.casillas().entrySet()) {
                    int mx = GeneradorCasas.cx(c.getKey()), mz = GeneradorCasas.cz(c.getKey());
                    int h = c.getValue()[1] == Casillas.EDIFICIO ? c.getValue()[0] : 0;
                    String muro = e.tipo() == GeneradorCasas.TipoEdificio.CAPILLA ? "minecraft:stone_bricks" : e.tipo() == GeneradorCasas.TipoEdificio.GRANERO ? "minecraft:spruce_planks" : "minecraft:white_terracotta";
                    for (int dy = 1; dy <= h; dy++) b.add(new Bloque(mx, dy, mz, dy == h ? "minecraft:dark_oak_planks" : muro));
                }
            }
            int rr = (t.anillos + 1);
            for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) {
                boolean plaza = Math.abs(x) <= 1 && Math.abs(z) <= 1;
                b.add(new Bloque(x, 0, z, plaza ? "minecraft:stone_bricks" : "minecraft:grass_block[snowy=false]"));
            }
            b.add(new Bloque(0, 1, 0, "minecraft:water_cauldron[level=3]"));
            return b;
        });
    }

    static Muestra herramienta(Modo m) {
        return switch (m) {
            case CASA, TEJADO -> edificio(ClientePincel.edificio);
            case PORCHE -> new Muestra("porche", "Casa con porche", () -> casa(casillas(new int[]{0, 0, 1, 0}, new int[]{1, 0, 1, Casillas.PORCHE}), GeneradorCasas.Tejado.PINO, 77));
            case MARQUESINA -> new Muestra("marquesina", "Marquesina", () -> {
                List<Bloque> b = new ArrayList<>(GeneradorCasas.generar(Casillas.plano(casillas(new int[]{0, 0, 1, Casillas.MARQUESINA}), 0, 2, 5, GeneradorCasas.Tejado.PINO)).bloques);
                suelo(b, -2, -2, Casillas.LADO + 1, Casillas.LADO + 1);
                return b;
            });
            case CAMINO -> camino(ClientePincel.estilo);
            case DECORAR -> pieza(ClientePincel.pieza);
            case TRAZADO -> trazado(ClientePincel.trazado);
            case ALDEA -> aldea(ClientePincel.tamano);
            case TERRENO -> new Muestra("terreno", "Allanar con borde suave", () -> {
                List<Bloque> b = new ArrayList<>();
                for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
                    double d = Math.sqrt(x * x + z * z) / 8.0;
                    double natural = 2 + 2 * Math.sin(x * 0.7) * Math.cos(z * 0.5);
                    double w = d < 0.6 ? 1 : Math.max(0, 1 - (d - 0.6) / 0.4);
                    int h = (int) Math.round(natural + (2 - natural) * w);
                    for (int y = 0; y < h; y++) b.add(new Bloque(x, y, z, "minecraft:dirt"));
                    b.add(new Bloque(x, h, z, "minecraft:grass_block[snowy=false]"));
                }
                return b;
            });
            case BOSQUE -> new Muestra("bosque", "Bosque", () -> {
                List<Bloque> b = new ArrayList<>();
                int[][] pos = {{0, 0}, {5, 2}, {-4, 3}, {2, -5}, {-3, -4}, {6, -3}};
                for (int i = 0; i < pos.length; i++) b.addAll(com.bejota.pincel.nucleo.Piezas.generar(com.bejota.pincel.nucleo.Piezas.Pieza.ARBOL, pos[i][0], 1, pos[i][1], 0, i * 13 + 1));
                suelo(b, -8, -8, 9, 7);
                return b;
            });
            case BORRADOR -> new Muestra("arbol", "Borrar también quita árboles y maleza", () -> {
                List<Bloque> b = new ArrayList<>();
                for (int y = 1; y <= 5; y++) b.add(new Bloque(3, y, 3, "minecraft:oak_log[axis=y]"));
                for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) for (int y = 4; y <= 7; y++) {
                    int d = Math.abs(x - 3) + Math.abs(z - 3);
                    if ((y <= 5 && d <= 3 && !(x == 3 && z == 3)) || (y > 5 && d <= 1)) b.add(new Bloque(x, y, z, "minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]"));
                }
                String[] plantas = {"minecraft:short_grass", "minecraft:fern", "minecraft:dandelion", "minecraft:poppy", "minecraft:short_grass"};
                for (int i = 0; i < 9; i++) b.add(new Bloque((i * 5) % 8, 1, (i * 3) % 8, plantas[i % plantas.length]));
                suelo(b, -1, -1, 8, 8);
                return b;
            });
        };
    }

    // ------------------------------------------------------------------------------- dibujo
    private static List<Pieza> piezas(Muestra m) {
        return CACHE.computeIfAbsent(m.clave(), k -> {
            if (CACHE.size() > 40) CACHE.clear();
            Minecraft mc = Minecraft.getInstance();
            Map<BlockPos, BlockState> todo = new LinkedHashMap<>();
            for (Bloque b : m.bloques().get()) {
                if (b.estado().endsWith(":air")) continue;
                BlockState st = Bloques.estado(mc.level, b.estado());
                if (!st.isAir()) todo.put(new BlockPos(b.x(), b.y(), b.z()), st);
            }
            List<Pieza> out = new ArrayList<>();
            float[] caja = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (Map.Entry<BlockPos, BlockState> e : todo.entrySet()) {
                BlockPos p = e.getKey();
                boolean oculto = true;
                for (var d : net.minecraft.core.Direction.values()) {
                    BlockState v = todo.get(p.relative(d));
                    if (v == null || !v.canOcclude()) { oculto = false; break; }
                }
                if (oculto) continue;
                out.add(new Pieza(p, e.getValue()));
                caja[0] = Math.min(caja[0], p.getX()); caja[1] = Math.min(caja[1], p.getY()); caja[2] = Math.min(caja[2], p.getZ());
                caja[3] = Math.max(caja[3], p.getX() + 1); caja[4] = Math.max(caja[4], p.getY() + 1); caja[5] = Math.max(caja[5], p.getZ() + 1);
            }
            MEDIDAS.put(k, caja);
            return out;
        });
    }

    /** Dibuja la maqueta girando dentro del rectángulo (x, y, w, h), con un marco y su título. */
    static void dibujar(GuiGraphics g, Muestra m, int x, int y, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        g.fill(x, y, x + w, y + h, 0x88000000);
        g.fill(x, y, x + w, y + 1, 0x66FFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0x66FFFFFF);
        g.fill(x, y, x + 1, y + h, 0x66FFFFFF);
        g.fill(x + w - 1, y, x + w, y + h, 0x66FFFFFF);
        g.drawCenteredString(mc.font, m.titulo(), x + w / 2, y + 5, 0xFFFFFF);
        List<Pieza> piezas = piezas(m);
        float[] c = MEDIDAS.get(m.clave());
        if (piezas.isEmpty() || c == null) return;
        float tam = Math.max(c[3] - c[0], Math.max((c[4] - c[1]) * 1.2f, c[5] - c[2]));
        float escala = Math.min(w, h - 16) / (tam * 1.25f);
        float angulo = (Util.getMillis() % 12000L) / 12000f * 360f;
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2f, y + 10 + (h - 10) / 2f, 400);
        pose.scale(escala, -escala, escala);
        pose.mulPose(Axis.XP.rotationDegrees(28));
        pose.mulPose(Axis.YP.rotationDegrees(angulo));
        pose.translate(-(c[0] + c[3]) / 2f, -(c[1] + c[4]) / 2f, -(c[2] + c[5]) / 2f);
        Lighting.setupFor3DItems();
        BlockRenderDispatcher br = mc.getBlockRenderer();
        var buf = g.bufferSource();
        for (Pieza p : piezas) {
            if (p.estado.getRenderShape() != RenderShape.MODEL) continue;
            pose.pushPose();
            pose.translate(p.pos.getX(), p.pos.getY(), p.pos.getZ());
            br.renderSingleBlock(p.estado, pose, buf, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        g.flush();
        pose.popPose();
    }
}
