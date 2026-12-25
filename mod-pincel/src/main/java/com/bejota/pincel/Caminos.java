package com.bejota.pincel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Construir el camino que el jugador trazó con puntos en el cliente (con la misma semilla que su vista previa). */
public final class Caminos {
    private Caminos() {}

    public static final int MAX_PUNTOS = 40;

    /** Terreno para el generador: la superficie, sin pisar las casas del pincel (ni un bloque alrededor). */
    static GeneradorCaminos.Terreno terreno(ServerLevel level) {
        java.util.Set<Long> casas = new java.util.HashSet<>();
        for (DatosObras.Casa c : DatosObras.de(level).casas.values()) casas.addAll(c.casillas.keySet());
        return GeneradorCaminos.Terreno.con((x, z) -> Terreno.superficie(level, x, z),
                (x, z) -> !casas.contains(com.bejota.pincel.nucleo.GeneradorCasas.clave(com.bejota.pincel.nucleo.Casillas.casilla(x), com.bejota.pincel.nucleo.Casillas.casilla(z))),
                (x, z) -> esAgua(level, x, z));
    }

    /** ¿Hay agua (o lava) en la superficie de esa columna? */
    static boolean esAgua(net.minecraft.world.level.Level level, int x, int z) {
        return !level.getFluidState(new BlockPos(x, Terreno.superficie(level, x, z), z)).isEmpty();
    }

    private static final java.util.Set<String> SUELO_CAMINO = java.util.Set.of(
            "dirt_path", "packed_mud", "mud_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks",
            "polished_andesite", "cobblestone", "mossy_cobblestone", "smooth_stone", "spruce_planks", "oak_planks",
            "spruce_slab", "stone_brick_slab", "mud_brick_slab", "cobblestone_slab", "mossy_cobblestone_slab");

    /** ¿Hay un camino (o un puente) en esa columna? Para dejar puerta en murallas y cercas. */
    public static boolean esCamino(net.minecraft.world.level.Level level, int x, int z) {
        int y = Terreno.superficie(level, x, z);
        for (int dy = 1; dy >= 0; dy--) {
            BlockState st = level.getBlockState(new BlockPos(x, y + dy, z));
            if (st.isAir()) continue;
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock());
            if (id.getNamespace().equals("minecraft") && SUELO_CAMINO.contains(id.getPath())) return true;
            if (dy == 0) return false;
        }
        return false;
    }

    /** Pone el camino: terraplén o desmonte hasta su altura suavizada, losas en las cuestas, puente con barandilla sobre el agua. */
    static int poner(ServerLevel level, GeneradorCaminos.Resultado res, Map<BlockPos, BlockState> antes) {
        BlockState puente = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState baranda = Blocks.SPRUCE_FENCE.defaultBlockState();
        boolean piedra = res.estilo != GeneradorCaminos.Estilo.TIERRA && res.estilo != GeneradorCaminos.Estilo.SILVESTRE && res.estilo != GeneradorCaminos.Estilo.SENDERO;
        BlockState relleno = (piedra ? Blocks.COBBLESTONE : Blocks.DIRT).defaultBlockState();
        int n = 0;
        java.util.List<BlockPos> ajustar = new ArrayList<>();
        for (GeneradorCaminos.Columna c : res.columnas) {
            if (c.puente()) {
                // puente: tablero en el aire sobre el agua, pilares hasta el fondo
                BlockPos pos = new BlockPos(c.x(), c.y(), c.z());
                cambiar(level, antes, pos, Bloques.estado(level, c.estado()));
                n++;
                if (c.losa() != null) cambiar(level, antes, pos.above(), Bloques.estado(level, c.losa()));
                for (int dy = c.losa() != null ? 2 : 1; dy <= 3; dy++) {
                    BlockPos q = pos.above(dy);
                    BlockState st = level.getBlockState(q);
                    if (!st.isAir() && (st.canBeReplaced() || st.is(net.minecraft.tags.BlockTags.LEAVES))) cambiar(level, antes, q, Blocks.AIR.defaultBlockState());
                }
                if (c.pilar() != null) {
                    BlockState pilar = Bloques.estado(level, c.pilar());
                    for (int y = c.y() - 1; y > c.y() - 24 && y > level.getMinBuildHeight(); y--) {
                        BlockPos q = new BlockPos(c.x(), y, c.z());
                        BlockState st = level.getBlockState(q);
                        if (!(st.isAir() || st.canBeReplaced() || !st.getFluidState().isEmpty())) break;
                        cambiar(level, antes, q, pilar);
                    }
                }
                continue;
            }
            BlockPos suelo = new BlockPos(c.x(), c.suelo(), c.z());
            boolean agua = !level.getBlockState(suelo).getFluidState().isEmpty();
            int y = agua ? Math.max(c.y(), c.suelo()) : c.y();
            // desmonte: quitar lo que sobra encima de la altura del camino
            for (int yy = y + 1; yy <= c.suelo(); yy++) cambiar(level, antes, new BlockPos(c.x(), yy, c.z()), Blocks.AIR.defaultBlockState());
            // terraplén: rellenar hasta la altura del camino
            for (int yy = c.suelo() + 1; yy < y; yy++) cambiar(level, antes, new BlockPos(c.x(), yy, c.z()), relleno);
            BlockPos pos = new BlockPos(c.x(), y, c.z());
            cambiar(level, antes, pos, agua ? puente : Bloques.estado(level, c.estado()));
            n++;
            int libreDesde = 1;
            if (c.losa() != null && !agua) { cambiar(level, antes, pos.above(), Bloques.estado(level, c.losa())); libreDesde = 2; }
            if (agua && c.borde()) { cambiar(level, antes, pos.above(), baranda); ajustar.add(pos.above()); libreDesde = 2; }
            for (int dy = libreDesde; dy <= libreDesde + 1; dy++) {
                BlockPos arriba = pos.above(dy);
                BlockState st = level.getBlockState(arriba);
                if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) cambiar(level, antes, arriba, Blocks.AIR.defaultBlockState());
            }
        }
        // adornos a los lados (hierba, flores, arbustos, faroles): solo donde hay aire o plantas
        for (GeneradorCaminos.Adorno a : res.adornos) {
            BlockPos pos = new BlockPos(a.x(), a.y(), a.z());
            BlockState st = level.getBlockState(pos);
            if (!(st.isAir() || (st.canBeReplaced() && st.getFluidState().isEmpty()))) continue;
            BlockState nuevo = Bloques.estado(level, a.estado());
            boolean fijo = a.estado().contains("fence") || a.estado().contains("lantern") || a.estado().contains("wall") || a.estado().contains("leaves") || a.estado().contains("cobble");
            if (!fijo && !nuevo.canSurvive(level, pos)) continue;
            cambiar(level, antes, pos, nuevo);
            if (a.estado().contains("fence") || a.estado().contains("wall")) ajustar.add(pos);
        }
        for (BlockPos q : ajustar) Bloques.ajustarForma(level, q);
        return n;
    }

    static void cambiar(ServerLevel level, Map<BlockPos, BlockState> antes, BlockPos pos, BlockState nuevo) {
        antes.putIfAbsent(pos, level.getBlockState(pos));
        level.setBlock(pos, nuevo, Bloques.FLAGS);
    }

    public static void construir(ServerLevel level, ServerPlayer p, List<BlockPos> puntosRecibidos, int estiloN, long semilla) {
        if (!Bloques.permitido(p)) return;
        List<BlockPos> puntos = puntosRecibidos.size() > MAX_PUNTOS ? puntosRecibidos.subList(0, MAX_PUNTOS) : puntosRecibidos;
        if (puntos.size() < 2) {
            Bloques.aviso(p, "Marca al menos 2 puntos.", ChatFormatting.GRAY);
            return;
        }
        for (int i = 1; i < puntos.size(); i++) if (puntos.get(i).distManhattan(puntos.get(i - 1)) > 128) return;
        if (p != null && puntos.get(0).distToCenterSqr(p.position()) > 200 * 200) return;
        GeneradorCaminos.Estilo estilo = GeneradorCaminos.Estilo.values()[Math.floorMod(estiloN, GeneradorCaminos.Estilo.values().length)];
        List<int[]> pts = new ArrayList<>();
        for (BlockPos b : puntos) pts.add(new int[]{b.getX(), b.getZ()});
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        GeneradorCaminos.Resultado res = GeneradorCaminos.generar(pts, estilo, terreno(level), semilla);
        int n = poner(level, res, antes);
        Obras.registrarCamino(level, p, antes);
        Bloques.aviso(p, "Camino de " + res.descripcion + " (" + n + " bloques). Ctrl+Z para deshacerlo.", ChatFormatting.GOLD);
    }
}
