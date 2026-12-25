package com.bejota.pincel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.bejota.pincel.nucleo.GeneradorCasas.clave;
import static com.bejota.pincel.nucleo.GeneradorCasas.cx;
import static com.bejota.pincel.nucleo.GeneradorCasas.cz;

/**
 * Pintar por casillas (como VoxelDreamer): clic en el suelo = casilla nueva (se une a la casa de al lado),
 * clic en el tejado = un piso más; borrar quita el piso de arriba. Cada cambio rehace la casa entera, y
 * todo se puede deshacer.
 */
public final class Obras {
    private Obras() {}

    public static final int MAX_CASILLAS = 40;

    /** Lo que había antes de un cambio: las casas tocadas (null = no existía) o los bloques de un camino. */
    /** extra: lo que hay que hacer en los datos al deshacer; inverso: lo contrario (para rehacer). */
    private record Paso(Map<Integer, DatosObras.Casa> casas, Map<BlockPos, BlockState> camino, Runnable extra, Runnable inverso) {
        Paso(Map<Integer, DatosObras.Casa> casas, Map<BlockPos, BlockState> camino) {
            this(casas, camino, null, null);
        }
    }

    private static final Map<UUID, Deque<Paso>> HISTORIAL = new HashMap<>();
    private static final Map<UUID, Deque<Paso>> REHECHOS = new HashMap<>();

    private static void guardarPaso(ServerPlayer p, Paso paso) {
        meter(HISTORIAL, p, paso);
        if (p != null) REHECHOS.remove(p.getUUID()); // un cambio nuevo borra lo que se podía rehacer
    }

    private static void meter(Map<UUID, Deque<Paso>> pila, ServerPlayer p, Paso paso) {
        if (p == null) return;
        Deque<Paso> h = pila.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
        h.push(paso);
        while (h.size() > 30) h.removeLast();
    }

    static void guardarCamino(ServerPlayer p, Map<BlockPos, BlockState> antes) {
        guardarPaso(p, new Paso(null, antes));
    }

    /** Guarda un camino recién hecho (para poder borrarlo luego) y su deshacer. */
    static void registrarCamino(ServerLevel level, ServerPlayer p, Map<BlockPos, BlockState> antes) {
        DatosObras d = DatosObras.de(level);
        int id = d.siguienteCamino++;
        Map<Long, BlockState> ori = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : antes.entrySet()) ori.put(e.getKey().asLong(), e.getValue());
        d.caminos.put(id, ori);
        d.setDirty();
        guardarPaso(p, new Paso(null, antes, () -> { d.caminos.remove(id); d.setDirty(); }, () -> { d.caminos.put(id, ori); d.setDirty(); }));
        sincronizar(level);
    }

    /** Borra un camino del pincel: el suelo vuelve a como estaba (Ctrl+Z lo devuelve). */
    public static void borrarCamino(ServerLevel level, ServerPlayer p, int id) {
        if (!Bloques.permitido(p)) return;
        DatosObras d = DatosObras.de(level);
        Map<Long, BlockState> ori = d.caminos.remove(id);
        if (ori == null) return;
        Map<BlockPos, BlockState> ahora = new LinkedHashMap<>();
        for (Map.Entry<Long, BlockState> e : ori.entrySet()) {
            BlockPos pos = BlockPos.of(e.getKey());
            ahora.put(pos, level.getBlockState(pos));
            level.setBlock(pos, e.getValue(), Bloques.FLAGS);
        }
        d.setDirty();
        guardarPaso(p, new Paso(null, ahora, () -> { d.caminos.put(id, ori); d.setDirty(); }, () -> { d.caminos.remove(id); d.setDirty(); }));
        Bloques.aviso(p, "Camino borrado. Ctrl+Z para deshacer.", ChatFormatting.GOLD);
        sincronizar(level);
    }

    private static int casaDe(DatosObras d, long casilla) {
        for (Map.Entry<Integer, DatosObras.Casa> e : d.casas.entrySet()) if (e.getValue().casillas.containsKey(casilla)) return e.getKey();
        return -1;
    }

    /** Pintar con la herramienta (edificio, porche o marquesina) en la casilla (mx, mz). */
    public static void pintar(ServerLevel level, ServerPlayer p, int mx, int mz, int tipo, int baseCliente, int puerta, int tejado, long semilla, int edificio) {
        if (!Bloques.permitido(p)) return;
        if (p.distanceToSqr(mx * Casillas.LADO + 3.5, p.getY(), mz * Casillas.LADO + 3.5) > 160 * 160) return;
        DatosObras d = DatosObras.de(level);
        long k = clave(mx, mz);
        int dueno = casaDe(d, k);
        Map<Integer, DatosObras.Casa> antes = new LinkedHashMap<>();

        if (dueno >= 0) {
            // casilla ya pintada: subir un piso (solo edificios)
            DatosObras.Casa c = d.casas.get(dueno);
            int[] v = c.casillas.get(k);
            if (tipo != Casillas.EDIFICIO || v[1] != Casillas.EDIFICIO) {
                // pintar edificio sobre un porche/marquesina lo convierte en edificio
                if (tipo == Casillas.EDIFICIO) {
                    antes.put(dueno, c.copia());
                    v[1] = Casillas.EDIFICIO;
                    v[0] = 1;
                } else {
                    Bloques.aviso(p, "Esa casilla ya está ocupada.", ChatFormatting.GRAY);
                    return;
                }
            } else {
                if (v[0] >= GeneradorCasas.MAX_PISOS) {
                    Bloques.aviso(p, "Máximo " + GeneradorCasas.MAX_PISOS + " pisos.", ChatFormatting.GRAY);
                    return;
                }
                antes.put(dueno, c.copia());
                v[0]++;
            }
            rehacer(level, d, List.of(dueno), antes.keySet());
            guardarPaso(p, new Paso(antes, null));
            Bloques.aviso(p, "Casilla: " + v[0] + (v[0] == 1 ? " piso" : " pisos"), ChatFormatting.GOLD);
            sincronizar(level);
            return;
        }

        // casilla nueva: se une a las casas que toca (si toca varias, se juntan en una)
        List<Integer> vecinas = new ArrayList<>();
        for (int dd = 0; dd < 4; dd++) {
            int v = casaDe(d, clave(mx + GeneradorCasas.DX[dd], mz + GeneradorCasas.DZ[dd]));
            if (v >= 0 && !vecinas.contains(v)) vecinas.add(v);
        }
        int total = 1;
        for (int v : vecinas) total += d.casas.get(v).casillas.size();
        if (total > MAX_CASILLAS) {
            Bloques.aviso(p, "Una casa puede tener hasta " + MAX_CASILLAS + " casillas.", ChatFormatting.GRAY);
            return;
        }
        int id;
        if (vecinas.isEmpty()) {
            id = d.siguiente++;
            antes.put(id, null);
            DatosObras.Casa c = new DatosObras.Casa();
            int x0 = mx * Casillas.LADO, z0 = mz * Casillas.LADO;
            int terreno = Terreno.baseCasa(level, x0, z0, x0 + Casillas.LADO - 1, z0 + Casillas.LADO - 1);
            c.base = Math.abs(baseCliente - terreno) <= 3 ? baseCliente : terreno;
            c.puerta = Math.floorMod(puerta, 4);
            c.semilla = semilla != 0 ? semilla : p.getRandom().nextLong();
            c.tejado = GeneradorCasas.Tejado.values()[Math.floorMod(tejado, GeneradorCasas.Tejado.values().length)];
            c.tipo = GeneradorCasas.TipoEdificio.values()[Math.floorMod(edificio, GeneradorCasas.TipoEdificio.values().length)];
            d.casas.put(id, c);
        } else {
            id = vecinas.get(0);
            for (int v : vecinas) antes.put(v, d.casas.get(v).copia());
            DatosObras.Casa c = d.casas.get(id);
            for (int i = 1; i < vecinas.size(); i++) {
                DatosObras.Casa otra = d.casas.get(vecinas.get(i));
                restaurar(level, otra);
                c.casillas.putAll(otra.casillas);
                d.casas.remove(vecinas.get(i));
            }
        }
        d.casas.get(id).casillas.put(k, new int[]{1, tipo});
        rehacer(level, d, List.of(id), antes.keySet());
        guardarPaso(p, new Paso(antes, null));
        String que = tipo == Casillas.PORCHE ? "Porche" : tipo == Casillas.MARQUESINA ? "Marquesina" : "Casilla";
        Bloques.aviso(p, que + " puesta · casa de " + d.casas.get(id).casillas.size() + " casillas", ChatFormatting.GOLD);
        sincronizar(level);
    }

    /** Borrar: quita el piso de arriba de la casilla (o la casilla entera si es de un piso, porche o marquesina). */
    public static void borrar(ServerLevel level, ServerPlayer p, int mx, int mz) {
        if (!Bloques.permitido(p)) return;
        DatosObras d = DatosObras.de(level);
        long k = clave(mx, mz);
        int id = casaDe(d, k);
        if (id < 0) {
            Bloques.aviso(p, "Aquí no hay nada hecho con el pincel.", ChatFormatting.GRAY);
            return;
        }
        DatosObras.Casa c = d.casas.get(id);
        Map<Integer, DatosObras.Casa> antes = new LinkedHashMap<>();
        antes.put(id, c.copia());
        int[] v = c.casillas.get(k);
        if (v[1] == Casillas.EDIFICIO && v[0] > 1) v[0]--;
        else c.casillas.remove(k);
        List<Integer> nuevas = new ArrayList<>();
        restaurar(level, c);
        if (c.casillas.isEmpty()) {
            d.casas.remove(id);
        } else {
            // si la casa quedó partida en dos, cada trozo es una casa
            List<Set<Long>> grupos = Casillas.grupos(new HashSet<>(c.casillas.keySet()));
            nuevas.add(id);
            for (int i = 1; i < grupos.size(); i++) {
                DatosObras.Casa trozo = c.copia();
                trozo.casillas.keySet().retainAll(grupos.get(i));
                trozo.semilla = p.getRandom().nextLong();
                c.casillas.keySet().removeAll(grupos.get(i));
                int nid = d.siguiente++;
                d.casas.put(nid, trozo);
                antes.put(nid, null);
                nuevas.add(nid);
            }
        }
        rehacer(level, d, nuevas, Set.of());
        guardarPaso(p, new Paso(antes, null));
        Bloques.aviso(p, "Borrado. Ctrl+Z para deshacer.", ChatFormatting.GOLD);
        sincronizar(level);
    }

    /** Cambia el tejado de una casa; «Al azar» le sortea otro estilo entero. */
    public static void cambiarTejado(ServerLevel level, ServerPlayer p, int id, int tejado, long semilla) {
        if (!Bloques.permitido(p)) return;
        DatosObras d = DatosObras.de(level);
        DatosObras.Casa c = d.casas.get(id);
        if (c == null) return;
        // el valor trae el tejado (unidades) y el tipo de edificio (centenas)
        GeneradorCasas.Tejado t = GeneradorCasas.Tejado.values()[Math.floorMod(tejado % 100, GeneradorCasas.Tejado.values().length)];
        GeneradorCasas.TipoEdificio tipo = GeneradorCasas.TipoEdificio.values()[Math.floorMod(tejado / 100, GeneradorCasas.TipoEdificio.values().length)];
        Map<Integer, DatosObras.Casa> antes = new LinkedHashMap<>();
        antes.put(id, c.copia());
        c.tejado = t;
        c.tipo = tipo;
        if (t == GeneradorCasas.Tejado.AZAR || tipo == GeneradorCasas.TipoEdificio.AZAR) c.semilla = semilla != 0 ? semilla : p.getRandom().nextLong();
        rehacer(level, d, List.of(id), Set.of(id));
        guardarPaso(p, new Paso(antes, null));
        Bloques.aviso(p, (tipo == GeneradorCasas.TipoEdificio.AZAR ? "Edificio al azar" : tipo.nombre) + " con " + (t == GeneradorCasas.Tejado.AZAR ? "tejado al azar" : "tejado de " + t.nombre.toLowerCase()) + ".", ChatFormatting.GOLD);
        sincronizar(level);
    }

    /** Gira la puerta de una casa a otra fachada. */
    public static void girarPuerta(ServerLevel level, ServerPlayer p, int id) {
        if (!Bloques.permitido(p)) return;
        DatosObras d = DatosObras.de(level);
        DatosObras.Casa c = d.casas.get(id);
        if (c == null) return;
        Map<Integer, DatosObras.Casa> antes = new LinkedHashMap<>();
        antes.put(id, c.copia());
        c.puerta = (c.puerta + 1) % 4;
        rehacer(level, d, List.of(id), Set.of(id));
        guardarPaso(p, new Paso(antes, null));
        Bloques.aviso(p, "Puerta girada.", ChatFormatting.GOLD);
        sincronizar(level);
    }

    /** Eliminador de maleza y árboles (se puede deshacer). */
    public static void limpiar(ServerLevel level, ServerPlayer p, BlockPos centro, int radio) {
        if (!Bloques.permitido(p)) return;
        if (centro.distToCenterSqr(p.position()) > 200 * 200) return;
        int r = Math.max(2, Math.min(20, radio));
        DatosObras d = DatosObras.de(level);
        List<BlockPos> zona = Limpieza.zona(level, centro, r, (x, z) -> protegida(d, x, z));
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        for (BlockPos pos : zona) {
            antes.put(pos, level.getBlockState(pos));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
        }
        guardarCamino(p, antes);
        Bloques.aviso(p, zona.isEmpty() ? "Aquí no hay maleza ni árboles." : "Limpiado: " + zona.size() + " bloques. Ctrl+Z para deshacer.", ChatFormatting.GOLD);
    }

    /** Columnas dentro de una casa del pincel (o a un bloque de ella): el eliminador no las toca. */
    private static boolean protegida(DatosObras d, int x, int z) {
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            if (casaDe(d, clave(Casillas.casilla(x + ox), Casillas.casilla(z + oz))) >= 0) return true;
        }
        return false;
    }

    public static void deshacer(ServerLevel level, ServerPlayer p) {
        deshacerORehacer(level, p, HISTORIAL, REHECHOS, "Deshecho.", "No hay nada que deshacer.");
    }

    /** Ctrl+Y: vuelve a hacer lo último que se deshizo. */
    public static void rehacer(ServerLevel level, ServerPlayer p) {
        deshacerORehacer(level, p, REHECHOS, HISTORIAL, "Rehecho.", "No hay nada que rehacer.");
    }

    private static void deshacerORehacer(ServerLevel level, ServerPlayer p, Map<UUID, Deque<Paso>> de, Map<UUID, Deque<Paso>> a, String ok, String nada) {
        if (!Bloques.permitido(p)) return;
        Deque<Paso> h = de.get(p.getUUID());
        if (h == null || h.isEmpty()) {
            Bloques.aviso(p, nada, ChatFormatting.GRAY);
            return;
        }
        Paso inverso = aplicar(level, h.pop());
        meter(a, p, inverso);
        Bloques.aviso(p, ok, ChatFormatting.GOLD);
        sincronizar(level);
    }

    /** Vuelve al estado guardado en el paso y devuelve el paso contrario (lo que había justo antes). */
    private static Paso aplicar(ServerLevel level, Paso paso) {
        DatosObras d = DatosObras.de(level);
        Map<Integer, DatosObras.Casa> casasAhora = null;
        if (paso.casas != null) {
            casasAhora = new LinkedHashMap<>();
            for (Integer id : paso.casas.keySet()) {
                DatosObras.Casa c = d.casas.get(id);
                casasAhora.put(id, c == null ? null : c.copia());
            }
        }
        Map<BlockPos, BlockState> caminoAhora = null;
        if (paso.camino != null) {
            caminoAhora = new LinkedHashMap<>();
            List<Map.Entry<BlockPos, BlockState>> volver = new ArrayList<>(paso.camino.entrySet());
            for (Map.Entry<BlockPos, BlockState> e : volver) caminoAhora.put(e.getKey(), level.getBlockState(e.getKey()));
            java.util.Collections.reverse(volver);
            for (Map.Entry<BlockPos, BlockState> e : volver) level.setBlock(e.getKey(), e.getValue(), Bloques.FLAGS);
            if (paso.extra != null) paso.extra.run();
        }
        if (paso.casas != null) {
            List<Integer> rehechas = new ArrayList<>();
            for (Map.Entry<Integer, DatosObras.Casa> e : paso.casas.entrySet()) {
                DatosObras.Casa actual = d.casas.get(e.getKey());
                if (actual != null) restaurar(level, actual);
                if (e.getValue() == null) d.casas.remove(e.getKey());
                else {
                    d.casas.put(e.getKey(), e.getValue().copia());
                    rehechas.add(e.getKey());
                }
            }
            rehacer(level, d, rehechas, Set.of());
        }
        return new Paso(casasAhora, caminoAhora, paso.inverso, paso.extra);
    }

    // ---------------------------------------------------------------------------------------------
    /** Copiar y pegar: una casa igual (mismas casillas, tipo, tejado y semilla) en otro sitio, girada. */
    public static void pegar(ServerLevel level, ServerPlayer p, int mx, int mz, int giro, int puerta, long semilla, int tejado, int edificio, Map<Long, int[]> relativas) {
        if (!Bloques.permitido(p)) return;
        if (relativas.isEmpty() || relativas.size() > MAX_CASILLAS) return;
        if (p.distanceToSqr(mx * Casillas.LADO + 3.5, p.getY(), mz * Casillas.LADO + 3.5) > 160 * 160) return;
        DatosObras d = DatosObras.de(level);
        Set<Long> ocupadas = new HashSet<>();
        for (DatosObras.Casa c : d.casas.values()) ocupadas.addAll(c.casillas.keySet());
        Map<Long, int[]> cs = new LinkedHashMap<>();
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (Map.Entry<Long, int[]> e : relativas.entrySet()) {
            int rx = cx(e.getKey()), rz = cz(e.getKey());
            for (int g = 0; g < Math.floorMod(giro, 4); g++) { int t = rx; rx = -rz; rz = t; }
            int ax = mx + rx, az = mz + rz;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (ocupadas.contains(clave(ax + a, az + b))) {
                Bloques.aviso(p, "Ahí no cabe: toca otra casa.", ChatFormatting.GRAY);
                return;
            }
            cs.put(clave(ax, az), new int[]{Math.max(1, Math.min(GeneradorCasas.MAX_PISOS, e.getValue()[0])), e.getValue()[1]});
            x0 = Math.min(x0, ax * Casillas.LADO); z0 = Math.min(z0, az * Casillas.LADO);
            x1 = Math.max(x1, ax * Casillas.LADO + Casillas.LADO - 1); z1 = Math.max(z1, az * Casillas.LADO + Casillas.LADO - 1);
        }
        DatosObras.Casa c = new DatosObras.Casa();
        c.base = Terreno.baseCasa(level, x0, z0, x1, z1);
        c.puerta = Math.floorMod(puerta + giro, 4);
        c.semilla = semilla;
        c.tejado = GeneradorCasas.Tejado.values()[Math.floorMod(tejado, GeneradorCasas.Tejado.values().length)];
        c.tipo = GeneradorCasas.TipoEdificio.values()[Math.floorMod(edificio, GeneradorCasas.TipoEdificio.values().length)];
        c.casillas.putAll(cs);
        int id = d.siguiente++;
        d.casas.put(id, c);
        Map<Integer, DatosObras.Casa> antes = new LinkedHashMap<>();
        antes.put(id, null);
        rehacer(level, d, List.of(id), Set.of());
        guardarPaso(p, new Paso(antes, null));
        Bloques.aviso(p, "Casa pegada. Ctrl+Z para deshacer.", ChatFormatting.GOLD);
        sincronizar(level);
    }

    // ---------------------------------------------------------------------------------------------
    /** Devuelve a su estado original los bloques que puso esta casa. */
    private static void restaurar(ServerLevel level, DatosObras.Casa c) {
        List<Map.Entry<Long, BlockState>> volver = new ArrayList<>(c.originales.entrySet());
        volver.sort((a, b) -> Integer.compare(BlockPos.of(b.getKey()).getY(), BlockPos.of(a.getKey()).getY()));
        for (Map.Entry<Long, BlockState> e : volver) level.setBlock(BlockPos.of(e.getKey()), e.getValue(), Bloques.FLAGS);
        c.originales.clear();
    }

    /** Restaura las casas 'tocadas' que sigan existiendo y construye de nuevo las de 'ids'. */
    private static void rehacer(ServerLevel level, DatosObras d, List<Integer> ids, Set<Integer> tocadas) {
        for (int t : tocadas) {
            DatosObras.Casa c = d.casas.get(t);
            if (c != null && !ids.contains(t)) restaurar(level, c);
        }
        for (int id : ids) {
            DatosObras.Casa c = d.casas.get(id);
            if (c == null) continue;
            restaurar(level, c);
            construir(level, d, c);
        }
        d.setDirty();
    }

    /** Casillas de las otras casas (el entorno de esta no las pisa). */
    static Set<Long> casillasOtras(DatosObras d, DatosObras.Casa c) {
        Set<Long> s = new HashSet<>();
        for (DatosObras.Casa o : d.casas.values()) if (o != c) s.addAll(o.casillas.keySet());
        return s;
    }

    /** ¿La huella {x0, z0, x1, z1} toca alguna de esas casillas? */
    static boolean pisa(int[] h, Set<Long> casillas) {
        for (int mx = Casillas.casilla(h[0] - 1); mx <= Casillas.casilla(h[2] + 1); mx++)
            for (int mz = Casillas.casilla(h[1] - 1); mz <= Casillas.casilla(h[3] + 1); mz++)
                if (casillas.contains(clave(mx, mz))) return true;
        return false;
    }

    static GeneradorCasas.Resultado construir(ServerLevel level, DatosObras d, DatosObras.Casa c) {
        GeneradorCasas.Resultado r = GeneradorCasas.generar(c.plano());
        List<BlockPos> puestos = new ArrayList<>();
        // limpiar el terreno que quede dentro de la casa por encima del suelo (lomas, árboles bajos, hierba)
        for (int[] col : r.cimientos) {
            int hasta = Math.min(c.base + 14, Math.max(c.base + 4, Terreno.superficie(level, col[0], col[1]) + 2));
            for (int y = c.base + 1; y <= hasta; y++) {
                BlockPos pos = new BlockPos(col[0], y, col[1]);
                BlockState st = level.getBlockState(pos);
                if (!st.isAir()) {
                    c.originales.putIfAbsent(pos.asLong(), st);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
                }
            }
        }
        for (Bloque b : r.bloques) {
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            c.originales.putIfAbsent(pos.asLong(), level.getBlockState(pos));
            Bloques.poner(level, pos, b.estado());
            puestos.add(pos);
        }
        // cimientos: rellenar hacia abajo hasta tocar suelo firme
        for (int[] col : r.cimientos) {
            for (int y = c.base - 1; y > c.base - 16 && y > level.getMinBuildHeight(); y--) {
                BlockPos pos = new BlockPos(col[0], y, col[1]);
                BlockState st = level.getBlockState(pos);
                if (!(st.isAir() || st.canBeReplaced() || !st.getFluidState().isEmpty())) break;
                c.originales.putIfAbsent(pos.asLong(), st);
                boolean musgo = ((col[0] * 31 + y * 7 + col[1] * 13) & 7) == 0;
                level.setBlock(pos, (musgo ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState(), Bloques.FLAGS);
            }
        }
        // entorno: el huerto del granero, la leña de la herrería, la terraza de la taberna...
        Set<Long> otras = casillasOtras(d, c);
        for (GeneradorCasas.Entorno en : r.entorno) {
            int[] h = en.huella();
            if (pisa(h, otras)) continue;
            int y = Terreno.superficie(level, en.x(), en.z());
            if (!level.getFluidState(new BlockPos(en.x(), y, en.z())).isEmpty()) continue;
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
            for (int[] q : new int[][]{{h[0], h[1]}, {h[2], h[1]}, {h[0], h[3]}, {h[2], h[3]}}) {
                int hy = Terreno.superficie(level, q[0], q[1]);
                min = Math.min(min, hy);
                max = Math.max(max, hy);
            }
            if (max - min > 4) continue; // cuesta demasiado empinada
            for (int x = h[0]; x <= h[2]; x++) for (int z = h[1]; z <= h[3]; z++) {
                // la hierba alta y las flores de la huella se quitan para que no tapen la pieza
                for (int dy = 1; dy <= 2; dy++) {
                    BlockPos pos = new BlockPos(x, y + dy, z);
                    BlockState st = level.getBlockState(pos);
                    if (!st.isAir() && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                        c.originales.putIfAbsent(pos.asLong(), st);
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
                    }
                }
            }
            for (Bloque b : com.bejota.pincel.nucleo.Piezas.generar(en.pieza(), en.x(), y + 1, en.z(), en.giro(), en.semilla())) {
                BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
                c.originales.putIfAbsent(pos.asLong(), level.getBlockState(pos));
                Bloques.poner(level, pos, b.estado());
                puestos.add(pos);
            }
        }
        for (BlockPos pos : puestos) Bloques.ajustarForma(level, pos);
        return r;
    }

    /** Una aldea entera es un solo paso: Ctrl+Z quita las casas y la plaza con sus caminos de una vez. */
    static int registrarAldea(ServerLevel level, ServerPlayer p, Map<Integer, DatosObras.Casa> casasAntes, Map<BlockPos, BlockState> bloquesAntes, int[] zona) {
        DatosObras d = DatosObras.de(level);
        int id = d.siguienteCamino++;
        if (zona != null) d.aldeas.put(id, zona);
        Map<Long, BlockState> ori = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : bloquesAntes.entrySet()) ori.put(e.getKey().asLong(), e.getValue());
        d.caminos.put(id, ori);
        d.setDirty();
        guardarPaso(p, new Paso(casasAntes, bloquesAntes, () -> { d.caminos.remove(id); d.setDirty(); }, () -> { d.caminos.put(id, ori); d.setDirty(); }));
        sincronizar(level);
        return id;
    }

    /** Manda a los jugadores de esta dimensión las casas (para el contorno y la vista previa). */
    public static void sincronizar(ServerLevel level) {
        PacketDistributor.sendToPlayersInDimension(level, paquete(level));
        Npcs.escribir(level);
    }

    public static Paquetes.Casas paquete(ServerLevel level) {
        Map<Integer, Paquetes.CasaInfo> m = new LinkedHashMap<>();
        for (Map.Entry<Integer, DatosObras.Casa> e : DatosObras.de(level).casas.entrySet()) {
            DatosObras.Casa c = e.getValue();
            m.put(e.getKey(), new Paquetes.CasaInfo(c.base, c.puerta, c.semilla, c.tejado.ordinal(), c.tipo.ordinal(), new LinkedHashMap<>(c.casillas)));
        }
        Map<Integer, long[]> cs = new LinkedHashMap<>();
        for (Map.Entry<Integer, Map<Long, BlockState>> e : DatosObras.de(level).caminos.entrySet()) {
            cs.put(e.getKey(), e.getValue().keySet().stream().mapToLong(Long::longValue).toArray());
        }
        return new Paquetes.Casas(m, cs);
    }

    public static void enviarA(ServerPlayer p) {
        if (p.level() instanceof ServerLevel sl) PacketDistributor.sendToPlayer(p, paquete(sl));
    }

}
