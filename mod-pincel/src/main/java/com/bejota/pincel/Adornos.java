package com.bejota.pincel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.bejota.pincel.nucleo.Piezas;
import com.bejota.pincel.nucleo.Trazados;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Herramientas Decorar (piezas sueltas) y Trazado (murallas, empalizadas, cercas, setos). Se borran y deshacen como los caminos. */
public final class Adornos {
    private Adornos() {}

    /** Pone una lista de bloques guardando lo que había (para deshacer y borrar). */
    static void poner(ServerLevel level, List<Bloque> bloques, Map<BlockPos, BlockState> antes) {
        List<BlockPos> puestos = new ArrayList<>();
        for (Bloque b : bloques) {
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            antes.putIfAbsent(pos, level.getBlockState(pos));
            Bloques.poner(level, pos, b.estado());
            puestos.add(pos);
        }
        for (BlockPos p : puestos) Bloques.ajustarForma(level, p);
    }

    /** Quita la hierba alta y las flores de la huella antes de poner una pieza. */
    static void despejar(ServerLevel level, int x0, int z0, int x1, int z1, Map<BlockPos, BlockState> antes) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int y = Terreno.superficie(level, x, z);
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos pos = new BlockPos(x, y + dy, z);
                BlockState st = level.getBlockState(pos);
                if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                    antes.putIfAbsent(pos, st);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
                }
            }
        }
    }

    public static void pieza(ServerLevel level, ServerPlayer p, BlockPos centro, int piezaN, int giro, long semilla) {
        if (!Bloques.permitido(p)) return;
        if (p != null && centro.distToCenterSqr(p.position()) > 200 * 200) return;
        Piezas.Pieza pieza = Piezas.Pieza.values()[Math.floorMod(piezaN, Piezas.Pieza.values().length)];
        int y = Terreno.superficie(level, centro.getX(), centro.getZ()) + 1;
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        int r = Piezas.radio(pieza);
        despejar(level, centro.getX() - r, centro.getZ() - r, centro.getX() + r, centro.getZ() + r, antes);
        poner(level, Piezas.generar(pieza, centro.getX(), y, centro.getZ(), giro, semilla), antes);
        Obras.registrarCamino(level, p, antes);
        Bloques.aviso(p, pieza.nombre + " puesto. Borrar lo quita · Ctrl+Z para deshacer.", ChatFormatting.GOLD);
    }

    public static void trazado(ServerLevel level, ServerPlayer p, List<BlockPos> puntos, int estiloN, long semilla) {
        if (!Bloques.permitido(p)) return;
        if (puntos.size() < 2) {
            Bloques.aviso(p, "Marca al menos 2 puntos.", ChatFormatting.GRAY);
            return;
        }
        if (puntos.size() > Caminos.MAX_PUNTOS) puntos = puntos.subList(0, Caminos.MAX_PUNTOS);
        for (int i = 1; i < puntos.size(); i++) if (puntos.get(i).distManhattan(puntos.get(i - 1)) > 128) return;
        if (p != null && puntos.get(0).distToCenterSqr(p.position()) > 200 * 200) return;
        Trazados.Estilo estilo = Trazados.Estilo.values()[Math.floorMod(estiloN, Trazados.Estilo.values().length)];
        List<int[]> pts = new ArrayList<>();
        for (BlockPos b : puntos) pts.add(new int[]{b.getX(), b.getZ()});
        java.util.Set<Long> casas = new java.util.HashSet<>();
        for (DatosObras.Casa c : DatosObras.de(level).casas.values()) casas.addAll(c.casillas.keySet());
        List<Bloque> bl = new ArrayList<>();
        for (Bloque b : Trazados.generar(pts, estilo, Trazados.Terreno.con((x, z) -> Terreno.superficie(level, x, z), (x, z) -> Caminos.esCamino(level, x, z)), semilla))
            if (!casas.contains(GeneradorCasas.clave(Casillas.casilla(b.x()), Casillas.casilla(b.z())))) bl.add(b);
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        poner(level, bl, antes);
        Obras.registrarCamino(level, p, antes);
        Bloques.aviso(p, "Trazado de " + estilo.nombre.toLowerCase() + " hecho (" + bl.size() + " bloques). Borrar lo quita · Ctrl+Z para deshacer.", ChatFormatting.GOLD);
    }
}
