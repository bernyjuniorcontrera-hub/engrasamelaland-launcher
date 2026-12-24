package com.bejota.pincel;

import java.util.LinkedHashMap;
import java.util.Map;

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
 * Lo que se guarda con el mundo: las casillas pintadas (pisos, suelo, puerta, tejado) y el bloque
 * que había antes en cada posición que tocó el pincel, para poder rehacer o borrar sin dejar restos.
 */
public class DatosObras extends SavedData {
    /** casilla → {pisos, alturaSuelo, dirPuerta, tejado, semillaDeEstilo} */
    public final Map<Long, int[]> casillas = new LinkedHashMap<>();
    public final Map<Long, BlockState> originales = new LinkedHashMap<>();

    public static final Factory<DatosObras> FACTORY = new Factory<>(DatosObras::new, DatosObras::cargar, null);

    public static DatosObras de(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "pincelmedieval_obras");
    }

    public static DatosObras cargar(CompoundTag tag, HolderLookup.Provider reg) {
        DatosObras d = new DatosObras();
        for (Tag t : tag.getList("casillas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.casillas.put(c.getLong("k"), new int[]{c.getInt("p"), c.getInt("b"), c.getInt("d"), c.getInt("t"),
                    c.contains("s") ? c.getInt("s") : (int) c.getLong("k")});
        }
        var bloques = reg.lookupOrThrow(Registries.BLOCK);
        for (Tag t : tag.getList("originales", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.originales.put(c.getLong("pos"), NbtUtils.readBlockState(bloques, c.getCompound("st")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag cas = new ListTag();
        for (Map.Entry<Long, int[]> e : casillas.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("k", e.getKey());
            c.putInt("p", e.getValue()[0]);
            c.putInt("b", e.getValue()[1]);
            c.putInt("d", e.getValue()[2]);
            c.putInt("t", e.getValue()[3]);
            c.putInt("s", e.getValue()[4]);
            cas.add(c);
        }
        tag.put("casillas", cas);
        ListTag ori = new ListTag();
        for (Map.Entry<Long, BlockState> e : originales.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", e.getKey());
            c.put("st", NbtUtils.writeBlockState(e.getValue()));
            ori.add(c);
        }
        tag.put("originales", ori);
        return tag;
    }
}
