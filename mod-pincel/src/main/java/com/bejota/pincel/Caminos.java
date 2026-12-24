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

    public static void construir(ServerLevel level, ServerPlayer p, List<BlockPos> puntosRecibidos, int estiloN, long semilla) {
        if (!Bloques.permitido(p)) return;
        List<BlockPos> puntos = puntosRecibidos.size() > MAX_PUNTOS ? puntosRecibidos.subList(0, MAX_PUNTOS) : puntosRecibidos;
        if (puntos.size() < 2) {
            Bloques.aviso(p, "Marca al menos 2 puntos.", ChatFormatting.GRAY);
            return;
        }
        for (int i = 1; i < puntos.size(); i++) if (puntos.get(i).distManhattan(puntos.get(i - 1)) > 128) return;
        if (puntos.get(0).distToCenterSqr(p.position()) > 200 * 200) return;
        GeneradorCaminos.Estilo estilo = GeneradorCaminos.Estilo.values()[Math.floorMod(estiloN, GeneradorCaminos.Estilo.values().length)];
        List<int[]> pts = new ArrayList<>();
        for (BlockPos b : puntos) pts.add(new int[]{b.getX(), b.getZ()});
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        BlockState puente = Blocks.SPRUCE_PLANKS.defaultBlockState();
        int n = 0;
        GeneradorCaminos.Resultado res = GeneradorCaminos.generar(pts, estilo, (x, z) -> Terreno.superficie(level, x, z), semilla);
        for (GeneradorCaminos.Columna c : res.columnas) {
            BlockPos pos = new BlockPos(c.x(), c.y(), c.z());
            BlockState actual = level.getBlockState(pos);
            BlockState nuevo = actual.getFluidState().isEmpty() ? Bloques.estado(level, c.estado()) : puente;
            antes.putIfAbsent(pos, actual);
            level.setBlock(pos, nuevo, Bloques.FLAGS);
            n++;
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos arriba = pos.above(dy);
                BlockState st = level.getBlockState(arriba);
                if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                    antes.putIfAbsent(arriba, st);
                    level.setBlock(arriba, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
                }
            }
        }
        // adornos a los lados (hierba, flores, faroles): solo donde hay aire o plantas
        for (GeneradorCaminos.Adorno a : res.adornos) {
            BlockPos pos = new BlockPos(a.x(), a.y(), a.z());
            BlockState st = level.getBlockState(pos);
            if (!(st.isAir() || (st.canBeReplaced() && st.getFluidState().isEmpty()))) continue;
            BlockState nuevo = Bloques.estado(level, a.estado());
            if (!a.estado().contains("fence") && !a.estado().contains("lantern") && !nuevo.canSurvive(level, pos)) continue;
            antes.putIfAbsent(pos, st);
            level.setBlock(pos, nuevo, Bloques.FLAGS);
        }
        Obras.registrarCamino(level, p, antes);
        Bloques.aviso(p, "Camino de " + res.descripcion + " (" + n + " bloques). Ctrl+Z para deshacerlo.", ChatFormatting.GOLD);
    }
}
