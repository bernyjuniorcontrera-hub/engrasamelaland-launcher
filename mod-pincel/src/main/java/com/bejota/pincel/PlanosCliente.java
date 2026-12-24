package com.bejota.pincel;

import java.util.LinkedHashMap;
import java.util.Map;

import com.bejota.pincel.nucleo.GeneradorCasas;

/** Copia en el cliente de las casas del mundo (solo datos, sin clases de cliente: se carga sin riesgo en el servidor). */
public final class PlanosCliente {
    private PlanosCliente() {}

    private static Map<Integer, Paquetes.CasaInfo> casas = new LinkedHashMap<>();

    private static int version;

    private static Map<Long, Integer> caminoEn = new java.util.HashMap<>();
    private static Map<Integer, long[]> caminos = new LinkedHashMap<>();

    static void poner(Map<Integer, Paquetes.CasaInfo> nuevas, Map<Integer, long[]> nuevosCaminos) {
        casas = new LinkedHashMap<>(nuevas);
        caminos = new LinkedHashMap<>(nuevosCaminos);
        caminoEn = new java.util.HashMap<>();
        for (Map.Entry<Integer, long[]> e : caminos.entrySet()) for (long p : e.getValue()) caminoEn.put(p, e.getKey());
        version++;
    }

    /** Camino del pincel que pasa por este bloque, o -1. */
    public static int caminoEn(long pos) {
        return caminoEn.getOrDefault(pos, -1);
    }

    public static long[] camino(int id) {
        return caminos.get(id);
    }

    public static int version() {
        return version;
    }

    public static Map<Integer, Paquetes.CasaInfo> casas() {
        return casas;
    }

    /** Casa que tiene la casilla (mx, mz), o -1. */
    public static int casaDe(int mx, int mz) {
        long k = GeneradorCasas.clave(mx, mz);
        for (Map.Entry<Integer, Paquetes.CasaInfo> e : casas.entrySet()) if (e.getValue().casillas().containsKey(k)) return e.getKey();
        return -1;
    }

    public static int[] casilla(int id, int mx, int mz) {
        Paquetes.CasaInfo c = casas.get(id);
        return c == null ? null : c.casillas().get(GeneradorCasas.clave(mx, mz));
    }
}
