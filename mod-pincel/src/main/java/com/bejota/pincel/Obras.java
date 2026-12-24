package com.bejota.pincel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.bejota.pincel.nucleo.GeneradorCasas.casilla;
import static com.bejota.pincel.nucleo.GeneradorCasas.clave;
import static com.bejota.pincel.nucleo.GeneradorCasas.cx;
import static com.bejota.pincel.nucleo.GeneradorCasas.cz;

/** Pintar y borrar casillas, y rehacer las casas afectadas en el mundo. */
public final class Obras {
    private Obras() {}

    public static final int MAX_CASILLAS = 48;
    private static final int[][] CRUZ = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private static Map<Long, Integer> pisos(DatosObras d) {
        Map<Long, Integer> m = new LinkedHashMap<>();
        for (Map.Entry<Long, int[]> e : d.casillas.entrySet()) m.put(e.getKey(), e.getValue()[0]);
        return m;
    }

    /** Índice de dirección del núcleo (0 norte, 1 este, 2 sur, 3 oeste). */
    private static int dir(Direction d) {
        return switch (d) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
    }

    public static void pintar(ServerLevel level, ServerPlayer p, BlockPos suelo, GeneradorCasas.Tejado tejado) {
        DatosObras d = DatosObras.de(level);
        int mx = casilla(suelo.getX()), mz = casilla(suelo.getZ());
        long k = clave(mx, mz);
        Map<Long, Integer> antesMapa = pisos(d);
        Set<Long> antes = new HashSet<>(GeneradorCasas.conectadas(antesMapa, k));
        for (int[] c : CRUZ) antes.addAll(GeneradorCasas.conectadas(antesMapa, clave(mx + c[0], mz + c[1])));

        int[] v = d.casillas.get(k);
        if (v != null) {
            if (v[0] >= GeneradorCasas.MAX_PISOS) {
                Bloques.aviso(p, "Esta casilla ya tiene " + GeneradorCasas.MAX_PISOS + " pisos (el máximo).", ChatFormatting.GRAY);
                return;
            }
            v[0]++;
        } else {
            if (antes.size() + 1 > MAX_CASILLAS) {
                Bloques.aviso(p, "La casa no puede pasar de " + MAX_CASILLAS + " casillas.", ChatFormatting.GRAY);
                return;
            }
            int base = suelo.getY();
            for (long a : antes) base = Math.min(base, d.casillas.get(a)[1]);
            if (antes.isEmpty()) base = suelo.getY();
            // la puerta mira hacia donde estaba el jugador al pintar la primera casilla
            int puerta = antes.isEmpty() ? dir(p.getDirection().getOpposite()) : -1;
            // la semilla decide el estilo de la casa; las casillas nuevas heredan la de su casa
            int semilla = p.getRandom().nextInt();
            for (long a : antes) { semilla = d.casillas.get(a)[4]; if (d.casillas.get(a)[2] >= 0) break; }
            d.casillas.put(k, new int[]{1, base, puerta, tejado.ordinal(), semilla});
        }
        reconstruir(level, d, antes, Set.of(k));
        int total = GeneradorCasas.conectadas(pisos(d), k).size();
        Bloques.aviso(p, "Casa: " + total + (total == 1 ? " casilla" : " casillas") + " · esta casilla tiene " + d.casillas.get(k)[0]
                + (d.casillas.get(k)[0] == 1 ? " piso" : " pisos"), ChatFormatting.GOLD);
    }

    public static void borrar(ServerLevel level, ServerPlayer p, BlockPos suelo) {
        DatosObras d = DatosObras.de(level);
        long k = clave(casilla(suelo.getX()), casilla(suelo.getZ()));
        int[] v = d.casillas.get(k);
        if (v == null) {
            Bloques.aviso(p, "Aquí no hay ninguna casilla pintada.", ChatFormatting.GRAY);
            return;
        }
        Set<Long> antes = new HashSet<>(GeneradorCasas.conectadas(pisos(d), k));
        v[0]--;
        if (v[0] <= 0) {
            int dirPuerta = v[2], tejado = v[3];
            d.casillas.remove(k);
            // si era la casilla con la puerta, pasa la puerta a otra casilla de la casa
            if (dirPuerta >= 0) {
                for (long a : antes) {
                    if (a != k && d.casillas.containsKey(a)) {
                        d.casillas.get(a)[2] = dirPuerta;
                        d.casillas.get(a)[3] = tejado;
                        d.casillas.get(a)[4] = v[4];
                        break;
                    }
                }
            }
        }
        reconstruir(level, d, antes, antes);
        Bloques.aviso(p, v[0] <= 0 ? "Casilla borrada." : "Piso quitado: quedan " + v[0] + ".", ChatFormatting.GOLD);
    }

    /** Cambia el tejado de la casa que contiene la casilla. */
    public static void cambiarTejado(ServerLevel level, ServerPlayer p, BlockPos suelo, GeneradorCasas.Tejado tejado) {
        DatosObras d = DatosObras.de(level);
        long k = clave(casilla(suelo.getX()), casilla(suelo.getZ()));
        Set<Long> casa = GeneradorCasas.conectadas(pisos(d), k);
        if (casa.isEmpty()) {
            Bloques.aviso(p, "Haz clic sobre una casa hecha con el pincel.", ChatFormatting.GRAY);
            return;
        }
        // "Al azar" sortea otra vez todo el estilo de la casa (maderas, ventanas, tejado, balcones...)
        int semilla = p.getRandom().nextInt();
        for (long a : casa) {
            d.casillas.get(a)[3] = tejado.ordinal();
            if (tejado == GeneradorCasas.Tejado.AZAR) d.casillas.get(a)[4] = semilla;
        }
        reconstruir(level, d, casa, casa);
        Bloques.aviso(p, tejado == GeneradorCasas.Tejado.AZAR ? "Casa rehecha con otro estilo al azar." : "Tejado de " + tejado.nombre.toLowerCase() + " puesto.", ChatFormatting.GOLD);
    }

    /** Borra la casilla con todos sus pisos. */
    public static void borrarCasilla(ServerLevel level, ServerPlayer p, BlockPos suelo) {
        DatosObras d = DatosObras.de(level);
        long k = clave(casilla(suelo.getX()), casilla(suelo.getZ()));
        int[] v = d.casillas.get(k);
        if (v == null) {
            Bloques.aviso(p, "Aquí no hay ninguna casilla pintada.", ChatFormatting.GRAY);
            return;
        }
        v[0] = 1;
        borrar(level, p, suelo);
    }

    private static void reconstruir(ServerLevel level, DatosObras d, Set<Long> viejas, Set<Long> semillas) {
        restaurar(level, d, viejas);
        Map<Long, Integer> mapa = pisos(d);
        Set<Long> pendientes = new HashSet<>(semillas);
        pendientes.addAll(viejas);
        // casas vecinas (en diagonal) cuyo alero pudo quedar dentro de la zona restaurada
        for (long a : viejas) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) pendientes.add(clave(cx(a) + dx, cz(a) + dz));
        }
        Set<Long> hechas = new HashSet<>();
        for (long s : pendientes) {
            if (!mapa.containsKey(s) || hechas.contains(s)) continue;
            Set<Long> casa = GeneradorCasas.conectadas(mapa, s);
            hechas.addAll(casa);
            construir(level, d, casa);
        }
        d.setDirty();
    }

    /** Devuelve a su estado original los bloques que el pincel puso alrededor de estas casillas. */
    private static void restaurar(ServerLevel level, DatosObras d, Set<Long> casillas) {
        if (casillas.isEmpty()) return;
        List<Map.Entry<Long, BlockState>> volver = new ArrayList<>();
        for (Iterator<Map.Entry<Long, BlockState>> it = d.originales.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, BlockState> e = it.next();
            BlockPos pos = BlockPos.of(e.getKey());
            boolean dentro = false;
            for (int dx = -1; dx <= 1 && !dentro; dx++)
                for (int dz = -1; dz <= 1 && !dentro; dz++)
                    dentro = casillas.contains(clave(casilla(pos.getX() + dx), casilla(pos.getZ() + dz)));
            if (dentro) {
                volver.add(e);
                it.remove();
            }
        }
        volver.sort((a, b) -> Integer.compare(BlockPos.of(a.getKey()).getY(), BlockPos.of(b.getKey()).getY()));
        for (Map.Entry<Long, BlockState> e : volver) level.setBlock(BlockPos.of(e.getKey()), e.getValue(), Bloques.FLAGS);
    }

    private static void guardar(ServerLevel level, DatosObras d, BlockPos pos) {
        d.originales.putIfAbsent(pos.asLong(), level.getBlockState(pos));
    }

    private static void construir(ServerLevel level, DatosObras d, Set<Long> casa) {
        GeneradorCasas.Casa c = new GeneradorCasas.Casa();
        c.base = Integer.MAX_VALUE;
        long puerta = -1;
        for (Map.Entry<Long, int[]> e : d.casillas.entrySet()) {
            if (!casa.contains(e.getKey())) continue;
            int[] v = e.getValue();
            c.pisos.put(e.getKey(), v[0]);
            c.base = Math.min(c.base, v[1]);
            if (puerta == -1 && v[2] >= 0) {
                puerta = e.getKey();
                c.dirPuerta = v[2];
                c.tejado = GeneradorCasas.Tejado.values()[Math.floorMod(v[3], GeneradorCasas.Tejado.values().length)];
                c.semilla = v[4];
            }
        }
        if (puerta == -1) {
            puerta = c.pisos.keySet().iterator().next();
            c.tejado = GeneradorCasas.Tejado.values()[Math.floorMod(d.casillas.get(puerta)[3], GeneradorCasas.Tejado.values().length)];
            c.semilla = d.casillas.get(puerta)[4];
        }
        c.casillaPuerta = puerta;
        GeneradorCasas.Resultado r = GeneradorCasas.generar(c);

        List<BlockPos> puestos = new ArrayList<>();
        for (Bloque b : r.bloques) {
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            guardar(level, d, pos);
            level.setBlock(pos, Bloques.estado(level, b.estado()), Bloques.FLAGS);
            puestos.add(pos);
        }
        // cimientos: rellenar hacia abajo hasta tocar suelo firme
        BlockState piedra = Blocks.COBBLESTONE.defaultBlockState();
        for (int[] col : r.cimientos) {
            for (int y = c.base - 1; y > c.base - 12 && y > level.getMinBuildHeight(); y--) {
                BlockPos pos = new BlockPos(col[0], y, col[1]);
                BlockState st = level.getBlockState(pos);
                if (!(st.isAir() || st.canBeReplaced() || !st.getFluidState().isEmpty())) break;
                guardar(level, d, pos);
                level.setBlock(pos, piedra, Bloques.FLAGS);
            }
        }
        for (BlockPos pos : puestos) Bloques.ajustarForma(level, pos);
    }
}
