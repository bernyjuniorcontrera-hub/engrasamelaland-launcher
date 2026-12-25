package com.bejota.engrasacoins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Cuenta del banco de un jugador: cuántas Engrasacoins de cada tipo tiene guardadas (0 cobre, 1 plata, 2 oro). */
public record Cuenta(int cobre, int plata, int oro) {
    public static final Cuenta VACIA = new Cuenta(0, 0, 0);

    public static final Codec<Cuenta> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("cobre", 0).forGetter(Cuenta::cobre),
            Codec.INT.optionalFieldOf("plata", 0).forGetter(Cuenta::plata),
            Codec.INT.optionalFieldOf("oro", 0).forGetter(Cuenta::oro)
    ).apply(i, Cuenta::new));

    public int de(int tipo) {
        return switch (tipo) { case 0 -> cobre; case 1 -> plata; default -> oro; };
    }

    public Cuenta con(int tipo, int valor) {
        int v = Math.max(0, valor);
        return switch (tipo) { case 0 -> new Cuenta(v, plata, oro); case 1 -> new Cuenta(cobre, v, oro); default -> new Cuenta(cobre, plata, v); };
    }

    /** Valor total en cobre (1 plata = 9 cobre, 1 oro = 9 plata). */
    public long valor() {
        return cobre + plata * 9L + oro * 81L;
    }
}
