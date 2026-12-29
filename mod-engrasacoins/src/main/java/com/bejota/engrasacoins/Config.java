package com.bejota.engrasacoins;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private Config() {}

    public enum Esquina { JUNTO_A_LA_BARRA, ARRIBA_IZQUIERDA, ARRIBA_DERECHA }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<Esquina> ESQUINA = B
            .comment("Donde se ve el contador de monedas: junto a la barra de objetos (a su derecha, por defecto),",
                    "o en una esquina de arriba.")
            .defineEnum("posicion", Esquina.JUNTO_A_LA_BARRA);

    public static final ModConfigSpec.BooleanValue MOSTRAR = B
            .comment("Mostrar el contador de monedas cuando llevas un monedero.")
            .define("mostrar", true);

    public static final ModConfigSpec.BooleanValue HUD_PROPIO = B
            .comment("HUD de Engrasamelaland: vida y hambre en barras con números y la experiencia en una barra fina.",
                    "Ponlo en false para volver a los corazones y muslos de siempre.")
            .define("hud_propio", true);

    public static final ModConfigSpec.BooleanValue AVISO_HOGUERA = B
            .comment("Mostrar a la derecha el cuento que hay en la hoguera (y la última hoja dentro del cuento).")
            .define("aviso_hoguera", true);

    public static final ModConfigSpec SPEC = B.build();
}
