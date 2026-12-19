package com.bejota.engrasacoins;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private Config() {}

    public enum Esquina { ARRIBA_IZQUIERDA, ARRIBA_DERECHA }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<Esquina> ESQUINA = B
            .comment("Esquina de la pantalla donde se ve el contador de monedas.",
                    "Arriba a la derecha esta el minimapa de Xaero, por eso va a la izquierda por defecto.")
            .defineEnum("esquina", Esquina.ARRIBA_IZQUIERDA);

    public static final ModConfigSpec.BooleanValue MOSTRAR = B
            .comment("Mostrar el contador de monedas cuando llevas un monedero.")
            .define("mostrar", true);

    public static final ModConfigSpec SPEC = B.build();
}
