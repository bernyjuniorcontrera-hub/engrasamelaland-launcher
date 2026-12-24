package com.bejota.pincel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Pala de caminos: puntos por jugador, vista previa con partículas, construir y deshacer. */
public final class Caminos {
    private Caminos() {}

    public static final int MAX_PUNTOS = 40;
    private static final Map<UUID, List<BlockPos>> PUNTOS = new HashMap<>();
    private static final Map<UUID, Deque<Map<BlockPos, BlockState>>> HISTORIAL = new HashMap<>();

    /** Altura del bloque de superficie, sin contar hierba alta ni flores. */
    static int superficie(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        while (y > level.getMinBuildHeight()) {
            BlockState st = level.getBlockState(new BlockPos(x, y, z));
            if (st.canBeReplaced() && st.getFluidState().isEmpty()) y--;
            else break;
        }
        return y;
    }

    public static void punto(ServerLevel level, ServerPlayer p, BlockPos pos) {
        List<BlockPos> lista = PUNTOS.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
        if (lista.size() >= MAX_PUNTOS) {
            Bloques.aviso(p, "Máximo " + MAX_PUNTOS + " puntos por camino.", ChatFormatting.GRAY);
            return;
        }
        if (!lista.isEmpty() && lista.get(lista.size() - 1).distManhattan(pos) > 96) {
            Bloques.aviso(p, "Ese punto está muy lejos del anterior (máximo 96 bloques).", ChatFormatting.GRAY);
            return;
        }
        lista.add(pos);
        mostrar(level, p, lista);
        Bloques.aviso(p, "Punto " + lista.size() + " marcado. Agáchate + clic en el suelo para construir.", ChatFormatting.GOLD);
    }

    /** Partículas en los puntos y por donde pasará el camino. */
    private static void mostrar(ServerLevel level, ServerPlayer p, List<BlockPos> lista) {
        for (BlockPos b : lista) {
            level.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, b.getX() + .5, b.getY() + 1.3, b.getZ() + .5, 8, .25, .3, .25, 0);
        }
        if (lista.size() < 2) return;
        List<int[]> pts = new ArrayList<>();
        for (BlockPos b : lista) pts.add(new int[]{b.getX(), b.getZ()});
        for (GeneradorCaminos.Columna c : GeneradorCaminos.generar(pts, 1.2, GeneradorCaminos.Estilo.TIERRA, (x, z) -> superficie(level, x, z), 1)) {
            level.sendParticles(p, ParticleTypes.END_ROD, true, c.x() + .5, c.y() + 1.15, c.z() + .5, 1, 0, 0, 0, 0);
        }
    }

    public static void construir(ServerLevel level, ServerPlayer p, GeneradorCaminos.Estilo estilo) {
        List<BlockPos> lista = PUNTOS.getOrDefault(p.getUUID(), List.of());
        if (lista.size() < 2) {
            Bloques.aviso(p, "Marca al menos 2 puntos con clic derecho en el suelo.", ChatFormatting.GRAY);
            return;
        }
        List<int[]> pts = new ArrayList<>();
        for (BlockPos b : lista) pts.add(new int[]{b.getX(), b.getZ()});
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        BlockState puente = Blocks.SPRUCE_PLANKS.defaultBlockState();
        long semilla = level.getGameTime() ^ p.getRandom().nextLong();
        int n = 0;
        GeneradorCaminos.Resultado res = GeneradorCaminos.generar(pts, estilo, (x, z) -> superficie(level, x, z), semilla);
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
        Deque<Map<BlockPos, BlockState>> h = HISTORIAL.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
        h.push(antes);
        while (h.size() > 10) h.removeLast();
        PUNTOS.remove(p.getUUID());
        Bloques.aviso(p, "Camino de " + res.descripcion + " (" + n + " bloques). Agáchate + clic al aire para deshacerlo.", ChatFormatting.GOLD);
    }

    public static void deshacer(ServerLevel level, ServerPlayer p) {
        List<BlockPos> lista = PUNTOS.get(p.getUUID());
        if (lista != null && !lista.isEmpty()) {
            PUNTOS.remove(p.getUUID());
            Bloques.aviso(p, "Puntos borrados.", ChatFormatting.GOLD);
            return;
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
        Deque<Map<BlockPos, BlockState>> h = HISTORIAL.get(p.getUUID());
        if (h == null || h.isEmpty()) {
            Bloques.aviso(p, "No hay ningún camino que deshacer.", ChatFormatting.GRAY);
            return;
        }
        for (Map.Entry<BlockPos, BlockState> e : h.pop().entrySet()) level.setBlock(e.getKey(), e.getValue(), Bloques.FLAGS);
        Bloques.aviso(p, "Camino deshecho.", ChatFormatting.GOLD);
    }
}
