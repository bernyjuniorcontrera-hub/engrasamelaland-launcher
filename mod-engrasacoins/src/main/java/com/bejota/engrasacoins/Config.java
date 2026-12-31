package com.bejota.engrasacoins;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private Config() {}

    public enum Esquina { DEBAJO_DEL_MINIMAPA, JUNTO_A_LA_BARRA, ARRIBA_IZQUIERDA, ARRIBA_DERECHA }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<Esquina> ESQUINA = B
            .comment("Donde se ve el contador de monedas: arriba a la derecha debajo del minimapa, con el aviso de la hoguera (por defecto;",
                    "los lados de la barra de objetos son de InventoryHUD y las esquinas de arriba de Jade y del minimapa),",
                    "junto a la barra de objetos, o en una esquina de arriba.")
            .defineEnum("posicion_monedas", Esquina.DEBAJO_DEL_MINIMAPA);

    public static final ModConfigSpec.BooleanValue MOSTRAR = B
            .comment("Mostrar el contador de monedas cuando llevas un monedero.")
            .define("mostrar", true);

    public static final ModConfigSpec.BooleanValue HUD_PROPIO = B
            .comment("Vida y hambre en barras con números (desactivado: se usan los corazones y muslos de siempre).")
            .define("barras_vida_hambre", false);

    public static final ModConfigSpec.BooleanValue AVISO_HOGUERA = B
            .comment("Dentro de un cuento, mostrar arriba a la derecha el objetivo (buscar o leer la última hoja).")
            .define("aviso_hoguera", true);

    public static final ModConfigSpec.BooleanValue OCULTAR_ICONOS_EFECTOS = B
            .comment("Esconder los iconos de efectos de Minecraft (arriba a la derecha): los efectos ya salen en la lista de InventoryHUD.")
            .define("ocultar_iconos_efectos", true);

    public static final ModConfigSpec.IntValue ALTURA_PANEL = B
            .comment("A qué altura (desde arriba) va el panel de la derecha con el aviso de la hoguera y las monedas;",
                    "por defecto debajo del minimapa.")
            .defineInRange("altura_panel", 96, 0, 1000);

    public static final ModConfigSpec.BooleanValue HUD_CUENTOS = B
            .comment("HUD de Cuentos: armadura, efectos, marco del minimapa y brújula.").define("hud_cuentos", true);
    public static final ModConfigSpec.BooleanValue BRUJULA = B
            .comment("La brújula de arriba con los waypoints.").define("brujula", true);
    public static final ModConfigSpec.BooleanValue MARCO_MINIMAPA = B
            .comment("El marco del minimapa con las coordenadas (apágalo si apagas o mueves el minimapa).").define("marco_minimapa", true);

    public static final ModConfigSpec SPEC = B.build();
}
