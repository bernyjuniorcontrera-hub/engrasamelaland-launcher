package com.bejota.pincel;

import java.util.LinkedHashMap;
import java.util.Map;

import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Lo que se guarda con el mundo: cada casa hecha con el pincel (sus casillas y estilo) y el bloque que había antes
 * en cada posición que tocó, para poder rehacerla, borrarla o deshacer sin dejar restos.
 */
public class DatosObras extends SavedData {
    public static final class Casa {
        public int base, puerta;
        public long semilla;
        public GeneradorCasas.Tejado tejado = GeneradorCasas.Tejado.AZAR;
        /** casilla → {pisos, tipo (edificio, porche, marquesina)} */
        public final Map<Long, int[]> casillas = new LinkedHashMap<>();
        public final Map<Long, BlockState> originales = new LinkedHashMap<>();

        public GeneradorCasas.Plano plano() {
            return com.bejota.pincel.nucleo.Casillas.plano(casillas, base, puerta, semilla, tejado);
        }

        /** Copia de los datos (sin los bloques originales), para deshacer. */
        public Casa copia() {
            Casa c = new Casa();
            c.base = base; c.puerta = puerta; c.semilla = semilla; c.tejado = tejado;
            for (Map.Entry<Long, int[]> e : casillas.entrySet()) c.casillas.put(e.getKey(), e.getValue().clone());
            return c;
        }
    }

    public final Map<Integer, Casa> casas = new LinkedHashMap<>();
    public int siguiente = 1;

    public static final Factory<DatosObras> FACTORY = new Factory<>(DatosObras::new, DatosObras::cargar, null);

    public static DatosObras de(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "pincelmedieval_casas");
    }

    public static DatosObras cargar(CompoundTag tag, HolderLookup.Provider reg) {
        DatosObras d = new DatosObras();
        d.siguiente = Math.max(1, tag.getInt("siguiente"));
        var bloques = reg.lookupOrThrow(Registries.BLOCK);
        for (Tag t : tag.getList("casas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Casa casa = new Casa();
            casa.base = c.getInt("base");
            casa.puerta = c.getInt("puerta");
            casa.semilla = c.getLong("semilla");
            GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
            casa.tejado = ts[Math.floorMod(c.getInt("tejado"), ts.length)];
            for (Tag q : c.getList("casillas", Tag.TAG_COMPOUND)) {
                CompoundTag qc = (CompoundTag) q;
                casa.casillas.put(qc.getLong("k"), new int[]{qc.getInt("p"), qc.getInt("t")});
            }
            for (Tag o : c.getList("originales", Tag.TAG_COMPOUND)) {
                CompoundTag oc = (CompoundTag) o;
                casa.originales.put(oc.getLong("pos"), NbtUtils.readBlockState(bloques, oc.getCompound("st")));
            }
            d.casas.put(c.getInt("id"), casa);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putInt("siguiente", siguiente);
        ListTag lista = new ListTag();
        for (Map.Entry<Integer, Casa> e : casas.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", e.getKey());
            Casa casa = e.getValue();
            c.putInt("base", casa.base);
            c.putInt("puerta", casa.puerta);
            c.putLong("semilla", casa.semilla);
            c.putInt("tejado", casa.tejado.ordinal());
            ListTag cs = new ListTag();
            for (Map.Entry<Long, int[]> q : casa.casillas.entrySet()) {
                CompoundTag qc = new CompoundTag();
                qc.putLong("k", q.getKey());
                qc.putInt("p", q.getValue()[0]);
                qc.putInt("t", q.getValue()[1]);
                cs.add(qc);
            }
            c.put("casillas", cs);
            ListTag ori = new ListTag();
            for (Map.Entry<Long, BlockState> o : e.getValue().originales.entrySet()) {
                CompoundTag oc = new CompoundTag();
                oc.putLong("pos", o.getKey());
                oc.put("st", NbtUtils.writeBlockState(o.getValue()));
                ori.add(oc);
            }
            c.put("originales", ori);
            lista.add(c);
        }
        tag.put("casas", lista);
        return tag;
    }
}
